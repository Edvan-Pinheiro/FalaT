<div align="center">

<a href="https://edvan.org/projetos/falat/"><img src="docs/media/banner_hero_16x9.png" alt="FalaT - 100% Offline Voice Dictation and Keyboard for Android" width="100%" /></a>

# FalaT

**100% Offline Voice Dictation and Keyboard for Android.**
100% On-Device Local Processing. Zero Cloud. Zero `INTERNET` Permission. Zero Accessibility Service. Auditable Open Source.

**[Download APK v1.3.0 (arm64-v8a)](https://github.com/Edvan-Pinheiro/FalaT/releases/download/v1.3.0/FalaT-v1.3.0-arm64.apk)** · **[Official Page (edvan.org/projetos/falat)](https://edvan.org/projetos/falat/)** · **[Release v1.3.0](https://github.com/Edvan-Pinheiro/FalaT/releases/tag/v1.3.0)** · **[GitLab Mirror](https://gitlab.com/edvan.org/FalaT)** · **[Versão em Português](README.md)** · **[MIT License](LICENSE)**

<br />

| **0 bytes to the cloud** | **14 languages + AUTO** | **107 MB at rest** | **Accent Color v1.3.0** |
| :---: | :---: | :---: | :---: |
| No `INTERNET` permission in kernel | Inline picker inside the keyboard | Auto-unloads weights after dictation | 6 presets, HSV picker and dynamic icon |

</div>

---

## Visual Showcase: FalaT in Action

All voice processing runs directly inside your Android phone with zero external servers and zero telemetry. Explore the official visual showcase:

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_01_privacidade_zero_nuvem_1x1.png" width="420" alt="Zero bytes sent to the cloud: 100% offline privacy by architecture" /><br />
      <strong>Zero Cloud by Architecture</strong><br />
      <sub>0 bytes leave your device and local history can be turned down to 0 items.</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_02_anatomia_teclado_pixel_1x1.png" width="420" alt="FalaT Voice Keyboard anatomy showing inline language picker, live RAM badge, and one-tap speech" /><br />
      <strong>Built-In Voice Keyboard (282dp)</strong><br />
      <sub>Inline language switcher, live RAM health badge, and one-tap speech capture.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_03_imersao_whatsapp_chat_1x1.png" width="420" alt="Dictate directly inside messaging apps without leaving the conversation" /><br />
      <strong>Direct Chat Dictation</strong><br />
      <sub>Speak directly inside messaging apps via standard Android InputMethodService.</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_04_imersao_notas_email_1x1.png" width="420" alt="Airplane mode dictation for notes and email with zero signal" /><br />
      <strong>Airplane Mode Ready</strong><br />
      <sub>Dictate notes, drafts, and emails anywhere with zero network signal.</sub>
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_05_ram_inteligente_1x1.png" width="420" alt="Smart RAM lifecycle: 107 MB idle, 481 MB active, 117 MB released" /><br />
      <strong>Smart RAM Management</strong><br />
      <sub>107 MB idle, 481 MB transcribing, then promptly unloaded after completion.</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_06_14_idiomas_inline_1x1.png" width="420" alt="14 offline languages plus AUTO inside the keyboard" /><br />
      <strong>14 Languages + AUTO</strong><br />
      <sub>Switch languages inline inside the keyboard without opening Settings.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_07_open_source_auditavel_1x1.png" width="420" alt="Auditable open source on GitHub and GitLab with zero INTERNET permission" /><br />
      <strong>Auditable Open Source</strong><br />
      <sub>Inspect every permission and build your own signed APK from GitHub or GitLab.</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_08_story_lancamento_9x16.png" height="420" alt="Full showcase of FalaT app and Voice Keyboard transcribing 100% offline with zero cloud" /><br />
      <strong>Speak. Turn to Text. Zero Cloud.</strong><br />
      <sub>End-to-end offline speech recognition and text insertion on Android.</sub>
    </td>
  </tr>
</table>

---

## What is New in v1.3.0: Dynamic Accent Color

Starting with `1.3.0`, customize the highlight color across the app, Voice Keyboard, Floating Bubble, and even your Android launcher icon without restarting:

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/08_ajustes_accent_color.png" width="260" alt="FalaT v1.3.0 Settings showing Accent Color selector with 6 presets and free HSV picker" /><br />
      <strong>Accent Color Selector in Settings</strong><br />
      <sub>6 curated presets plus a full HSV color picker with automatic WCAG contrast and safe launcher icon switching via <code>activity-alias</code>.</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/09_ime_tema_azul.png" width="260" alt="FalaT Voice Keyboard in Soft Blue theme with two-layer white and blue vector mark" /><br />
      <strong>Two-Layer Dynamic Brand Mark</strong><br />
      <sub>The white <code>T</code> + megaphone stay crisp while the two sound wave strokes adapt live to your selected accent alongside the live RAM pill (106 MB).</sub>
    </td>
  </tr>
</table>

---

## Full End-to-End Flow (Real Dark Theme Screenshots)

<table>
  <tr>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="220" alt="FalaT Offline Home screen" /><br />
      <strong>1. 100% Offline Home</strong><br />
      <sub>Tap to dictate or import local audio files.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="220" alt="FalaT Voice Keyboard with green 107 MB RAM badge" /><br />
      <strong>2. Idle Keyboard (107 MB)</strong><br />
      <sub>Locked 282dp height with live green RAM badge.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="220" alt="FalaT Voice Keyboard active wave and 481 MB live RAM badge" /><br />
      <strong>3. Active Wave (481 MB)</strong><br />
      <sub>60 FPS waveform with live process memory feedback.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="220" alt="Scrollable inline 15-option speech language picker" /><br />
      <strong>4. Inline 15-Option Picker</strong><br />
      <sub>AUTO plus 14 native languages inside the keyboard.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="220" alt="Settings screen with live RAM monitor" /><br />
      <strong>5. Engine Settings</strong><br />
      <sub>Punctuation, silence stop, RAM policy, bubble, and IME controls.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="220" alt="Privacy, history limit, and edvan.org footer" /><br />
      <strong>6. Privacy and History Limit</strong><br />
      <sub>Configurable local limit (0 to 50 items) and instant clear.</sub>
    </td>
  </tr>
</table>

<div align="center">

**[Download APK v1.3.0 Now](https://github.com/Edvan-Pinheiro/FalaT/releases/download/v1.3.0/FalaT-v1.3.0-arm64.apk)** · **[Explore Interactive Project Page at edvan.org/projetos/falat](https://edvan.org/projetos/falat/)** · **[Inspect SHA256SUMS.txt](https://github.com/Edvan-Pinheiro/FalaT/releases/download/v1.3.0/SHA256SUMS.txt)**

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

Verified directly on the signed `FalaT-v1.3.0-arm64.apk`:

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

| Privacy Audit Check | FalaT v1.3.0 Status | Source Reference |
| :--- | :--- | :--- |
| `android.permission.INTERNET` | Absent (0 declarations) | `app/src/main/AndroidManifest.xml` |
| `BIND_ACCESSIBILITY_SERVICE` | Absent (0 services) | `app/src/main/AndroidManifest.xml` |
| `android:allowBackup` | Disabled (`false`) | `app/src/main/AndroidManifest.xml` |
| `android:usesCleartextTraffic` | Disabled (`false`) | `app/src/main/AndroidManifest.xml` |
| APK `dependenciesInfo` block | Excluded (`false`) | `app/build.gradle.kts` |
| External website (`edvan.org`) | Delegated to browser via `ACTION_VIEW` | `ClipboardHelper.kt` |

---

## Security, Privacy, and Honest Engineering Architecture (Verifiable Guarantees)

**FalaT** is built as an honest, auditable open-source tool for everyday mobile dictation. Every privacy guarantee below is enforced by Android OS sandboxing and can be independently verified in the source tree and signed APK:

### 1. Kernel-Level Network Isolation (Zero Audio or Text Egress)

- **Zero network permissions:** `app/src/main/AndroidManifest.xml` declares neither `android.permission.INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, nor `CHANGE_NETWORK_STATE`. Without `INTERNET`, Android denies the `inet` kernel GID to the app process, causing the Linux kernel to block any `AF_INET`/`AF_INET6` socket call across Kotlin, third-party dependencies, and native C++ libraries.
- **Zero HTTP clients and zero WebViews:** the codebase contains zero references to `Socket`, `ServerSocket`, `HttpURLConnection`, `URL`, `OkHttp`, `Retrofit`, `Ktor`, or `WebView`. The single external link (`EDVAN_WEBSITE_URL = "https://edvan.org"` in `MainActivity.kt`) triggers only upon explicit user tap in Settings and delegates to the system browser via `Intent(Intent.ACTION_VIEW)` in `ClipboardHelper.kt`.
- **No runtime downloads:** both GGUF models (`cohere-transcribe-2.0-nano-Q8_0.gguf` and `silero-vad-v6.2-F32.gguf`) are SHA-256 verified at build time (`scripts/fetch-models.sh`) and bundled directly inside the APK.

### 2. Ephemeral Local Audio Pipeline (100% On-Device Processing)

- **Capture and immediate cleanup:** `AudioCaptureController.kt` records 16 kHz mono PCM16 audio (`AudioSource.VOICE_RECOGNITION`) into a private temporary file under `context.cacheDir` (`falat_cap_*.pcm`), `AudioChunker.kt` segments speech into bounded windows of up to 30 seconds at quiet RMS pauses, and `DictationCoordinator.kt` deletes the temporary file inside its `finally` block right after completion or cancellation.
- **Offline audio import:** shared audio files received via `Intent.ACTION_SEND` (`audio/*`) or the local picker are decoded locally via `MediaExtractor` + `MediaCodec` and an embedded RIFF/WAV parser (`OfflineAudioDecoder.kt`).
- **Native CPU inference and explicit heap purge:** `falat_jni.cpp` executes pinned `transcribe.cpp` (`fcdf11c`) + `ggml` with `TRANSCRIBE_BACKEND_CPU`, mapping weights directly from the APK via `pread` and `mmap` (`transcribe_model_load_fd`). After inference, the intermediate native PCM vector is swapped/freed (`std::vector<float>().swap(pcm)`), and unloading (`nativeUnloadAsr`) frees sessions, unmaps weights, and trims native heaps (`mallopt(M_PURGE)` / `M_PURGE_ALL` and `malloc_trim(0)`).

### 3. Zero Screen Capture, Zero Third-Party Screenshots, and Zero `AccessibilityService`

- **No screen capture APIs:** FalaT never requests or uses `MediaProjection`, `VirtualDisplay`, `PixelCopy`, screen recording, or window scraping.
- **Zero `BIND_ACCESSIBILITY_SERVICE`:** FalaT declares no accessibility services and inspects no third-party view hierarchies. Text insertion inside other apps uses only Android's standard `InputMethodService` (`FalaTImeService` via `currentInputConnection?.commitText(...)`) or user-initiated clipboard copy (`ClipboardManager`).
- **Strict scope of optional Floating Bubble:** `OverlayDictationService.kt` uses `SYSTEM_ALERT_WINDOW` (`TYPE_APPLICATION_OVERLAY` with `FLAG_NOT_FOCUSABLE`) solely to render the floating dictation button. On Android, overlay window permission does not grant read access to screen pixels or content belonging to other apps.

### 4. Zero Telemetry, Zero Trackers, and Auditable Dependencies

- **Minimal dependency graph (`gradle/libs.versions.toml`):** only official AndroidX Core, Activity Compose, Lifecycle, DataStore Preferences, Jetpack Compose Material 3, and Kotlin Coroutines. Zero Google Play Services, zero Firebase, zero Crashlytics, zero ad SDKs, and zero analytics.
- **Zero dynamic code loading:** no `DexClassLoader`, no hidden native downloads, and no device identifier collection (no IMEI, Android ID, MAC address, or location access).
- **Private user-controlled local storage:** settings live locally in `DataStore` (`falat_prefs` via `SpeechPreferences.kt`), optional transcript history (`filesDir/transcript_history.json` via `TranscriptHistoryRepo.kt`) defaults to 5 entries and can be set to `0` (disabled with immediate file deletion), and local diagnostic logs (`noBackupFilesDir/crash_log.txt` via `CrashLogger.kt`) are capped at 64 KB and never transmitted.
- **Hardened manifest flags:** `android:allowBackup="false"`, `android:usesCleartextTraffic="false"`, and `dependenciesInfo { includeInApk = false; includeInBundle = false }`.

### 5. Independent Binary Verification Checklist

Anyone can audit the published release APK directly before installing:

| Audit Surface | Guaranteed Property | Verification Command (`FalaT-v1.3.0-arm64.apk`) |
| :--- | :--- | :--- |
| Network permissions | Zero `INTERNET` and zero `ACCESS_NETWORK_STATE` | `aapt2 dump permissions FalaT-v1.3.0-arm64.apk` |
| Manifest and services | Zero `BIND_ACCESSIBILITY_SERVICE`, `allowBackup="false"` | `aapt2 dump xmltree --file AndroidManifest.xml FalaT-v1.3.0-arm64.apk` |
| Trackers and capture | Zero `MediaProjection`, Firebase, GMS, or ad SDKs | Inspect DEX classes or `app/build.gradle.kts` and `gradle/libs.versions.toml` |
| 16 KB alignment and signing | 16 KB boundaries (`mod 16384 = 0`) + v2/v3 signatures | `zipalign -c -P 16 4 FalaT-v1.3.0-arm64.apk` and `apksigner verify --verbose --print-certs` |
| Artifact checksum | Exact SHA-256 match against release manifest | `sha256sum -c SHA256SUMS.txt` |

> **Ongoing commitment (v1.3.0 and future releases):** the dynamic Accent Color selector introduced in v1.3.0 uses only local DataStore preferences and static `activity-alias` launcher declarations, preserving zero `INTERNET`, zero `AccessibilityService`, and zero telemetry.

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
  dist/FalaT-v1.3.0-arm64-aligned.apk
zipalign -c -P 16 4 dist/FalaT-v1.3.0-arm64-aligned.apk
```

### Official Release v1.3.0 Checksums

- **APK**: `FalaT-v1.3.0-arm64.apk` (`535,092,767` bytes, `versionCode 8`, `arm64-v8a`, `minSdk 26`, `targetSdk 35`)
- **APK SHA-256**: `a1aa18de6b7c426b86cc1e4ee00f80eca0cdc91c6f75f86523520f6c0911fc32`
- **Signer DN**: `CN=FalaT, OU=Android, O=Edvan Pinheiro, L=Sao Paulo, ST=SP, C=BR` (Scheme v2/v3, `v1=false`)
- **Signing Cert SHA-256**: `916d474878c1ccdd670d789129caa8b44b6dc164dd454b56a7730a95acadbd10`

---

## Roadmap

- Clean packaging metadata for **F-Droid / IzzyOnDroid**.
- Future **iOS and Apple ecosystem** support under the same 100% offline on-device architecture.

---

## License and Credits

Copyright (c) 2026 **Edvan Pinheiro** ([edvan.org/projetos/falat](https://edvan.org/projetos/falat/) · [edvan.org](https://edvan.org)).
FalaT source code is released under the **MIT License**. See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for compatible Apache-2.0 and MIT model and library notices (**Cohere Transcribe 2.0 Nano**, **Silero VAD v6.2**, **transcribe.cpp**, and **ggml**).
