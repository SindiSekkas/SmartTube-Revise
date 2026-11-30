<p align="center">
  <img src="docs/screenshots/hero.png" alt="you: YouTube for Android TV">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android_TV-0D0E10?style=for-the-badge&logo=android&logoColor=FF5A45" alt="Android TV">
  <img src="https://img.shields.io/badge/Java-0D0E10?style=for-the-badge&logo=openjdk&logoColor=FF5A45" alt="Java">
  <img src="https://img.shields.io/badge/MIT-0D0E10?style=for-the-badge" alt="MIT">
</p>

A calm YouTube client for the TV. It keeps everything [SmartTube](https://github.com/yuliskov/SmartTube) can do and puts it
in a new interface made for the sofa: one row of sections, large type, a clear focus ring and nothing in the way of the video.

## What it does

- 🎬 **The best picture by default.** Picks the highest resolution and frame rate your TV can decode, then the highest bitrate at that resolution. No bitrate menus to dig through.
- ⏭️ **Sponsor segments skipped.** SponsorBlock is built in: sponsor reads, intros and self-promotion are skipped on their own.
- 🧭 **Made for the remote.** Every screen works with the arrow keys and OK. Focus is always visible and moves smoothly.
- 🔐 **Sign in with your phone.** Point the camera at the QR code on the TV, or type a short code at yt.be/activate. You can also watch without an account.
- 💬 **Comments, chapters, live chat.** One press down in the player: up next, related videos, comments and the description.
- 🌍 **English and Russian.** English by default; switch on the welcome screen or in settings.

## How it looks

<table>
  <tr>
    <td><img src="docs/screenshots/tv-home.jpg" alt="Home"></td>
    <td><img src="docs/screenshots/tv-player.jpg" alt="Player"></td>
  </tr>
  <tr>
    <td align="center"><sub>Home: sections in the top bar, four cards across</sub></td>
    <td align="center"><sub>Player: chapters and sponsor segments on the seek bar</sub></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/tv-upnext.jpg" alt="Up next"></td>
    <td><img src="docs/screenshots/tv-search.jpg" alt="Search"></td>
  </tr>
  <tr>
    <td align="center"><sub>Down in the player: up next, comments, related videos</sub></td>
    <td align="center"><sub>Search with its own keyboard for English and Russian</sub></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/tv-channel.jpg" alt="Channel"></td>
    <td><img src="docs/screenshots/tv-menu.jpg" alt="Video menu"></td>
  </tr>
  <tr>
    <td align="center"><sub>Channel page with tabs and sorting</sub></td>
    <td align="center"><sub>Hold OK on a video for its menu</sub></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/tv-settings.jpg" alt="Settings"></td>
    <td><img src="docs/screenshots/tv-welcome.jpg" alt="Welcome"></td>
  </tr>
  <tr>
    <td align="center"><sub>Settings on one screen</sub></td>
    <td align="center"><sub>First launch: language, quality, sponsor segments</sub></td>
  </tr>
</table>

The mockups the interface follows are in [`design/project`](design/project): one HTML file per screen at 1920×1080.

## Build

You need JDK 17 and the Android SDK. On Apple Silicon also install Rosetta
(`softwareupdate --install-rosetta`): the protobuf compiler the build downloads is an Intel binary.

```bash
git clone --recursive https://github.com/SindiSekkas/SmartTube-Revise.git && cd SmartTube-Revise
export JAVA_HOME=/path/to/jdk-17
./gradlew :smarttubetv:assembleStyouDebug
adb install -r smarttubetv/build/outputs/apk/styou/debug/you_0.1.0_armeabi-v7a.apk
```

Pick the APK for your TV: `armeabi-v7a` for most TVs and boxes, `arm64-v8a` for 64-bit ones, or `universal`.
The `styou` flavor installs as `app.you`, next to SmartTube if you have it.

## Credits and license

you is a fork of [SmartTube](https://github.com/yuliskov/SmartTube) by Yuriy Liskov; the playback engine, YouTube
access and most features are his work. It is not affiliated with YouTube or Google.

MIT, see [LICENSE](LICENSE). The fonts Unbounded, Manrope and JetBrains Mono are under the SIL Open Font License.
