# Cursor Control (Android)

Unofficial Android companion for [Cursor Cloud Agents API](https://cursor.com/docs/cloud-agent/api/endpoints). Control Cloud and **My Machine** agents from your phone: list, create, stream live output, send follow-ups / steers, and cancel runs.

Not affiliated with Anysphere / Cursor. Requires your own Cursor API key.

## Features

- Sign in with Cursor API key (stored with EncryptedSharedPreferences)
- List agents and open a live detail view
- Create agents on **Cloud** or **My Machine** (self-hosted worker)
- SSE streaming of assistant text, thinking, and tool calls
- Follow-up messages and mid-run **Steer**
- Cancel active run / archive agent

## Requirements

- Android 8.0+ (API 26)
- Android Studio Ladybug+ (or JDK 17+)
- Cursor account with API access
- For “My Machine”: Cursor desktop worker / machine connected and awake

## Setup

1. Open this folder in Android Studio.
2. Sync Gradle (uses Android SDK from `local.properties`).
3. Run on a device or emulator.
4. Paste an API key from Cursor Dashboard → Integrations / API Keys.

## Emulator

AVD name: `CursorControlX86` (API 35, Google APIs, x86_64).

```powershell
.\scripts\start-emulator.ps1
```

Official Android Emulator needs hardware virtualization (WHPX on Windows). It does **not** ship a Windows ARM64 host build. Nested virtualization is also unavailable for Windows 11 ARM guests in Parallels on Apple silicon, so the emulator cannot boot on this machine.

If a physical device is connected:

```powershell
adb devices
.\gradlew.bat installDebug
```

CLI build (needs JDK 17; Android Studio’s bundled JBR 25 is too new for this Gradle):

```powershell
$env:JAVA_HOME = "C:\Users\nolan\Desktop\cursor-control\.jdk\jdk-17"
.\gradlew.bat assembleDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

Install on a connected device:

```powershell
$env:JAVA_HOME = "C:\Users\nolan\Desktop\cursor-control\.jdk\jdk-17"
.\gradlew.bat installDebug
```

## How “remote PC” works

The phone talks to `https://api.cursor.com`. When you create an agent with **My Machine**, Cursor routes tool execution to your connected PC worker. Keep the PC online (and awake) while the agent runs.

This is **not** the official iOS Remote Control product for live IDE chat sessions. It uses the public Cloud Agents API.

## Project layout

```
app/src/main/java/com/cursorcontrol/app/
  data/          # API client, SSE parser, models, secure key store
  ui/auth/       # API key sign-in
  ui/agents/     # list / create / detail
  ui/theme/
```
