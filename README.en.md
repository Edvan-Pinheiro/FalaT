<div align="center">

<img src="fastlane/metadata/android/en-US/images/icon.png" alt="FalaT Logo" width="128" height="128" />

# FalaT

**100% Offline Voice Dictation and Keyboard for Android.**
100% On-Device Local Processing. Zero Cloud. Zero `INTERNET` Permission. Zero Accessibility Service. Auditable Open Source.

[Versão em Português (README.md)](README.md) | [Download APK v1.2.2](https://github.com/Edvan-Pinheiro/FalaT/releases/tag/v1.2.2) | [GitLab Mirror](https://gitlab.com/edvan.org/FalaT) | [Official Website (edvan.org)](https://edvan.org) | [MIT License](LICENSE) | [Third-Party Notices](THIRD_PARTY_NOTICES.md)

</div>

---

## Why FalaT

Most mobile dictation keyboards stream your voice recordings to external cloud servers. **FalaT** brings a complete neural speech engine inside the Android device itself, executing locally in C++17 over `transcribe.cpp` and `ggml` without even declaring network permissions.

- **100% Offline by architecture**: `AndroidManifest.xml` declares neither `android.permission.INTERNET` nor `ACCESS_NETWORK_STATE`. Network sockets are blocked by Android itself.
- **100% On-Device Processing**: microphone capture, voice activity detection (**Silero VAD v6.2**), and neural speech recognition (**Cohere Transcribe 2.0 Nano Q8_0**) run solely on local ARM64 hardware.
- **Zero cloud and zero telemetry**: zero Google Play Services, zero Firebase, zero ad SDKs, no analytics, and `dependenciesInfo` excluded from release APKs.
- **Zero Accessibility Service**: zero instances of `BIND_ACCESSIBILITY_SERVICE`. FalaT relies only on standard Android APIs (`InputMethodService`, optional `SYSTEM_ALERT_WINDOW`, `TileService`, and `Intent.ACTION_SEND`).
- **Auditable open source**: all Kotlin, Jetpack Compose, JNI C++ code, SHA-256 verified model download scripts, and zero-copy POSIX FD mmap patch (`scripts/patches/0001-android-fd-mmap.patch`) are public and reproducible.

---

## Verifiable Manifest Permissions (`aapt2` Output)

Verified directly on the signed `FalaT-v1.2.2-arm64.apk`:

```text
package: com.edvan.falat
uses-permission: name='android.permission.RECORD_AUDIO'
uses-permission: name='android.permission.FOREGROUND_SERVICE'
uses-permission: name='android.permission.FOREGROUND_SERVICE_MICROPHONE'
uses-permission: name='android.permission.POST_NOTIFICATIONS'
uses-permission: name='android.permission.SYSTEM_ALERT_WINDOW'
permission: com.edvan.falat.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION
uses-permission: name='com.edvan.falat.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'
```

| Privacy Audit Check | FalaT v1.2.2 Status | Source Reference |
| :--- | :--- | :--- |
| `android.permission.INTERNET` | Absent (0 declarations) | `app/src/main/AndroidManifest.xml` |
| `BIND_ACCESSIBILITY_SERVICE` | Absent (0 services) | `app/src/main/AndroidManifest.xml` |
| `android:allowBackup` | Disabled (`false`) | `app/src/main/AndroidManifest.xml` |
| `android:usesCleartextTraffic` | Disabled (`false`) | `app/src/main/AndroidManifest.xml` |
| APK `dependenciesInfo` block | Excluded (`false`) | `app/build.gradle.kts` |
| External website (`edvan.org`) | Delegated to browser via `ACTION_VIEW` | `ClipboardHelper.kt` |

---

## Real Screenshots (Dark Theme Showcase)

| 100% Offline Home | Voice Keyboard (Idle RAM Pill) | Active Processing (Wave + Live RAM) |
| :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="240" alt="FalaT Offline Home screen" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="240" alt="FalaT Voice Keyboard with green 107 MB RAM badge" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="240" alt="FalaT Voice Keyboard active wave and 481 MB live RAM badge" /> |

| Inline 15-Option Picker | Voice Engine Settings | Privacy, History Limit and Footer |
| :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="240" alt="Scrollable inline 15-option speech language picker" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="240" alt="Settings screen with live RAM monitor" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="240" alt="Privacy, history limit, and edvan.org footer" /> |

---

## Supported Languages (14 Native Languages + AUTO)

| App Tag | Language | ISO Code | IME Space Label |
| :--- | :--- | :--- | :--- |
| `AUTO` | Automatic (Detect) | `auto` | Adapts to active UI locale |
| `PT-BR` | Portuguese (Brazil) | `pt` | Espaço |
| `EN` | English | `en` | Space |
| `ES` | Spanish | `es` | Espacio |
| `FR` | French | `fr` | Espace |
| `DE` | German | `de` | Leerzeichen |
| `EL` | Greek | `el` | Κενό |
| `IT` | Italian | `it` | Spazio |
| `NL` | Dutch | `nl` | Spatie |
| `PL` | Polish | `pl` | Spacja |
| `ZH` | Chinese | `zh` | 空格 |
| `JA` | Japanese | `ja` | スペース |
| `KO` | Korean | `ko` | 스페이스 |
| `VI` | Vietnamese | `vi` | Cách |
| `AR` | Arabic | `ar` | مسافة |

---

## Verified RAM Lifecycle and Real-Time Keyboard Health Badge

FalaT uses **zero-copy `mmap` directly from the APK** (`transcribe_model_load_fd`) with all native libraries and `.gguf` assets aligned on **16 KB page boundaries (`mod 16384 = 0`)**. With **Keep in RAM** off (default), the model pre-warms in parallel while you speak and cleanly unloads after completion or cancellation (`transcribe_session_free`, `transcribe_model_free`, `munmap`, and `mallopt(M_PURGE)`).

| State | Keyboard Badge | Measured Android `TOTAL PSS` |
| :--- | :--- | :--- |
| Idle (model unloaded) | `● 107 MB` | `109,974 KB` |
| Listening (parallel warmup active) | `● 125 MB` | `128,331 KB` |
| Active inference (`Transcrevendo...`) | `● 481 MB` (peak up to `593 MB`) | `606,849 KB` (measured peak) |
| After unload cleanup | `● 114 MB` to `115 MB` | `117,341 KB` |

`RamHealthClassifier` evaluates both process RAM (`Debug.MemoryInfo.totalPss` / `VmRSS`) and `ActivityManager.MemoryInfo` (`availMem`, `totalMem`, `threshold`, `lowMemory`) in `Dispatchers.IO` every `650 ms` only while the IME is visible:

- **Green (`#22C55E`)**: Healthy RAM headroom.
- **Orange (`#F59E0B`)**: High process spike (`>= 750 MB` or `>= 18%` device RAM) or tightened OS headroom (`< 16%` free).
- **Red (`#EF4444`)**: System `lowMemory` flag active, near LMK threshold, or extreme memory pressure (`>= 35%` device RAM / `>= 1400 MB`).

---

## Reproducible Build and Checksum Verification

```bash
./scripts/setup-native.sh
./scripts/fetch-models.sh
./gradlew testDebugUnitTest lintDebug assembleRelease -PtargetAbis=arm64-v8a --no-daemon
python3 scripts/align_apk_assets.py \
  app/build/outputs/apk/release/app-release-unsigned.apk \
  dist/FalaT-v1.2.2-arm64-aligned.apk
zipalign -c -P 16 4 dist/FalaT-v1.2.2-arm64-aligned.apk
```

### Official Release v1.2.2 Checksums

- **APK**: `FalaT-v1.2.2-arm64.apk` (`534,711,061` bytes, `versionCode 7`, `arm64-v8a`, `minSdk 26`, `targetSdk 35`)
- **APK SHA-256**: `d53520d52a8b29cdc8aec00259dc402dc3a9ef25f2db162b38aabe69367ca173`
- **Signer DN**: `CN=FalaT, OU=Android, O=Edvan Pinheiro, L=Sao Paulo, ST=SP, C=BR` (Scheme v2/v3, `v1=false`)
- **Signing Cert SHA-256**: `916d474878c1ccdd670d789129caa8b44b6dc164dd454b56a7730a95acadbd10`

---

## Roadmap

- Clean packaging metadata for **F-Droid / IzzyOnDroid**.
- Future **iOS and Apple ecosystem** support under the same 100% offline on-device architecture.

---

## License and Credits

Copyright (c) 2026 **Edvan Pinheiro** ([edvan.org](https://edvan.org)).
FalaT source code is released under the **MIT License**. See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for compatible Apache-2.0 and MIT model and library notices (**Cohere Transcribe 2.0 Nano**, **Silero VAD v6.2**, **transcribe.cpp**, and **ggml**).
