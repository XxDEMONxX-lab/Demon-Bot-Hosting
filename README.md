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
- Termux Node.js runtime bridge
- Actual Discord bot process execution and supervision
- Secure bot-token enrollment and encrypted runtime handoff
- Runtime log streaming and crash notifications
- User registration, public dashboard, HTTPS tunnel and multi-user admin controls

**Important:** The foreground service currently keeps the app's host controller visible and reports its real state. It does not claim that Discord bots are running. Actual bot processes must run under the separate Termux Node.js runtime, which is the next integration milestone.

## Phone hosting architecture

- Android app: dashboard, local project metadata, foreground notification and controls.
- Termux: Node.js process runtime on the Android phone.
- Bot runtime: owner-reviewed bot templates only for the initial release.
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
