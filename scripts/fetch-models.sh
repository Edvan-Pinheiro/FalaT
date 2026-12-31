#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
TARGET_DIR="$REPO_ROOT/app/src/main/assets/models"
LOCAL_CACHE="$(cd "$REPO_ROOT/.." && pwd)/models_cache"

mkdir -p "$TARGET_DIR"

COHERE_NAME="cohere-transcribe-2.0-nano-Q8_0.gguf"
COHERE_URL="https://huggingface.co/handy-computer/models/resolve/main/cohere-transcribe-2.0-nano-Q8_0.gguf"
COHERE_SHA256="2afb16bce03e75f2c25aefc3dbc0eaba8734a98a6ddb3bba50147d6b6fcbcd89"

VAD_NAME="silero-vad-v6.2-F32.gguf"
VAD_URL="https://huggingface.co/handy-computer/models/resolve/main/silero-vad-v6.2-F32.gguf"
VAD_SHA256="0d871a800c420fdd5d1b17a3aea4296d1c39608f0ff4a9295eb76457eb1c88e6"

ensure_model() {
    local name="$1"
    local url="$2"
    local expected_sha="$3"
    local dst="$TARGET_DIR/$name"
    local cached="$LOCAL_CACHE/$name"

    if [[ -f "$dst" ]]; then
        local got
        got="$(sha256sum "$dst" | awk '{print $1}')"
        if [[ "$got" == "$expected_sha" ]]; then
            echo "OK (cached target): $name"
            return 0
        fi
        rm -f "$dst"
    fi

    if [[ -f "$cached" ]]; then
        local got
        got="$(sha256sum "$cached" | awk '{print $1}')"
        if [[ "$got" == "$expected_sha" ]]; then
            cp -f "$cached" "$dst"
            echo "OK (copied from cache): $name"
            return 0
        fi
    fi

    echo "Downloading $name..."
    curl -L --fail --retry 3 -o "$dst.part" "$url"
    local got
    got="$(sha256sum "$dst.part" | awk '{print $1}')"
    if [[ "$got" != "$expected_sha" ]]; then
        echo "ERROR: SHA-256 mismatch for $name (got $got, expected $expected_sha)" >&2
        rm -f "$dst.part"
        exit 1
    fi
    mv -f "$dst.part" "$dst"
    echo "OK (downloaded): $name"
}

ensure_model "$COHERE_NAME" "$COHERE_URL" "$COHERE_SHA256"
ensure_model "$VAD_NAME" "$VAD_URL" "$VAD_SHA256"
