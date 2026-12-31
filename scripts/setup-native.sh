#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
DEP_DIR="$REPO_ROOT/native-deps/transcribe.cpp"
PATCH_FILE="$SCRIPT_DIR/patches/0001-android-fd-mmap.patch"
PINNED_SHA="fcdf11c"

mkdir -p "$REPO_ROOT/native-deps"

if [[ ! -d "$DEP_DIR/.git" ]]; then
    git clone --recursive https://github.com/handy-computer/transcribe.cpp.git "$DEP_DIR"
fi

git -C "$DEP_DIR" checkout --force "$PINNED_SHA"
git -C "$DEP_DIR" submodule update --init --recursive

if [[ -f "$PATCH_FILE" ]]; then
    git -C "$DEP_DIR" apply "$PATCH_FILE"
fi

echo "native-deps/transcribe.cpp ready at $PINNED_SHA with Android FD mmap patch."
