<p align="center">
  <img src="monofocus-icon.svg" width="112" alt="MonoFocus icon">
</p>

<h1 align="center">MonoFocus</h1>

<p align="center">
  A calm, monochrome focus app for Android.<br>
  One task. One timer. Zero distractions.
</p>

<p align="center">
  <a href="https://github.com/aarush-ships/monofocus/actions/workflows/android.yml"><img src="https://img.shields.io/github/actions/workflow/status/aarush-ships/monofocus/android.yml?branch=main&label=build&color=1D4ED8&style=flat-square" alt="CI Status"></a>
  <a href="https://github.com/aarush-ships/monofocus/releases/latest"><img src="https://img.shields.io/github/v/release/aarush-ships/monofocus?color=1D4ED8&style=flat-square&label=release" alt="Latest Release"></a>
  <img src="https://img.shields.io/badge/android-8.0%2B-1D4ED8?style=flat-square" alt="Platform">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-1D4ED8?style=flat-square" alt="License"></a>
</p>

<p align="center">
  <a href="https://github.com/aarush-ships/monofocus/releases"><strong>Download Latest APK &rarr;</strong></a>
</p>

> **Based on [Reef](https://github.com/PranavPurwar/Reef) by Pranav Purwar.** Most of MonoFocus's code comes from Reef, used under the MIT License. MonoFocus adds focus audio, the Study Vault, a countdown widget, a scroll-wheel picker and a monochrome redesign. See [NOTICE.md](NOTICE.md) for what came from where.

---

<p align="center">
  <img src="screenshots/home.webp" width="180" alt="Home Screen">
  &nbsp;&nbsp;
  <img src="screenshots/timer.webp" width="180" alt="Focus Timer">
  &nbsp;&nbsp;
  <img src="screenshots/running.webp" width="180" alt="Active Focus Session">
  &nbsp;&nbsp;
  <img src="screenshots/whitelist.webp" width="180" alt="Allowed Apps">
</p>

---

## Features

**Focus & Blocking**
- Simple, Pomodoro, and Count-Up timers with smooth scroll-wheel pickers and haptic ticks
- Strict Mode to block all distracting apps and websites unless explicitly whitelisted
- Daily per-app usage limits and scheduled routines
- Mindful Launch pause before opening distracting apps
- Session history and screen-time statistics

**Study Tools**
- In-app Study Vault to pin and read PDFs during focus sessions
- Allowed Apps quick-launch dock directly inside the focus screen
- Local MP3 background focus audio with automatic pause on rest
- Monochrome home screen widget with live countdown

**Design**
- Strict black-and-white monochrome palette across light and OLED dark themes
- Hairline borders, high-contrast typography, and adaptive monochrome launcher icon
- Fully offline — zero ads, zero tracking, no accounts

---

## Build the APK

### Option 1: GitHub Actions

1. Push to **main** or trigger **Android CI** in the [**Actions**](https://github.com/aarush-ships/monofocus/actions) tab.
2. Download the **`app-debug`** or **`app-release`** artifact (or grab the APK from [**Releases**](https://github.com/aarush-ships/monofocus/releases)).
3. Install the `.apk` on your Android device.

### Option 2: Build Locally

Requirements: JDK 21 and Android SDK Platform 37.

```bash
git clone https://github.com/aarush-ships/monofocus.git
cd MonoFocus
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/`.

---

## Permissions

MonoFocus requests only the on-device permissions needed to block distractions and measure screen time:

- **Accessibility Service** — detects and blocks restricted apps and websites
- **Usage Access** — tracks daily screen time and enforces per-app limits
- **Notifications** — displays live focus countdowns and session reminders

All data remains strictly on your device.

---

## Author & License

Developed by **Aarush**. Released under the [MIT License](LICENSE).

<!-- more-from-aarush-ships -->

---

<p align="center">
  Built by <a href="https://github.com/aarush-ships"><strong>Aarush Gupta</strong></a> · <a href="https://github.com/aarush-ships?tab=repositories">See all projects</a>
</p>

<p align="center"><sub><strong>Developer tools:</strong> <a href="https://github.com/aarush-ships/mcpfort">MCP Fort</a> · <a href="https://github.com/aarush-ships/branchaudit">BranchAudit</a> · <a href="https://github.com/aarush-ships/jlc-lint">jlc-lint</a><br><strong>Android apps:</strong> <a href="https://github.com/aarush-ships/monoalarm">MonoAlarm</a> · <a href="https://github.com/aarush-ships/MonoSpend">MonoSpend</a> · <a href="https://github.com/aarush-ships/shrinkjet">ShrinkJet</a> · <a href="https://github.com/aarush-ships/SplitSheet">SplitSheet</a><br><strong>Self-hosted:</strong> <a href="https://github.com/aarush-ships/partigo">PartiGo</a></sub></p>

---

## Credits

MonoFocus is a fork of **[Reef](https://github.com/PranavPurwar/Reef)** by Pranav Purwar (MIT). Reef's copyright notice is kept in [LICENSE](LICENSE), and [NOTICE.md](NOTICE.md) lists what MonoFocus changed and added.

