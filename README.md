<div align="center">

<img src="fastlane/metadata/android/pt-BR/images/icon.png" alt="FalaT Logo" width="128" height="128" />

# FalaT

**Ditado e Teclado de Voz 100% Offline para Android.**
Processamento 100% local no dispositivo. Zero nuvem. Zero permissão `INTERNET`. Zero Serviço de Acessibilidade. Código aberto auditável.

[English README](README.en.md) | [Baixar APK v1.2.2](https://github.com/Edvan-Pinheiro/FalaT/releases/tag/v1.2.2) | [Espelho GitLab](https://gitlab.com/edvan.org/FalaT) | [Site Oficial (edvan.org)](https://edvan.org) | [Licença MIT](LICENSE) | [Avisos de Terceiros](THIRD_PARTY_NOTICES.md)

</div>

---

## Por que o FalaT existe

A maioria dos teclados e ditados por voz envia cada gravação do usuário para servidores remotos. O **FalaT** segue a engenharia inversa: coloca uma rede neural de transcrição completa dentro do próprio aparelho Android, executando localmente em C++17 com `transcribe.cpp` e `ggml` sem sequer declarar acesso à rede.

- **100% Offline por arquitetura**: o `AndroidManifest.xml` não solicita `android.permission.INTERNET` nem `ACCESS_NETWORK_STATE`. Mesmo que alguém tentasse enviar um byte para fora, o kernel do Android bloqueia no nível de socket.
- **Processamento 100% Local no Dispositivo**: áudio captado do microfone, detecção de fala (**Silero VAD v6.2**) e inferência neural (**Cohere Transcribe 2.0 Nano Q8_0**) rodam integralmente na CPU ARM64 local.
- **Zero nuvem e zero telemetria**: sem Google Play Services, sem Firebase, sem SDKs de publicidade, sem analytics e com bloco `dependenciesInfo` removido dos artefatos.
- **Zero Serviço de Acessibilidade**: nenhuma instância de `BIND_ACCESSIBILITY_SERVICE`. O FalaT utiliza exclusivamente APIs padrão de Teclado (`InputMethodService`), Sobreposição opcional (`SYSTEM_ALERT_WINDOW`), Bloco Rápido (`TileService`) e `Intent.ACTION_SEND` para áudios compartilhados.
- **Código aberto auditável**: todo o código Kotlin, Jetpack Compose, C++ JNI, scripts de download de modelos por SHA-256 e patch POSIX zero-copy (`scripts/patches/0001-android-fd-mmap.patch`) estão abertos para inspeção e compilação reproduzível.

---

## Prova Real de Permissões (Auditável via `aapt2`)

Saída verificada diretamente no artefato assinado `FalaT-v1.2.2-arm64.apk`:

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

| Verificação de Privacidade | Estado no FalaT v1.2.2 | Onde auditar |
| :--- | :--- | :--- |
| `android.permission.INTERNET` | Ausente (0 declarações) | `app/src/main/AndroidManifest.xml` |
| `BIND_ACCESSIBILITY_SERVICE` | Ausente (0 serviços) | `app/src/main/AndroidManifest.xml` |
| `android:allowBackup` | Desativado (`false`) | `app/src/main/AndroidManifest.xml` |
| `android:usesCleartextTraffic` | Desativado (`false`) | `app/src/main/AndroidManifest.xml` |
| `dependenciesInfo` no APK | Excluído (`false`) | `app/build.gradle.kts` |
| Link externo (`edvan.org`) | Delegado ao navegador via `ACTION_VIEW` | `ClipboardHelper.kt` |

---

## Capturas de Tela Reais (Android em Tema Escuro)

| Início 100% Offline | Teclado de Voz (IME Ocioso) | Teclado Ativo (Onda + RAM ao Vivo) |
| :---: | :---: | :---: |
| <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/1.png" width="240" alt="Tela inicial do FalaT 100% offline" /> | <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/2.png" width="240" alt="Teclado de voz FalaT com badge de RAM em 107 MB" /> | <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/3.png" width="240" alt="Teclado de voz FalaT transcrevendo com onda rosa e badge de 481 MB" /> |

| Seletor Inline (15 Opções) | Ajustes e Motor de Voz | Privacidade, Limite e Rodapé |
| :---: | :---: | :---: |
| <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/4.png" width="240" alt="Seletor rapido inline de 15 idiomas sem sair do teclado" /> | <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/5.png" width="240" alt="Tela de Ajustes com monitor real de RAM e controles" /> | <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/6.png" width="240" alt="Privacidade, limite configuravel de historico e link edvan.org" /> |

---

## Principais Recursos

- **Teclado de Voz (IME) com altura travada de 282dp**: integra ícone de configurações, chip de idioma com seletor rolável inline (sem abandonar o app em uso), botão de troca de teclado apenas com ícone vetorial (`ic_keyboard.xml`), onda sonora orgânica a 60 FPS em `#FF2E88`, botão principal com trava anti-duplo-clique durante transcrição, espaço traduzido por idioma e botões vetoriais de Backspace (com repetição acelerada ao segurar) e Enter.
- **Selo Minimalista de RAM em Tempo Real no Teclado**: posicionado no canto superior direito do cartão central com reserva simétrica de margens para zero colisão com mensagens de status. Atualiza em `Dispatchers.IO` a cada `650 ms` somente enquanto o teclado está visível (`onStartInputView` a `onFinishInputView`), reutilizando drawables sem causar relayout na animação 60 FPS.
- **Bolha Flutuante Magnética (Opcional)**: botão discreto sobre outros apps, anel pulsante `#FF2E88` durante escuta, encaixe magnético nas bordas laterais, gesto para fechar no `X` inferior e cópia automática para a área de transferência.
- **Importação de Áudio Offline (`ACTION_SEND audio/*`)**: recebe áudios do WhatsApp e outros apps (`.opus`, `.ogg`, `.m4a`, `.mp3`, `.wav`), decodifica localmente via `MediaExtractor` + `MediaCodec`, reamostra para 16 kHz mono e divide em janelas contínuas por streaming em arquivo temporário PCM16 sem teto rígido de duração.
- **Interface Multilíngue e Defaults Enxutos**: Português (Brasil), Inglês e Espanhol na interface com detecção automática de idioma por aplicativo no Android 13+ (`LocaleManager`). Padrão de fábrica privado e leve: fala em `PT-BR`, pontuação automática ligada, pausa automática desligada, manter na RAM desligado, bolha e notificação fixa desligadas e histórico local limitado a 5 itens (configurável em `0`, `5`, `10`, `25` ou `50`).
- **Mapeamento Amigável de Erros**: `FriendlyErrorMapper` traduz falhas técnicas do motor nativo, permissões ou cancelamentos em mensagens claras sem expor jargões ou stacktraces na tela.

---

## Idiomas Suportados (14 Idiomas Nativos + AUTO)

Todos os idiomas rodam 100% localmente através do **Cohere Transcribe 2.0 Nano (Q8_0 GGUF)**:

| Tag no App | Idioma | Código ISO | Etiqueta Espaço (IME) |
| :--- | :--- | :--- | :--- |
| `AUTO` | Automático (Detectar) | `auto` | Adapta ao idioma do app |
| `PT-BR` | Português (Brasil) | `pt` | Espaço |
| `EN` | Inglês | `en` | Space |
| `ES` | Espanhol | `es` | Espacio |
| `FR` | Francês | `fr` | Espace |
| `DE` | Alemão | `de` | Leerzeichen |
| `EL` | Grego | `el` | Κενό |
| `IT` | Italiano | `it` | Spazio |
| `NL` | Holandês | `nl` | Spatie |
| `PL` | Polonês | `pl` | Spacja |
| `ZH` | Chinês | `zh` | 空格 |
| `JA` | Japonês | `ja` | スペース |
| `KO` | Coreano | `ko` | 스페이스 |
| `VI` | Vietnamita | `vi` | Cách |
| `AR` | Árabe | `ar` | مسافة |

---

## Ciclo Comprovado de Memória RAM e Classificador em 3 Cores

O FalaT utiliza **zero-copy `mmap` direto do APK** via descritor de arquivo (`transcribe_model_load_fd`) com todos os modelos GGUF e bibliotecas nativas `.so` alinhados em fronteiras de **16 KB (`mod 16384 = 0`)**. Quando a opção **Manter na RAM** está desligada (padrão), o modelo é carregado em paralelo durante a fala e liberado logo após a transcrição com `transcribe_session_free`, `transcribe_model_free`, `munmap` e `mallopt(M_PURGE)`.

### Medição Real Observada no Android (v1.2.2)

| Estado do Processo | Selo no Teclado | Medição Real Android (`TOTAL PSS`) |
| :--- | :--- | :--- |
| Em repouso (modelo descarregado) | `● 107 MB` | `109.974 KB` |
| Ouvindo (pré-aquecimento paralelo em curso) | `● 125 MB` | `128.331 KB` |
| Processamento ativo (pesos mapeados e ativos) | `● 481 MB` (pico até `593 MB`) | `606.849 KB` (pico medido) |
| Após encerrar e descarregar | `● 114 MB` a `115 MB` | `117.341 KB` |

### Classificação de Saúde da RAM (`RamHealthClassifier`)

O indicador combina o uso real do processo (`Debug.MemoryInfo.totalPss` com fallback `VmRSS`) e a pressão real do sistema (`ActivityManager.MemoryInfo`: `availMem`, `totalMem`, `threshold` e `lowMemory`):

| Cor do Selo | Nível | Critério Técnico Real |
| :--- | :--- | :--- |
| Verde (`#22C55E`) | Saudável | Memória do aparelho folgada e processo dentro da faixa normal |
| Laranja (`#F59E0B`) | Atenção | Pico de processo elevado (`>= 750 MB` ou `>= 18%` da RAM total) ou folga reduzida (`< 16%` livre) |
| Vermelho (`#EF4444`) | Crítico | `lowMemory` ativo no sistema, proximidade ao limiar de kill (`threshold`) ou uso extremo (`>= 35%` da RAM total / `>= 1400 MB`) |

---

## Compilação Reproduzível e Auditoria de Build

### Pré-requisitos

- **JDK 17**
- **Android SDK** (`compileSdk 35`, `targetSdk 35`, `minSdk 26`)
- **Android NDK `28.2.13676358`** e **CMake `3.31.6`**
- Ferramentas padrão Linux (`curl`, `git`, `python3`, `sha256sum`)

### Passos para compilar a partir do código-fonte

```bash
# 1. Clonar o commit fixado (fcdf11c) de transcribe.cpp + ggml e aplicar o patch zero-copy mmap por FD
./scripts/setup-native.sh

# 2. Baixar os dois modelos GGUF oficiais com validacao obrigatoria de SHA-256
./scripts/fetch-models.sh

# 3. Rodar todos os 73 testes unitarios/Robolectric (SDKs 26 a 35) e o Android Lint
./gradlew testDebugUnitTest lintDebug --no-daemon

# 4. Compilar o APK Release arm64-v8a sem bloqueio de pagina
./gradlew assembleRelease -PtargetAbis=arm64-v8a --no-daemon

# 5. Alinhar bibliotecas ELF e modelos GGUF em fronteiras exatas de 16 KB (mod 16384 = 0)
python3 scripts/align_apk_assets.py \
  app/build/outputs/apk/release/app-release-unsigned.apk \
  dist/FalaT-v1.2.2-arm64-aligned.apk

# 6. Verificar alinhamento de 16 KB e assinar com apksigner (esquemas v2/v3 sem v1 para preservar offsets)
zipalign -c -P 16 4 dist/FalaT-v1.2.2-arm64-aligned.apk
apksigner sign \
  --ks "$FALAT_KEYSTORE" \
  --v1-signing-enabled false \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out dist/FalaT-v1.2.2-arm64.apk \
  dist/FalaT-v1.2.2-arm64-aligned.apk
```

---

## Verificação de Integridade e Assinatura (v1.2.2)

### Artefato Final de Release

| Item | Valor Oficial |
| :--- | :--- |
| Arquivo | `FalaT-v1.2.2-arm64.apk` |
| Versão / `versionCode` | `1.2.2` / `7` |
| Pacote Android | `com.edvan.falat` |
| Arquitetura | `arm64-v8a` (mínimo Android 8.0 Oreo, API 26) |
| Tamanho exato | `534.711.061` bytes |
| **SHA-256 do APK** | `d53520d52a8b29cdc8aec00259dc402dc3a9ef25f2db162b38aabe69367ca173` |
| Assinatura APK | Scheme v2 e v3 (`v1=false`) |
| Certificado (`DN`) | `CN=FalaT, OU=Android, O=Edvan Pinheiro, L=Sao Paulo, ST=SP, C=BR` |
| **SHA-256 do Certificado** | `916d474878c1ccdd670d789129caa8b44b6dc164dd454b56a7730a95acadbd10` |

Para validar localmente antes de instalar:

```bash
sha256sum -c SHA256SUMS.txt
apksigner verify --verbose --print-certs FalaT-v1.2.2-arm64.apk
zipalign -c -P 16 4 FalaT-v1.2.2-arm64.apk
```

### Modelos Embutidos (Validados em Build)

| Arquivo GGUF | Tamanho | Licença | SHA-256 |
| :--- | :--- | :--- | :--- |
| `cohere-transcribe-2.0-nano-Q8_0.gguf` | `527.797.280` bytes | Apache-2.0 | `2afb16bce03e75f2c25aefc3dbc0eaba8734a98a6ddb3bba50147d6b6fcbcd89` |
| `silero-vad-v6.2-F32.gguf` | `1.241.056` bytes | MIT | `0d871a800c420fdd5d1b17a3aea4296d1c39608f0ff4a9295eb76457eb1c88e6` |

---

## Roadmap

- Submissão e empacotamento limpo para **F-Droid / IzzyOnDroid**.
- Suporte futuro planejado para **iOS e ecossistema Apple** mantendo a mesma filosofia 100% offline no dispositivo.

---

## Licença e Créditos

Copyright (c) 2026 **Edvan Pinheiro** ([edvan.org](https://edvan.org)).
Código-fonte do FalaT licenciado sob **MIT License**. Consulte [LICENSE](LICENSE) e [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) para os termos completos do modelo **Cohere Transcribe 2.0 Nano** (Apache License 2.0), **Silero VAD v6.2** (MIT License), **transcribe.cpp** (MIT License) e **ggml** (MIT License).
