package com.demonbothosting.mobile
import android.content.Context
import java.io.File
object BotFiles {
 fun projectDirectory(context:Context,id:Long):File{require(id>0);return File(context.filesDir,"projects/$id").apply{mkdirs()}}
 fun writeSource(context:Context,bot:HostedBot):File{
  val ext=when(bot.language){"Python"->"py";"BDScript (BDFD)"->"bds";else->"js"}
  val dir=projectDirectory(context,bot.id);val target=File(dir,"main.$ext");val temp=File(dir,"main.$ext.tmp")
  temp.writeText(bot.sourceCode,Charsets.UTF_8);if(!temp.renameTo(target)){temp.delete();error("Could not save bot source.")};return target
 }
 fun deleteProject(context:Context,id:Long){projectDirectory(context,id).deleteRecursively()}
 fun copyNodeRuntimeAssets(context:Context):File{val dst=File(context.filesDir,"node-runtime");copyDir(context,"node-runtime",dst);return dst}
 private fun copyDir(context:Context,path:String,dst:File){
  val children=context.assets.list(path)?: emptyArray()
  if(children.isEmpty()){dst.parentFile?.mkdirs();context.assets.open(path).use{i->dst.outputStream().use{o->i.copyTo(o)}};return}
  dst.mkdirs();children.forEach{copyDir(context,"$path/$it",File(dst,it))}
 }
}