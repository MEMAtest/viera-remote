# VIERA Remote

Personal Android remote for the Panasonic TX-50DX750B and compatible classic VIERA network-control televisions. Android 8 or later. No ads, accounts, analytics, audio recording or cloud relay. The phone communicates directly with the TV over the home network.

## Install and connect

Install the signed APK on the phone. Android may ask you to allow installation from the browser used to download it. Enable this only for the installation, then disable it again.

Turn on the TV. Connect the phone and TV to the same home network. On the TV select Menu > Network > TV Remote App Settings > TV Remote > On. Check Remote Device List if access is restricted. Tap Find TV in the app, or enter the IPv4 address shown in the TV's Network Status and tap Connect. If no remote key works, the TV's physical controls may be needed for initial setup.

For less light, open Menu > Picture, select Backlight, and use Left. The app does not pretend to expose a direct backlight slider; its navigation keys operate the actual TV menu. Brightness controls dark detail and is a different setting.

Standby wake depends on TV network standby / Powered On by Apps support. Newer encrypted VIERA, Android TV, Fire TV and Vestel protocols are outside this build. An Android phone without an IR transmitter cannot emulate an infrared remote using software alone.

## Build

Java 17, Android SDK 36, Android Gradle Plugin 8.13.0 and Gradle 8.14.3. Set JAVA_HOME and ANDROID_HOME, then run `gradle assembleRelease`. Existing compatible local caches were reused. No runtime third-party libraries are required.

Run the host protocol test by compiling VieraClient.java and tests/ClientTest.java using javac and running com.mema.vieraremote.ClientTest. Debug-only RemoteSmoke instrumentation runs the Android UI against tests/mock-tv.mjs, accessible through emulator address 10.0.2.2. Release APKs exclude that instrumentation.

## Verification boundary

Passed: release build/lint, host SOAP contract tests, denial/fault handling, XML entity rejection, emulator connection and Menu/Down/Left/OK over real HTTP. Actual TX-50DX750B control and installation on the owner's phone still require an on-device test. Purchase identification came from an existing delivery email; no email content, addresses or account data is included in this project.

Protocol references: https://github.com/florianholzapfel/panasonic-viera and Panasonic's TX-50DX750B eHELP. This is an independent personal app, not a Panasonic product.
