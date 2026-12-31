# Avisos de Licenças de Terceiros e Modelos Offline

O código-fonte do **FalaT** é distribuído sob a [MIT License](LICENSE). Este repositório também integra e utiliza componentes abertos compatíveis listados abaixo para execução 100% local no dispositivo:

## 1. Modelo ASR: Cohere Transcribe 2.0 Nano (Q8_0 GGUF)
- Arquivo: `cohere-transcribe-2.0-nano-Q8_0.gguf` (`527.797.280` bytes)
- Licença: **Apache License 2.0**
- Origem: CohereLabs / conversão GGUF `handy-computer/models`
- SHA-256: `2afb16bce03e75f2c25aefc3dbc0eaba8734a98a6ddb3bba50147d6b6fcbcd89`

## 2. Detector de Fala: Silero VAD v6.2 (F32 GGUF)
- Arquivo: `silero-vad-v6.2-F32.gguf` (`1.241.056` bytes)
- Licença: **MIT License**
- Origem: `snakers4/silero-vad` / conversão GGUF `handy-computer/models`
- SHA-256: `0d871a800c420fdd5d1b17a3aea4296d1c39608f0ff4a9295eb76457eb1c88e6`

## 3. Motor Nativo C++17: transcribe.cpp
- Commit fixado: `fcdf11c`
- Licença: **MIT License**
- Origem: `handy-computer/transcribe.cpp`
- Modificações locais auditáveis: `scripts/patches/0001-android-fd-mmap.patch` adicionando carregamento zero-copy POSIX direto por descritor de arquivo (`transcribe_model_load_fd`) para leitura mapeada a partir do APK alinhado em 16 KB.

## 4. Biblioteca Tensorial: ggml
- Licença: **MIT License**
- Origem: `ggml-org/ggml` (integrada via submódulo de `transcribe.cpp` em `native-deps/transcribe.cpp/ggml` durante o build local).

## 5. Bibliotecas Android e Kotlin
- Jetpack Compose, Material 3, AndroidX Core, Lifecycle, DataStore Preferences e Robolectric (para testes unitários locais): **Apache License 2.0**.
