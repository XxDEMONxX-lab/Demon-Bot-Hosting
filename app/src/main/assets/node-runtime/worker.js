'use strict';
const {parentPort,workerData}=require('node:worker_threads'),Module=require('node:module');
process.env.DISCORD_BOT_TOKEN=workerData.token;process.env.TOKEN=workerData.token;process.env.NODE_PATH=workerData.modules;Module._initPaths();
for(const level of ['log','info','warn','error','debug']){
 const original=console[level].bind(console);
 console[level]=(...args)=>{const message=args.map(x=>typeof x==='string'?x:(()=>{try{return JSON.stringify(x)}catch{return String(x)}})()).join(' ');parentPort.postMessage({level:level==='warn'?'warning':level,message});original(...args)}
}
let exported,stopping=false;
parentPort.on('message',async m=>{if(m?.type!=='stop'||stopping)return;stopping=true;try{if(typeof exported?.stop==='function')await exported.stop();if(exported?.client?.destroy)await exported.client.destroy();if(exported?.bot?.destroy)await exported.bot.destroy()}catch(e){console.error('Stop error:',e?.stack||e)}finally{parentPort.close()}});
(async()=>{try{exported=require(workerData.entry);if(typeof exported==='function')await exported({token:workerData.token});else if(typeof exported?.start==='function')await exported.start(workerData.token);parentPort.postMessage({level:'info',message:'Bot entry loaded'})}catch(e){console.error(e?.stack||e);process.exitCode=1}})();
