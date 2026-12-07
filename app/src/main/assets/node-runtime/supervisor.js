'use strict';
const net=require('node:net'),path=require('node:path'),crypto=require('node:crypto'),{Worker}=require('node:worker_threads'),Module=require('node:module');
const port=Number(process.argv[2]),secret=Buffer.from(process.argv[3]||''),root=path.resolve(process.argv[4]||''),modules=path.resolve(process.argv[5]||'');
if(!Number.isInteger(port)||secret.length<32||!root||!modules)throw new Error('Invalid supervisor arguments');
process.env.NODE_PATH=modules;Module._initPaths();
const bots=new Map(),logs=[];let logId=1;
function log(level,id,message){logs.push({id:logId++,at:Date.now(),level,botId:id,message:String(message).slice(0,4000)});if(logs.length>500)logs.shift()}
function validId(id){return /^[1-9][0-9]{0,17}$/.test(String(id))}
function auth(candidate){const b=Buffer.from(String(candidate||''));return b.length===secret.length&&crypto.timingSafeEqual(b,secret)}
function reply(s,o){s.end(JSON.stringify(o)+'\n')}
async function stop(id){const r=bots.get(String(id));if(!r)return false;r.worker.postMessage({type:'stop'});await Promise.race([new Promise(resolve=>r.worker.once('exit',resolve)),new Promise(resolve=>setTimeout(resolve,3500))]);if(bots.has(String(id)))await r.worker.terminate();bots.delete(String(id));return true}
async function handle(raw,s){
 let q;try{q=JSON.parse(raw)}catch{reply(s,{ok:false,error:'Invalid JSON'});return}
 if(!auth(q.auth)){reply(s,{ok:false,error:'Unauthorized'});return}
 try{
  const id=String(q.id||'');
  if(q.action==='ping'){reply(s,{ok:true,node:process.version,bots:bots.size});return}
  if(q.action==='start'){
   if(!validId(id)||bots.has(id))throw new Error('Invalid project ID or bot already running');
   const expected=path.resolve(root,id,'main.js'),entry=path.resolve(String(q.entry||''));
   if(entry!==expected)throw new Error('Project path rejected');
   const worker=new Worker(path.join(__dirname,'worker.js'),{workerData:{id,entry,token:String(q.token||''),modules}});
   bots.set(id,{worker,startedAt:Date.now()});
   worker.on('message',m=>log(m.level||'info',id,m.message||''));
   worker.on('error',e=>log('error',id,e.stack||e.message));
   worker.on('exit',code=>{bots.delete(id);log(code===0?'info':'error',id,'Worker exited: '+code)});
   reply(s,{ok:true,status:'starting'});return
  }
  if(q.action==='stop'){reply(s,{ok:true,stopped:await stop(id)});return}
  if(q.action==='stopAll'){for(const botId of [...bots.keys()])await stop(botId);reply(s,{ok:true,stopped:true});return}
  if(q.action==='status'){reply(s,{ok:true,bots:[...bots].map(([botId,r])=>({id:botId,startedAt:r.startedAt}))});return}
  if(q.action==='logs'){const after=Number(q.after||0);reply(s,{ok:true,logs:logs.filter(x=>x.id>after).slice(-200),lastId:logId-1});return}
  throw new Error('Unknown runtime action')
 }catch(e){reply(s,{ok:false,error:e.message||'Runtime command failed'})}
}
const server=net.createServer(s=>{s.setEncoding('utf8');s.setTimeout(5000);let data='';s.on('data',chunk=>{data+=chunk;if(data.length>65536){s.destroy();return}const n=data.indexOf('\n');if(n>=0){s.removeAllListeners('data');void handle(data.slice(0,n),s)}});s.on('timeout',()=>s.destroy())});
server.listen(port,'127.0.0.1',()=>log('info','system','Node supervisor ready'));
