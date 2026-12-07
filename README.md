# Demon Bot Hosting

Each user runs their own Discord bots on their own Android phone. GitHub Actions builds the APK; it does not host bots.

## Languages
- JavaScript: embedded Node.js Mobile v18.20.4 with Discord.js 14.19.3. One Node runtime supervises multiple bot worker threads.
- Python: embedded Python 3.11 via Chaquopy with discord.py 2.5.2. Python source must define async def main(token) and use await bot.start(token).
- BDScript (BDFD): source editing/storage only. BDFD's platform provides the runtime; this app does not emulate it.

## Security
- Bot tokens are encrypted with AES-GCM using a non-exportable Android Keystore key.
- Tokens are not stored in SQLite, source files, logs, command-line arguments or GitHub.
- Node control listens on 127.0.0.1 and authenticates with a random per-process secret.
- Source files are stored in app-private storage.
- User code runs with this app's Android UID. This is a personal-device runtime, not a multi-tenant sandbox. Only run code you trust.

## Android limitations
A foreground service notification improves process priority but cannot guarantee 24/7 uptime. Android may stop work due to force-stop, reboot, battery optimization, memory pressure, vendor power management or network loss.

## Build
GitHub Actions installs the pinned Discord.js package, downloads the Node.js Mobile Android libraries, provisions Android NDK/CMake and builds the debug APK. Chaquopy embeds Python and installs discord.py.
