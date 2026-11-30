# LocalRedirector

Legitimate local traffic analyzer for authorized device analysis only.

## Architecture
- Root iptables OUTPUT chain redirect — captures THIS device's local traffic only
- Embedded mitmproxy (transparent mode) — terminates TLS for inspection
- Upstream SOCKS5/HTTP proxy support — routes via Tor/VPN for privacy
- PCAPNG export — open in Wireshark with SSLKEYLOGFILE
- No VpnService — avoids Tor routing conflicts
- No PREROUTING — does not intercept other devices' traffic

## Requirements
- Android 10+ (API 29)
- Root (Magisk/KernelSU/APatch)
- mitmproxy in PATH (Termux: `pip install mitmproxy` or Kali: `apt install mitmproxy`)
- CA certificate installed on device (Settings → Security → Install Certificate)

## Build
```bash
./gradlew assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

## Kali chroot setup
```bash
apt update && apt install openjdk-17-jdk android-sdk android-ndk gradle
export ANDROID_HOME=/usr/lib/android-sdk
export ANDROID_NDK_HOME=/usr/lib/android-sdk/ndk/26.1.10909125
yes | sdkmanager --licenses
```

## Device runtime
```bash
pip install mitmproxy==11.1.2
tor --SOCKSPort 9050 &
```