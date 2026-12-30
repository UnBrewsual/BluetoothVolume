# Bluetooth Volume

![Bluetooth Volume icon](docs/icon.png)

<img src="docs/screenshot.png" alt="Bluetooth Volume screenshot" width="360">

A single-purpose Android app that remembers a media volume level for each of your paired Bluetooth devices, and applies it automatically when that device connects.

Your car wants 80%. Your earbuds want 40%. Your speaker wants something else entirely. Bluetooth Volume stops the volume roulette every time you switch devices.

## Features

- Per-device media volume, set with a slider for each paired Bluetooth device
- Automatic apply when a device connects (about 1.5 seconds after connection, so the audio route settles first)
- Enable or disable automation per device
- Hide devices you never want to see (old cars, random headsets, that one printer)
- Devices sorted by most recently connected
- Apply Now button and last-applied status, so you can see what it did
- No account, no ads, no analytics, no internet access

## Requirements

- Android 12 (API 31) or newer
- Bluetooth permission (`BLUETOOTH_CONNECT`) so the app can see your paired devices

## How it works

The app listens for Bluetooth connection events. When a device you have enabled connects, it sets the media stream volume (`STREAM_MUSIC`) to the percentage you saved for that device. Settings are stored locally on the phone, keyed by device address. Nothing leaves the device.

## Building

Open the project in Android Studio and run it, or build from the command line:

```
./gradlew assembleDebug
```

## License

MIT. See [LICENSE](LICENSE).
