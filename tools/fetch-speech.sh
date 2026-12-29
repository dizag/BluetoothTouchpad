#!/usr/bin/env bash
# Puts the two things the app needs for speech and git does not keep: the sherpa-onnx library
# and the model files.
# Usage: tools/fetch-speech.sh <folder with the model files>
set -euo pipefail

AAR=sherpa-onnx-static-link-onnxruntime-2.0.4.aar
URL=https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.4/$AAR
SHA256=0a8a733aeec4da28f0a22375606ee1c7d8b9c7125babd707a9a0d4e3a3975087
MODEL=(encoder.int8.onnx:72828389 decoder.int8.onnx:540689 joiner.int8.onnx:259417 tokens.txt:7119)

fail() {
    echo "fetch-speech: $*" >&2
    exit 1
}

matches_checksum() {
    [[ "$(shasum -a 256 "$1" | cut -d ' ' -f 1)" == "$SHA256" ]]
}

check_model() {
    local folder=$1 entry file size actual
    for entry in "${MODEL[@]}"; do
        file=$folder/${entry%:*}
        size=${entry#*:}
        [[ -f $file ]] || fail "missing model file: $file"
        actual=$(wc -c < "$file" | tr -d ' ')
        [[ $actual == "$size" ]] || fail "wrong size of $file: $actual bytes, expected $size"
    done
}

copy_model() {
    local folder=$1 target=$2 entry
    mkdir -p "$target"
    for entry in "${MODEL[@]}"; do
        cp "$folder/${entry%:*}" "$target/"
    done
}

fetch_library() {
    local target=$1/$AAR
    if [[ -f $target ]] && matches_checksum "$target"; then
        echo "$AAR is already there."
        return
    fi
    mkdir -p "$1"
    part=$(mktemp "$target.XXXXXX")
    trap 'rm -f "$part"' EXIT
    curl --fail --location --output "$part" "$URL"
    matches_checksum "$part" || fail "wrong SHA-256 of the downloaded $AAR; nothing was installed"
    mv "$part" "$target"
}

[[ $# == 1 ]] || fail "usage: tools/fetch-speech.sh <folder with the model files>"
source_folder=$(cd "$1" 2>/dev/null && pwd) || fail "no such folder: $1"
app=$(cd "$(dirname "$0")/../app" && pwd)

check_model "$source_folder"
fetch_library "$app/libs"
copy_model "$source_folder" "$app/src/main/assets/speech"
echo "Speech files are in place."
