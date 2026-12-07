"""Discord.py worker threads. Bot scripts must expose async main(token)."""
import asyncio, inspect, threading
_lock=threading.RLock()
_bots={}
def start_bot(bot_id, source, token):
    bot_id=str(bot_id)
    with _lock:
        if bot_id in _bots: raise RuntimeError("Bot is already running.")
        state={"loop":None,"task":None,"thread":None}
        _bots[bot_id]=state
    def runner():
        loop=asyncio.new_event_loop();asyncio.set_event_loop(loop);state["loop"]=loop
        ns={"__name__":"__main__","TOKEN":token,"DISCORD_BOT_TOKEN":token}
        try:
            exec(compile(source,"bot_"+bot_id+".py","exec"),ns,ns)
            main=ns.get("main")
            if not callable(main) or not inspect.iscoroutinefunction(main):
                raise RuntimeError("Python bot must define async def main(token).")
            task=loop.create_task(main(token));state["task"]=task;loop.run_until_complete(task)
        except asyncio.CancelledError: pass
        except BaseException as exc: print("[Demon Bot Hosting] Python bot failed: "+repr(exc))
        finally:
            bot=ns.get("bot")
            if bot is not None and hasattr(bot,"close") and not getattr(bot,"is_closed",lambda:True)():
                try: loop.run_until_complete(bot.close())
                except BaseException as exc: print("[Demon Bot Hosting] cleanup failed: "+repr(exc))
            pending=asyncio.all_tasks(loop)
            for task in pending: task.cancel()
            if pending: loop.run_until_complete(asyncio.gather(*pending,return_exceptions=True))
            loop.close()
            with _lock: _bots.pop(bot_id,None)
    thread=threading.Thread(target=runner,name="DemonBot-"+bot_id,daemon=True)
    state["thread"]=thread;thread.start();return True
def stop_bot(bot_id):
    with _lock: state=_bots.get(str(bot_id))
    if not state:return False
    loop,task=state.get("loop"),state.get("task")
    if loop is not None and task is not None:loop.call_soon_threadsafe(task.cancel)
    return True
def stop_all():
    with _lock: ids=list(_bots)
    for bot_id in ids:stop_bot(bot_id)
    return True
def status():
    with _lock:return list(_bots)