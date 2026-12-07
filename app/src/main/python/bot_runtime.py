"""Discord.py worker threads. Bot scripts must expose async main(token)."""
import asyncio
import inspect
import threading

_lock = threading.RLock()
_bots = {}


def start_bot(bot_id, source, token):
    bot_id = str(bot_id)
    with _lock:
        if bot_id in _bots:
            raise RuntimeError("Bot is already running.")
        state = {
            "loop": None,
            "task": None,
            "thread": None,
            "ready": threading.Event(),
            "done": threading.Event(),
            "stop_requested": False,
        }
        _bots[bot_id] = state

    def runner():
        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)
        with _lock:
            state["loop"] = loop
            state["ready"].set()

        namespace = {
            "__name__": "__main__",
            "TOKEN": token,
            "DISCORD_BOT_TOKEN": token,
        }
        try:
            exec(compile(source, "bot_" + bot_id + ".py", "exec"), namespace, namespace)
            main = namespace.get("main")
            if not callable(main) or not inspect.iscoroutinefunction(main):
                raise RuntimeError("Python bot must define async def main(token).")

            task = loop.create_task(main(token))
            with _lock:
                state["task"] = task
                if state["stop_requested"]:
                    task.cancel()
            loop.run_until_complete(task)
        except asyncio.CancelledError:
            pass
        except BaseException as exc:
            print("[Demon Bot Hosting] Python bot failed: " + repr(exc))
        finally:
            bot = namespace.get("bot")
            if bot is not None and hasattr(bot, "close"):
                try:
                    is_closed = getattr(bot, "is_closed", lambda: True)
                    if not is_closed():
                        loop.run_until_complete(bot.close())
                except BaseException as exc:
                    print("[Demon Bot Hosting] cleanup failed: " + repr(exc))

            pending = asyncio.all_tasks(loop)
            for task in pending:
                task.cancel()
            if pending:
                loop.run_until_complete(asyncio.gather(*pending, return_exceptions=True))
            loop.close()
            with _lock:
                if _bots.get(bot_id) is state:
                    _bots.pop(bot_id, None)
            state["done"].set()

    thread = threading.Thread(target=runner, name="DemonBot-" + bot_id, daemon=True)
    state["thread"] = thread
    thread.start()
    return True


def stop_bot(bot_id):
    bot_id = str(bot_id)
    with _lock:
        state = _bots.get(bot_id)
        if state is None:
            return False
        state["stop_requested"] = True

    # Wait until the worker has published its event loop. This closes the
    # race where Stop was tapped immediately after Start and saw no loop.
    if not state["ready"].wait(timeout=5):
        return False

    with _lock:
        loop = state.get("loop")
        task = state.get("task")
        if loop is not None and loop.is_running() and task is not None:
            loop.call_soon_threadsafe(task.cancel)

    if not state["done"].wait(timeout=8):
        return False
    thread = state.get("thread")
    if thread is not None:
        thread.join(timeout=1)
    return True


def stop_all():
    with _lock:
        bot_ids = list(_bots)
    results = [stop_bot(bot_id) for bot_id in bot_ids]
    return all(results)


def status():
    with _lock:
        return list(_bots)
