<div align="center">

<a href="https://edvan.org/projetos/falat/"><img src="docs/media/banner_hero_16x9.png" alt="FalaT - Sua voz vira texto. Sem sair do celular." width="100%" /></a>

# FalaT

**Ditado e Teclado de Voz 100% Offline para Android.**
Sua voz vira texto localmente no aparelho. Zero nuvem. Zero permissão `INTERNET`. Zero Serviço de Acessibilidade. Código aberto auditável.

**[Baixar APK v1.3.0 (arm64-v8a)](https://github.com/Edvan-Pinheiro/FalaT/releases/download/v1.3.0/FalaT-v1.3.0-arm64.apk)** · **[Página Oficial (edvan.org/projetos/falat)](https://edvan.org/projetos/falat/)** · **[Release v1.3.0](https://github.com/Edvan-Pinheiro/FalaT/releases/tag/v1.3.0)** · **[Espelho GitLab](https://gitlab.com/edvan.org/FalaT)** · **[English README](README.en.md)** · **[Licença MIT](LICENSE)**

<br />

| **0 bytes na nuvem** | **14 idiomas + AUTO** | **107 MB em repouso** | **Accent Color v1.3.0** |
| :---: | :---: | :---: | :---: |
| Sem permissão `INTERNET` no kernel | Troca inline sem sair do teclado | Descarrega o motor após ditar | 6 tons suaves, seletor HSV e ícone dinâmico |

</div>

---

## Vitrine Visual: O FalaT em Ação

Todo o processamento de voz acontece dentro do próprio Android, sem servidores intermediários e sem telemetria. Veja os destaques visuais oficiais do projeto:

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_01_privacidade_zero_nuvem_1x1.png" width="420" alt="Sua voz nunca sai do seu celular: 0 bytes enviados para a nuvem" /><br />
      <strong>Zero Nuvem por Arquitetura</strong><br />
      <sub>0 bytes enviados para servidores externos e histórico local opcional até 0 itens.</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_02_anatomia_teclado_pixel_1x1.png" width="420" alt="Anatomia do Teclado de Voz FalaT com idioma inline, RAM ao vivo e toque único" /><br />
      <strong>Teclado de Voz Integrado (282dp)</strong><br />
      <sub>Seletor inline de idioma, selo ao vivo de RAM e ditado em um toque.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_03_imersao_whatsapp_chat_1x1.png" width="420" alt="Dite no chat sem digitar uma letra: transcrição local dentro do WhatsApp" /><br />
      <strong>Ditado Direto em Mensageiros</strong><br />
      <sub>Fale diretamente no chat com inserção nativa via InputMethodService.</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_04_imersao_notas_email_1x1.png" width="420" alt="Modo avião. Mente livre: dite notas e e-mails sem sinal e sem nuvem" /><br />
      <strong>Modo Avião, Mente Livre</strong><br />
      <sub>Dite notas, roteiros e e-mails mesmo sem conexão ou sinal de rede.</sub>
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_05_ram_inteligente_1x1.png" width="420" alt="Gestão automática de RAM: 107 MB em repouso, 481 MB ativo e 117 MB liberado" /><br />
      <strong>Gestão Inteligente de RAM</strong><br />
      <sub>107 MB parado, 481 MB transcrevendo e liberação automática ao terminar.</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_06_14_idiomas_inline_1x1.png" width="420" alt="14 idiomas mais AUTO em um toque direto no teclado" /><br />
      <strong>14 Idiomas + AUTO em 1 Toque</strong><br />
      <sub>Troque o idioma no próprio teclado sem abrir configurações.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_07_open_source_auditavel_1x1.png" width="420" alt="Código aberto auditável no GitHub e GitLab com ZERO INTERNET no AndroidManifest" /><br />
      <strong>Código Aberto Auditável</strong><br />
      <sub>Inspecione permissões e compile seu próprio APK no GitHub ou GitLab.</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/ad_08_story_lancamento_9x16.png" height="420" alt="Visão completa do app FalaT e Teclado de Voz transcrevendo 100% offline sem nuvem" /><br />
      <strong>Fale. Vire Texto. Zero Nuvem.</strong><br />
      <sub>Do microfone à inserção direta em qualquer aplicativo, tudo offline no Android.</sub>
    </td>
  </tr>
</table>

---

## Novidades da v1.3.0: Accent Color e Identidade Dinâmica

A partir da versão `1.3.0`, você personaliza a cor de destaque do aplicativo, do Teclado de Voz, da Bolha Flutuante e até do ícone na tela inicial do Android sem reiniciar o app:

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/08_ajustes_accent_color.png" width="260" alt="Tela de Ajustes da v1.3.0 com seletor Accent Color, 6 presets e seletor HSV livre" /><br />
      <strong>Seletor Accent Color nos Ajustes</strong><br />
      <sub>6 tons suaves oficiais mais seletor livre HSV com contraste WCAG automático e troca do ícone no launcher via <code>activity-alias</code>.</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/media/09_ime_tema_azul.png" width="260" alt="Teclado de Voz FalaT no tema Azul Suave com logotipo vetorial de duas camadas" /><br />
      <strong>Teclado de Voz e Marca em 2 Camadas</strong><br />
      <sub>O <code>T</code> e o megafone permanecem brancos enquanto as 2 ondas sonoras adotam a cor ativa em tempo real (junto ao selo de RAM ao vivo).</sub>
    </td>
  </tr>
</table>

---

## Fluxo Completo em Telas Reais (Android em Tema Escuro)

<table>
  <tr>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/1.png" width="220" alt="Tela inicial do FalaT 100% offline" /><br />
      <strong>1. Início 100% Offline</strong><br />
      <sub>Ditado direto ou importação de áudio do aparelho.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/2.png" width="220" alt="Teclado de voz FalaT com badge de RAM em 107 MB" /><br />
      <strong>2. Teclado Ocioso (107 MB)</strong><br />
      <sub>Altura fixa de 282dp com selo verde de RAM em repouso.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/3.png" width="220" alt="Teclado de voz FalaT transcrevendo com onda ativa e badge de 481 MB" /><br />
      <strong>3. Transcrição Ativa (481 MB)</strong><br />
      <sub>Onda sonora a 60 FPS e indicador de memória em tempo real.</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/4.png" width="220" alt="Seletor rápido inline de 15 idiomas sem sair do teclado" /><br />
      <strong>4. Seletor Inline (15 Opções)</strong><br />
      <sub>AUTO e 14 idiomas com rolagem dentro do próprio teclado.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/5.png" width="220" alt="Tela de Ajustes com monitor real de RAM e controles" /><br />
      <strong>5. Ajustes e Motor Local</strong><br />
      <sub>Pontuação, pausa por silêncio, RAM, bolha e atalhos.</sub>
    </td>
    <td align="center" valign="top" width="33%">
      <img src="fastlane/metadata/android/pt-BR/images/phoneScreenshots/6.png" width="220" alt="Privacidade, limite configurável de histórico e rodapé edvan.org" /><br />
      <strong>6. Privacidade e Limite Local</strong><br />
      <sub>Histórico ajustável (0 a 50 itens) e exclusão em um toque.</sub>
    </td>
  </tr>
</table>

<div align="center">

**[Baixar APK v1.3.0 Agora](https://github.com/Edvan-Pinheiro/FalaT/releases/download/v1.3.0/FalaT-v1.3.0-arm64.apk)** · **[Ver Página Completa no Site Oficial](https://edvan.org/projetos/falat/)** · **[Conferir SHA256SUMS.txt](https://github.com/Edvan-Pinheiro/FalaT/releases/download/v1.3.0/SHA256SUMS.txt)**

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

Saída verificada diretamente no artefato assinado `FalaT-v1.3.0-arm64.apk`:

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

| Verificação de Privacidade | Estado no FalaT v1.3.0 | Onde auditar |
| :--- | :--- | :--- |
| `android.permission.INTERNET` | Ausente (0 declarações) | `app/src/main/AndroidManifest.xml` |
| `BIND_ACCESSIBILITY_SERVICE` | Ausente (0 serviços) | `app/src/main/AndroidManifest.xml` |
| `android:allowBackup` | Desativado (`false`) | `app/src/main/AndroidManifest.xml` |
| `android:usesCleartextTraffic` | Desativado (`false`) | `app/src/main/AndroidManifest.xml` |
| `dependenciesInfo` no APK | Excluído (`false`) | `app/build.gradle.kts` |
| Link externo (`edvan.org`) | Delegado ao navegador via `ACTION_VIEW` | `ClipboardHelper.kt` |

---

## Arquitetura de Segurança, Privacidade e Auditoria Técnica (Garantia Real)

O **FalaT** foi construído como um aplicativo open source honesto para uso real no dia a dia: ele não coleta dados, não conversa com servidores externos e não depende da confiança cega do usuário porque **toda garantia pode ser verificada diretamente no código-fonte e no binário `.apk`**.

### 1. Isolamento de Rede em Nível de Kernel (Zero Áudio ou Texto Enviado para Fora)

- **Ausência absoluta de permissão de rede:** `app/src/main/AndroidManifest.xml` não solicita `android.permission.INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` nem `CHANGE_NETWORK_STATE`. No sistema Android, um aplicativo instalado sem `INTERNET` não recebe o GID de kernel `inet`; qualquer tentativa de abrir sockets `AF_INET` ou `AF_INET6` em Kotlin, bibliotecas de terceiros ou código C++ nativo é bloqueada pelo próprio kernel Linux.
- **Zero clientes HTTP e zero WebViews:** o código-fonte não importa nem instancia `Socket`, `ServerSocket`, `HttpURLConnection`, `URL`, `OkHttp`, `Retrofit`, `Ktor` ou `WebView`. A única URL literal existente no aplicativo (`EDVAN_WEBSITE_URL = "https://edvan.org"` em `MainActivity.kt`) é acionada exclusivamente por clique explícito do usuário nos Ajustes, delegando a abertura ao navegador padrão do aparelho via `Intent(Intent.ACTION_VIEW)` em `ClipboardHelper.kt`.
- **Modelos embutidos e verificados no build:** os arquivos neurais (`cohere-transcribe-2.0-nano-Q8_0.gguf` e `silero-vad-v6.2-F32.gguf`) são validados por SHA-256 durante a compilação (`scripts/fetch-models.sh`) e empacotados sem compressão dentro do APK. Não existe download em tempo de execução.

### 2. Ciclo de Vida Efêmero do Áudio e Processamento 100% Local

- **Captura e descarte imediato:** em `AudioCaptureController.kt`, o microfone grava PCM16 16 kHz mono (`AudioSource.VOICE_RECOGNITION`) em um arquivo temporário estritamente privado dentro de `context.cacheDir` (`falat_cap_*.pcm`), permitindo ditado contínuo sem estourar a RAM. O `AudioChunker.kt` lê janelas de até 30 segundos no ponto de menor energia RMS e o bloco `finally` de `DictationCoordinator.kt` apaga o arquivo temporário imediatamente após concluir ou cancelar a transcrição.
- **Importação de áudio sem nuvem:** áudios enviados de outros apps via `Intent.ACTION_SEND` (`audio/*`) ou seletor local são decodificados inteiramente no aparelho em `OfflineAudioDecoder.kt` usando `MediaExtractor` + `MediaCodec` (e leitor RIFF/WAV PCM16 próprio), sem upload de arquivos.
- **Inferência local com limpeza explícita de memória:** `falat_jni.cpp` executa `transcribe.cpp` (commit fixado `fcdf11c`) + `ggml` com `TRANSCRIBE_BACKEND_CPU`, lendo os pesos via `pread` e `mmap` direto do APK (`transcribe_model_load_fd`). Após `transcribe_run`, o vetor intermediário `pcm` em C++ é zerado e liberado (`std::vector<float>().swap(pcm)`), e ao descarregar o modelo (`nativeUnloadAsr`) o aplicativo libera sessões, desfaz o `mmap` e força devolução de páginas livres ao sistema (`mallopt(M_PURGE)` / `M_PURGE_ALL` e `malloc_trim(0)`).

### 3. Zero Captura de Tela, Zero Prints para Terceiros e Zero `AccessibilityService`

- **Nenhuma API de captura ou leitura de tela:** o FalaT não solicita nem utiliza `MediaProjection`, `VirtualDisplay`, `PixelCopy`, gravação de tela ou captura de janelas de outros aplicativos.
- **Sem Serviço de Acessibilidade (`BIND_ACCESSIBILITY_SERVICE`):** o projeto não declara serviços de acessibilidade no manifesto e não lê a hierarquia de interface de terceiros. A digitação em outros aplicativos ocorre unicamente pelo canal padrão de teclado do Android (`FalaTImeService` via `InputMethodService` e `currentInputConnection?.commitText(...)`) ou por cópia iniciada na ação do usuário via `ClipboardManager`.
- **Escopo estrito da Bolha Flutuante (opcional):** quando ativada voluntariamente, `OverlayDictationService.kt` utiliza `SYSTEM_ALERT_WINDOW` (`TYPE_APPLICATION_OVERLAY` com `FLAG_NOT_FOCUSABLE`) apenas para desenhar o botão circular flutuante na tela. Essa permissão no Android permite exibir a própria sobreposição visual, sem conceder acesso de leitura aos pixels ou ao conteúdo de outros aplicativos.

### 4. Zero Telemetria, Zero Rastreadores e Código 100% Auditável

- **Grafo de dependências limpo (`gradle/libs.versions.toml`):** apenas componentes oficiais AndroidX Core, Activity Compose, Lifecycle, DataStore Preferences, Jetpack Compose Material 3 e Kotlin Coroutines. Zero Google Play Services, zero Firebase, zero Crashlytics, zero SDKs de anúncios ou analytics.
- **Zero carregamento dinâmico ou ofuscação maliciosa:** zero uso de `DexClassLoader`, código binário baixado remotamente ou coleta de identificadores de dispositivo (IMEI, Android ID, MAC ou localização). O código nativo C++ é compilado a partir do código aberto em `app/src/main/cpp/` e do commit público fixado `fcdf11c` de `transcribe.cpp`.
- **Armazenamento privado sob controle do usuário:** preferências locais ficam em `DataStore` (`falat_prefs` em `SpeechPreferences.kt`); o histórico local (`filesDir/transcript_history.json` em `TranscriptHistoryRepo.kt`) é gravado de forma atômica, limitado por padrão a 5 itens e configurável até `0` (desativado com exclusão imediata); logs de diagnóstico técnico (`noBackupFilesDir/crash_log.txt` em `CrashLogger.kt`) têm teto de 64 KB, botão de limpeza e nunca saem do aparelho.
- **Proteção contra extração e interceptação:** `android:allowBackup="false"`, `android:usesCleartextTraffic="false"` e `dependenciesInfo { includeInApk = false; includeInBundle = false }`.

### 5. Checklist de Auditoria Independente no APK Publicado

Qualquer auditor ou usuário pode baixar o APK oficial de Release e confirmar estas garantias antes de instalar:

| Superfície Auditada | Garantia Técnica | Como Conferir no APK (`FalaT-v1.3.0-arm64.apk`) |
| :--- | :--- | :--- |
| Permissões de rede | Zero `INTERNET` e zero `ACCESS_NETWORK_STATE` | `aapt2 dump permissions FalaT-v1.3.0-arm64.apk` |
| Manifesto e serviços | Zero `BIND_ACCESSIBILITY_SERVICE`, `allowBackup="false"` | `aapt2 dump xmltree --file AndroidManifest.xml FalaT-v1.3.0-arm64.apk` |
| Captura de tela / tracking | Zero `MediaProjection`, Firebase, GMS ou Ads | Inspecionar classes DEX ou `app/build.gradle.kts` e `gradle/libs.versions.toml` |
| Alinhamento e assinatura | Páginas 16 KB (`mod 16384 = 0`) + esquema v2/v3 | `zipalign -c -P 16 4 FalaT-v1.3.0-arm64.apk` e `apksigner verify --verbose --print-certs` |
| Integridade do arquivo | Hash SHA-256 exato contra lista assinada | `sha256sum -c SHA256SUMS.txt` |

> **Compromisso contínuo (v1.3.0 e futuras versões):** a personalização de cores (**Accent Color**) introduzida na v1.3.0 usa apenas persistência local em `DataStore` e declarações estáticas de `activity-alias`, preservando integralmente a arquitetura sem `INTERNET`, sem `AccessibilityService` e sem telemetria.

---

## Principais Recursos

- **Personalização Completa de Cor (`Accent Color` na v1.3.0)**: barra horizontal no topo dos Ajustes com 6 presets oficiais (`Rosa Oficial FalaT #FF2E88`, `Azul Suave #2F8EFF`, `Verde Suave #34C77B`, `Laranja Suave #F59342`, `Lavanda Suave #8E7CFF` e `Cinza Neutro #9CA3AF`) além de seletor modal **HSV** completo. A cor escolhida atualiza instantaneamente todas as telas Compose, o Teclado de Voz, a Bolha Flutuante, a notificação fixa, o logotipo vetorial em 2 camadas (preservando o `T` + megafone brancos e tingindo apenas as duas ondas sonoras) com cálculo automático de contraste WCAG e troca segura do ícone no launcher via `activity-alias`.
- **Teclado de Voz (IME) com altura travada de 282dp**: integra ícone de configurações, chip de idioma com seletor rolável inline (sem abandonar o app em uso), botão de troca de teclado apenas com ícone vetorial (`ic_keyboard.xml`), onda sonora orgânica a 60 FPS na cor de destaque ativa, botão principal com trava anti-duplo-clique durante transcrição, espaço traduzido por idioma e botões vetoriais de Backspace (com repetição acelerada ao segurar) e Enter.
- **Selo Minimalista de RAM em Tempo Real no Teclado**: posicionado no canto superior direito do cartão central com reserva simétrica de margens para zero colisão com mensagens de status. Atualiza em `Dispatchers.IO` a cada `650 ms` somente enquanto o teclado está visível (`onStartInputView` a `onFinishInputView`), reutilizando drawables sem causar relayout na animação 60 FPS.
- **Bolha Flutuante Magnética (Opcional)**: botão discreto sobre outros apps, anel pulsante na cor ativa durante escuta, encaixe magnético nas bordas laterais, gesto para fechar no `X` inferior e cópia automática para a área de transferência.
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

### Medição Real Observada no Android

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

# 3. Rodar todos os 93 testes unitarios/Robolectric (SDKs 26 a 35) e o Android Lint
./gradlew testDebugUnitTest lintDebug --no-daemon

# 4. Compilar o APK Release arm64-v8a sem bloqueio de pagina
./gradlew assembleRelease -PtargetAbis=arm64-v8a --no-daemon

# 5. Alinhar bibliotecas ELF e modelos GGUF em fronteiras exatas de 16 KB (mod 16384 = 0)
python3 scripts/align_apk_assets.py \
  app/build/outputs/apk/release/app-release-unsigned.apk \
  dist/FalaT-v1.3.0-arm64-aligned.apk

# 6. Verificar alinhamento de 16 KB e assinar com apksigner (esquemas v2/v3 sem v1 para preservar offsets)
zipalign -c -P 16 4 dist/FalaT-v1.3.0-arm64-aligned.apk
apksigner sign \
  --ks "$FALAT_KEYSTORE" \
  --v1-signing-enabled false \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out dist/FalaT-v1.3.0-arm64.apk \
  dist/FalaT-v1.3.0-arm64-aligned.apk
```

---

## Verificação de Integridade e Assinatura (v1.3.0)

### Artefato Final de Release

| Item | Valor Oficial |
| :--- | :--- |
| Arquivo | `FalaT-v1.3.0-arm64.apk` |
| Versão / `versionCode` | `1.3.0` / `8` |
| Pacote Android | `com.edvan.falat` |
| Arquitetura | `arm64-v8a` (mínimo Android 8.0 Oreo, API 26) |
| Tamanho exato | `535.092.767` bytes |
| **SHA-256 do APK** | `a1aa18de6b7c426b86cc1e4ee00f80eca0cdc91c6f75f86523520f6c0911fc32` |
| Assinatura APK | Scheme v2 e v3 (`v1=false`) |
| Certificado (`DN`) | `CN=FalaT, OU=Android, O=Edvan Pinheiro, L=Sao Paulo, ST=SP, C=BR` |
| **SHA-256 do Certificado** | `916d474878c1ccdd670d789129caa8b44b6dc164dd454b56a7730a95acadbd10` |

Para validar localmente antes de instalar:

```bash
sha256sum -c SHA256SUMS.txt
apksigner verify --verbose --print-certs FalaT-v1.3.0-arm64.apk
zipalign -c -P 16 4 FalaT-v1.3.0-arm64.apk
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

Copyright (c) 2026 **Edvan Pinheiro** ([edvan.org/projetos/falat](https://edvan.org/projetos/falat/) · [edvan.org](https://edvan.org)).
Código-fonte do FalaT licenciado sob **MIT License**. Consulte [LICENSE](LICENSE) e [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) para os termos completos do modelo **Cohere Transcribe 2.0 Nano** (Apache License 2.0), **Silero VAD v6.2** (MIT License), **transcribe.cpp** (MIT License) e **ggml** (MIT License).
