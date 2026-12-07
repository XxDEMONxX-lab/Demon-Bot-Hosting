package com.demonbothosting.mobile
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
data class HostedBot(val id:Long,val name:String,val template:String,val language:String,val sourceCode:String,val createdAt:Long)
class BotDatabase(context:Context):SQLiteOpenHelper(context.applicationContext,"demon_bot_hosting.db",null,3){
 override fun onCreate(db:SQLiteDatabase){db.execSQL("""CREATE TABLE bots(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL COLLATE NOCASE UNIQUE,template TEXT NOT NULL,language TEXT NOT NULL DEFAULT 'JavaScript',created_at INTEGER NOT NULL,source_code TEXT NOT NULL DEFAULT '')""")}
 override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int){if(oldVersion<2)db.execSQL("ALTER TABLE bots ADD COLUMN language TEXT NOT NULL DEFAULT 'JavaScript'");if(oldVersion<3)db.execSQL("ALTER TABLE bots ADD COLUMN source_code TEXT NOT NULL DEFAULT ''")}
 fun listBots():List<HostedBot>{val out=mutableListOf<HostedBot>();readableDatabase.query("bots",arrayOf("id","name","template","language","source_code","created_at"),null,null,null,null,"created_at DESC,id DESC").use{c->while(c.moveToNext())out+=HostedBot(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getLong(5))};return out}
 @Throws(SQLiteConstraintException::class) fun addBot(name:String,template:String,language:String):Long{
  val n=name.trim();require(n.isNotEmpty()&&n.length<=40);require(template in ALLOWED_TEMPLATES);require(language in ALLOWED_LANGUAGES)
  val v=ContentValues().apply{put("name",n);put("template",template);put("language",language);put("created_at",System.currentTimeMillis());put("source_code",defaultSource(language))}
  return writableDatabase.insertOrThrow("bots",null,v)
 }
 fun updateSource(id:Long,source:String){require(id>0&&source.length<=262144);val v=ContentValues().apply{put("source_code",source)};check(writableDatabase.update("bots",v,"id=?",arrayOf(id.toString()))==1)}
 fun deleteBot(id:Long)=writableDatabase.delete("bots","id=?",arrayOf(id.toString()))
 private fun defaultSource(language:String)=when(language){
  "Python"->"""import discord
from discord.ext import commands
intents = discord.Intents.default()
intents.message_content = True
bot = commands.Bot(command_prefix="!", intents=intents)
@bot.event
async def on_ready():
    print("Bot connected as " + str(bot.user))
async def main(token):
    await bot.start(token)
"""
  "BDScript (BDFD)"->"// BDScript source. Export this file to use it with BDFD."
  else->"""const { Client, GatewayIntentBits } = require('discord.js');
const client = new Client({ intents: [GatewayIntentBits.Guilds, GatewayIntentBits.GuildMessages, GatewayIntentBits.MessageContent] });
client.once('ready', () => console.log('Bot connected as ' + client.user.tag));
client.login(process.env.DISCORD_BOT_TOKEN);
module.exports = { client, stop: async () => client.destroy() };
"""
 }
 companion object{val ALLOWED_TEMPLATES=setOf("Basic","Moderation","Welcome");val ALLOWED_LANGUAGES=setOf("JavaScript","Python","BDScript (BDFD)")}
}