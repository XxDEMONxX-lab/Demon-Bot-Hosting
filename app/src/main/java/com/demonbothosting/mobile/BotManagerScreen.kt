package com.demonbothosting.mobile
import android.database.sqlite.SQLiteConstraintException
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
private val BotPanel=Color(0xFF15171B);private val BotSilver=Color(0xFFD0D4DA);private val BotMuted=Color(0xFF9299A3);private val BotRed=Color(0xFFB7444B)
@Composable fun BotManagerScreen(){
 val context=LocalContext.current;val db=remember{BotDatabase(context)};val scope=rememberCoroutineScope()
 var bots by remember{mutableStateOf<List<HostedBot>>(emptyList())};var loading by remember{mutableStateOf(true)}
 var add by remember{mutableStateOf(false)};var editing by remember{mutableStateOf<HostedBot?>(null)};var deleting by remember{mutableStateOf<HostedBot?>(null)}
 var error by remember{mutableStateOf<String?>(null)};var refreshKey by remember{mutableIntStateOf(0)}
 suspend fun refresh(){bots=withContext(Dispatchers.IO){db.listBots()}}
 LaunchedEffect(refreshKey){try{refresh()}catch(e:Exception){error=e.message}finally{loading=false}}
 Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(14.dp)){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
   Column{Text("Your bots",color=BotSilver,fontSize=22.sp,fontWeight=FontWeight.Bold);Text(bots.size.toString()+" project(s)",color=BotMuted,fontSize=12.sp)}
   Button(onClick={add=true},colors=ButtonDefaults.buttonColors(containerColor=BotSilver,contentColor=Color.Black)){Icon(Icons.Default.Add,null);Text(" Add bot")}
  }
  Text("Bots execute on this phone. Configure source code and a Discord bot token for each project.",color=BotMuted,fontSize=12.sp)
  error?.let{Text(it,color=BotRed,fontSize=12.sp)}
  if(loading)CircularProgressIndicator(color=BotSilver) else if(bots.isEmpty()){
   Card(colors=CardDefaults.cardColors(containerColor=BotPanel),shape=RoundedCornerShape(18.dp)){Column(Modifier.fillMaxWidth().padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(9.dp)){Icon(Icons.Default.SmartToy,null,tint=BotSilver);Text("No bot projects yet",color=BotSilver);OutlinedButton(onClick={add=true}){Text("Create first bot")}}}
  }else LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)){
   items(bots,key={it.id}){bot->
    Card(colors=CardDefaults.cardColors(containerColor=BotPanel),shape=RoundedCornerShape(16.dp)){
     Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
      Row(verticalAlignment=Alignment.CenterVertically){
       Column(Modifier.weight(1f)){Text(bot.name,color=BotSilver,fontWeight=FontWeight.SemiBold);Text(bot.template+" · "+bot.language,color=BotMuted,fontSize=12.sp)}
       IconButton(onClick={deleting=bot}){Icon(Icons.Default.DeleteOutline,"Delete",tint=BotMuted)}
      }
      Text(when{bot.language=="BDScript (BDFD)"->"Edit/export only · BDFD runtime required";RuntimeCoordinator.isRunning(bot.id)->"Running on this phone";else->"Stopped"},color=if(RuntimeCoordinator.isRunning(bot.id))Color(0xFF65C18C) else BotMuted,fontSize=11.sp)
      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
       OutlinedButton(onClick={editing=bot},modifier=Modifier.weight(1f)){Text("Edit")}
       if(bot.language!="BDScript (BDFD)"){
        Button(onClick={scope.launch{try{HostService.start(context);RuntimeCoordinator.startBot(context,bot);error=null;refreshKey++}catch(e:Exception){error=e.message?: "Start failed"}}},modifier=Modifier.weight(1f),colors=ButtonDefaults.buttonColors(containerColor=BotSilver,contentColor=Color.Black)){Text("Start")}
        OutlinedButton(onClick={scope.launch{try{RuntimeCoordinator.stopBot(context,bot);refreshKey++}catch(e:Exception){error=e.message}}},modifier=Modifier.weight(1f)){Text("Stop")}
       }
      }
     }
    }
   }
  }
 }
 if(add)AddBotDialog(onDismiss={add=false},onSave={name,template,language->scope.launch{try{withContext(Dispatchers.IO){db.addBot(name,template,language)};refreshKey++;add=false;error=null}catch(e:SQLiteConstraintException){error="A bot with that name already exists."}catch(e:Exception){error=e.message}}})
 editing?.let{bot->BotEditorDialog(bot,{editing=null}){source,token->scope.launch{try{withContext(Dispatchers.IO){db.updateSource(bot.id,source);if(token.isNotBlank())SecureTokenStore.put(context,bot.id,token)};refreshKey++;editing=null;error=null}catch(e:Exception){error=e.message}}}}
 deleting?.let{bot->AlertDialog(onDismissRequest={deleting=null},title={Text("Delete "+bot.name+"?")},text={Text("Stops the bot and deletes its local source and encrypted token.")},confirmButton={TextButton(onClick={scope.launch{runCatching{RuntimeCoordinator.stopBot(context,bot)};withContext(Dispatchers.IO){SecureTokenStore.remove(context,bot.id);BotFiles.deleteProject(context,bot.id);db.deleteBot(bot.id)};refreshKey++;deleting=null}}){Text("Delete",color=BotRed)}},dismissButton={TextButton(onClick={deleting=null}){Text("Cancel")}})}
}
@Composable private fun AddBotDialog(onDismiss:()->Unit,onSave:(String,String,String)->Unit){
 var name by remember{mutableStateOf("")};var template by remember{mutableStateOf("Basic")};var language by remember{mutableStateOf("JavaScript")}
 var lm by remember{mutableStateOf(false)};var tm by remember{mutableStateOf(false)}
 AlertDialog(onDismissRequest=onDismiss,title={Text("Create bot project")},text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
  OutlinedTextField(name,{name=it.take(40)},label={Text("Bot name")},singleLine=true)
  Text("Language");Box{OutlinedButton(onClick={lm=true}){Text(language)};DropdownMenu(lm,{lm=false}){listOf("JavaScript","Python","BDScript (BDFD)").forEach{DropdownMenuItem(text={Text(it)},onClick={language=it;lm=false})}}}
  Text("Template");Box{OutlinedButton(onClick={tm=true}){Text(template)};DropdownMenu(tm,{tm=false}){listOf("Basic","Moderation","Welcome").forEach{DropdownMenuItem(text={Text(it)},onClick={template=it;tm=false})}}}
 }},confirmButton={TextButton(onClick={if(name.isNotBlank())onSave(name.trim(),template,language)}){Text("Create")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}
@Composable private fun BotEditorDialog(bot:HostedBot,onDismiss:()->Unit,onSave:(String,String)->Unit){
 var source by remember(bot.id){mutableStateOf(bot.sourceCode)};var token by remember{mutableStateOf("")};val bds=bot.language=="BDScript (BDFD)"
 AlertDialog(onDismissRequest=onDismiss,title={Text("Edit "+bot.name+" · "+bot.language)},text={Column(verticalArrangement=Arrangement.spacedBy(9.dp)){
  OutlinedTextField(source,{source=it.take(262144)},label={Text("Source code")},modifier=Modifier.fillMaxWidth(),minLines=7,maxLines=12)
  if(!bds)OutlinedTextField(token,{token=it.take(256)},label={Text("Discord bot token (blank keeps saved token)")},visualTransformation=PasswordVisualTransformation(),singleLine=true,modifier=Modifier.fillMaxWidth())
  else Text("BDScript is stored and editable here; BDFD's platform is required to execute it.",color=BotMuted,fontSize=11.sp)
 }},confirmButton={TextButton(onClick={onSave(source,token)}){Text("Save")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}