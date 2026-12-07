# Demon Bot Hosting

**Android app name:** Demon Bot Hosting  
**Application ID:** `com.demonbothosting.mobile`

Demon Bot Hosting is an Android-first project intended to manage Discord bot hosting on the user's own Android phone.

## Current implementation status

Implemented:
- Native Kotlin Android app and Jetpack Compose dashboard
- Local bot project metadata in SQLite
- User-controlled Android foreground host-controller service
- Persistent notification with a Stop action
- Android 13+ notification permission request
- GitHub Actions debug APK workflow

Not implemented yet:
- Embedded Node.js runtime for JavaScript execution
- Embedded Python runtime for Python execution
- Actual Discord bot process execution and supervision
- Secure bot-token enrollment and encrypted runtime handoff
- Runtime log streaming and crash notifications
- BDScript execution (BDFD's runtime is proprietary/platform-bound; editing and import/export only)
- User registration, public dashboard, HTTPS tunnel and multi-user admin controls

**Important:** The foreground service currently keeps the app's host controller visible and reports its real state. It does not claim that Discord bots are running. The project manager now records JavaScript, Python, and BDScript (BDFD) as language choices, but embedded execution engines are not yet integrated. BDScript is editor/import-export only: BDFD-based bots require the BDFD runtime.

## Phone hosting architecture

- Android app: dashboard, local project metadata, foreground notification and controls.
- Embedded Node.js: intended JavaScript runtime inside the APK.
- Embedded Python: intended Python runtime inside the APK.
- BDScript: editing/import/export only; execution remains in BDFD.
- Bot runtime: reviewed templates and strict ownership/resource limits only for the initial release.
- Public access: requires a separately configured HTTPS tunnel and backend.

Android may stop background work because of battery optimization, memory pressure, reboot, or vendor-specific restrictions. This is not guaranteed 24/7 hosting.

## Build an APK

1. Push the project to `main`, or open **Actions** in GitHub.
2. Select **Build Demon Bot Hosting APK** and choose **Run workflow**.
3. Wait for a successful run.
4. Download the `Demon-Bot-Hosting-APK` artifact and extract `app-debug.apk`.

The debug APK is for testing. Production distribution needs a separately configured release signing process.

## Security

Public arbitrary-code execution is intentionally out of scope for the initial architecture. Running untrusted user programs under a shared Termux account can expose other users' files, credentials, and the host device. Initial deployments must use reviewed templates and strict ownership/resource limits.

Never commit Discord bot tokens, passwords, signing keys, or tunnel credentials.

## License

No license has been selected yet. Do not assume this repository grants permission to reuse or redistribute its code.
