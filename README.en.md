<div align="center">

# 👁️ A2EL

[简体中文](README.md) | [English](README.en.md)

![Release](https://img.shields.io/github/v/release/Charles-or/A2EL)
![Downloads](https://img.shields.io/github/downloads/Charles-or/A2EL/total)
![License](https://img.shields.io/github/license/Charles-or/A2EL)
![Android](https://img.shields.io/badge/Android-12%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF)

</div>

**A2EL (A 20-20-20 Eye Land)** is an open-source 20-20-20 eye-care timer:
it counts screen-on time only, and after 20 minutes of screen time it pops up an island notification reminding you to look 6 meters away and rest for 20 seconds, then automatically starts the next round.

<table align="center">
  <tr>
    <td align="center" width="33%"><img src="docs/images/home-en.jpg" width="100%" alt="Home timer" /></td>
    <td align="center" width="34%"><img src="docs/images/island-en.jpg" width="100%" alt="Island reminder" /></td>
    <td align="center" width="33%"><img src="docs/images/tile-panel-en.jpg" width="100%" alt="Tile panel" /></td>
  </tr>
  <tr>
    <td align="center">Home timer</td>
    <td align="center">Island reminder</td>
    <td align="center">Tile panel</td>
  </tr>
</table>

## ✨ Features

### Timing
- Counts screen-on time only; pauses automatically when the screen goes off and resumes when it turns on; screen-off for the full rest duration counts as a completed rest
- Long breaks: every N rounds the rest is automatically extended (off by default, 2–10 rounds, 10–600 seconds)
- One-off round duration: tap the ring number while idle to change just this round; your custom duration is restored after the rest
- While not timing, the button becomes "Start rest" so you can take a break anytime
- "Pause for N minutes": when time is up it goes straight into a rest with the island; survives process death and reboots
- Sleep window: at the set time the timer stops regardless of screen state; the first screen-on after waking shows a "Good morning" greeting, and 60 seconds without action starts a new day automatically

### Reminders
- Android 16+ Live Update island presentation; Chinese OEM systems such as HyperOS and ColorOS can also show it as an island this way; falls back to a standard notification when unsupported
- Long screen-off prompt: after a long screen-off, turning the screen on asks "Continue / Restart / Rest", defaulting to continue after 15 seconds — handy when you were looking at another device while this screen was off
- Independent feedback for rest start/end: 5 vibration presets + custom patterns, 8 built-in sounds + custom, independent volume, media audio channel, headphones-only when plugged in
- Sounds gently duck other audio before playing — no grabbing, no blasting
- Fullscreen overlay reminder (optional, off by default): when fullscreen games/videos cover the island, a small square card floats during rests (timer as the main element, icon as background watermark / beside the prompt / hidden, top-right 150dp by default, draggable, resizable, theme follows the app); landscape-only to avoid duplicating the island, or true-fullscreen detection in any orientation with root enhancement

### Interface
- Quick Settings tile: tap to start/pause, long-press for a floating panel (ring timer + settings, blurred background)
- Home / Customize / Settings pages, Chinese and English
- Dark mode, frosted glass, adaptive layout (single column on phones, two columns in landscape, navigation rail on tablets)
- All numeric settings save instantly as you type
- Tapping the version number on the About page repeatedly reveals a little easter egg 🍊

### More
- Keeps running after swiping away: foreground service + exact-alarm milestones, no background polling, low battery use
- Data stays on device; backup/restore via JSON files
- Optional root/Shizuku enhancement (start on boot); core features do not depend on it

## Why I made it

The 20-20-20 rule sounds simple; the hard part is remembering. After having vision correction surgery, I wanted to rest my eyes and reduce fatigue while using my phone. Looking for a built-in feature, I found that Android tracks screen time but offers no 20-20-20 reminder (why not is beyond me...). So I built this little app with the help of Muse, and after lots of daily use, debugging and polishing, decided to share it. A2EL does one thing: **track the time you spend staring at the screen**, then gently remind you with an island notification. No interruptions, no network, no sign-up.

## Compatibility
- System requirement: Android 12+
- Island presentation: Android 16 QPR1+ (Live Update)

In theory, A2EL gives the best experience on any Android system with the Live Update mechanism.
My own test device is a Xiaomi 17 running HyperOS 4 (Android 17).

## 📦 Download

Grab the latest APK from [Releases](https://github.com/Charles-or/A2EL/releases) and install it.

## 🔒 Permissions

A2EL has **no network permission** and collects no data. These are the only permissions it declares:

| Permission | Purpose |
|---|---|
| Notifications | Island reminders, screen-off prompt, morning greeting |
| Live Update promotion | Present reminders as an island/capsule |
| Exact alarms | Fire the 20-minute milestone on time |
| Foreground service | Keep timing after swiping away, listen for screen on/off |
| Boot completed | Restore timer state after reboot |
| Vibration | Rest start/end vibration feedback |
| Battery optimization exemption | Prevent the system from freezing the app and delaying reminders (optional) |
| Display over other apps | Fullscreen overlay reminder card (optional, off by default) |

## 🔨 Build

Requires JDK 17 and the Android SDK (platform 37.1 / build-tools 37.0.0):

```bash
./gradlew :app:assembleRelease
```

Release signing needs your own key (`keystore.properties` in the project root, gitignored); without it, release builds fall back to debug signing — fine for testing, not for distribution.

## 🙏 Acknowledgements

- UI library [ItosEO COUI](https://github.com/ItosEO/COUI-Kit) (MPL-2.0)
- Notification sounds are synthesized short tones; see `tools/gen_sounds.py`

## ☕ Support

If A2EL helps you, feel free to treat the author to a snack (´꒳`)

[Support on Afdian](https://afdian.com/a/charles-or) (PayPal accepted for international supporters)

## 📄 License

[MIT License](LICENSE) © 2026 Charles
