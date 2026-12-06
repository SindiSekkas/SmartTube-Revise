<p align="center">
  <img src="docs/screenshots/hero.png" alt="you">
</p>

# you.

A YouTube client for Android TV with a new interface, built on [SmartTube](https://github.com/yuliskov/SmartTube).

- Sections in a top bar
- Chapters and SponsorBlock segments on the seek bar
- Highest quality by default
- Sign-in with a QR code
- English and Russian
- Updates itself from GitHub releases

<table>
  <tr>
    <td><img src="docs/screenshots/tv-home.jpg" alt="Home"></td>
    <td><img src="docs/screenshots/tv-player.jpg" alt="Player"></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/tv-upnext.jpg" alt="Up next"></td>
    <td><img src="docs/screenshots/tv-search.jpg" alt="Search"></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/tv-channel.jpg" alt="Channel"></td>
    <td><img src="docs/screenshots/tv-settings.jpg" alt="Settings"></td>
  </tr>
</table>

## Install

Download an APK from the [latest release](https://github.com/SindiSekkas/SmartTube-Revise/releases/latest) and install it on the TV, for example with the Downloader app: `armeabi-v7a` fits most TVs and boxes, `universal` fits any device. It doesn't replace SmartTube: both apps can stay on the TV side by side. When a new version comes out, the app offers to install it.

## Building

JDK 17, the Android SDK and, on Apple Silicon, Rosetta.

```bash
git clone --recursive https://github.com/SindiSekkas/SmartTube-Revise.git
cd SmartTube-Revise
./gradlew :smarttubetv:assembleStyouDebug
adb install -r smarttubetv/build/outputs/apk/styou/debug/you_*_armeabi-v7a.apk
```

## License

MIT. Based on SmartTube by Yuriy Liskov. Not affiliated with YouTube or Google.
