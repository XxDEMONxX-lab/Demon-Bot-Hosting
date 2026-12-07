# Demon Bot Hosting

**Android app name:** Demon Bot Hosting  
**Application ID:** `com.demonbothosting.mobile`

Demon Bot Hosting is an Android-first project intended to manage Discord bot hosting on the user's own Android phone.

## Current implementation status

This repository currently contains the native Android application foundation and an automated debug APK build workflow.

Implemented:
- Native Kotlin Android application
- Jetpack Compose dark dashboard
- App navigation shell
- Explicit runtime-not-connected state
- GitHub Actions debug APK build

Not implemented yet:
- Termux runtime integration
- Local hosting API
- User registration and authentication
- Bot process supervision
- Discord bot deployment
- Public web dashboard and HTTPS tunnel
- Multi-user isolation and admin controls

The dashboard intentionally does not display fabricated bot counts, logs, uptime, or resource metrics.

## Build an APK

1. Push the project to the `main` branch, or open **Actions** in GitHub.
2. Select **Build Demon Bot Hosting APK**.
3. Choose **Run workflow** for a manual build.
4. Wait for the workflow to complete successfully.
5. Download the `Demon-Bot-Hosting-APK` artifact.
6. Extract the ZIP and install `app-debug.apk`.

The debug APK is for testing and direct installation. A separately configured release signing process is required for production distribution.

## Local build requirements

- JDK 17
- Android SDK with API 35
- Gradle 8.9

Run:

```bash
gradle --no-daemon assembleDebug
```

APK output:

```
app/build/outputs/apk/debug/app-debug.apk
```

## Security direction

Public arbitrary-code execution is intentionally out of scope for the initial architecture. Running untrusted user programs under a shared Termux account can expose other users' files, credentials, and the host device. Initial bot deployments must use reviewed, owner-controlled templates with per-user authorization and resource limits.

Never commit Discord bot tokens, passwords, signing keys, or tunnel credentials.

## License

No license has been selected yet. Do not assume this repository grants permission to reuse or redistribute its code.
