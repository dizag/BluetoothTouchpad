#!/usr/bin/env bash
# Puts the two things the app needs for speech and git does not keep: the sherpa-onnx library
# and the files of the two models: one for Bulgarian, one shared by English and French.
# Usage: tools/fetch-speech.sh <Bulgarian model folder> <shared model folder>
set -euo pipefail

AAR=sherpa-onnx-static-link-onnxruntime-2.0.4.aar
URL=https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.4/$AAR
SHA256=0a8a733aeec4da28f0a22375606ee1c7d8b9c7125babd707a9a0d4e3a3975087
BULGARIAN=(encoder.int8.onnx:72828389 decoder.int8.onnx:540689 joiner.int8.onnx:259417 tokens.txt:7119)
SHARED=(encoder.int8.onnx:131113682 decoder.int8.onnx:4938904 joiner.int8.onnx:2397367 tokens.txt:24057)

fail() {
    echo "fetch-speech: $*" >&2
    exit 1
}

matches_checksum() {
    [[ "$(shasum -a 256 "$1" | cut -d ' ' -f 1)" == "$SHA256" ]]
}

# check_model <folder> <name:size>...
check_model() {
    local folder=$1 entry file size actual
    shift
    for entry in "$@"; do
        file=$folder/${entry%:*}
        size=${entry#*:}
        [[ -f $file ]] || fail "missing model file: $file"
        actual=$(wc -c < "$file" | tr -d ' ')
        [[ $actual == "$size" ]] || fail "wrong size of $file: $actual bytes, expected $size"
    done
}

# copy_model <folder> <target> <name:size>...
copy_model() {
    local folder=$1 target=$2 entry
    shift 2
    mkdir -p "$target"
    for entry in "$@"; do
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

[[ $# == 2 ]] || fail "usage: tools/fetch-speech.sh <Bulgarian model folder> <shared model folder>"
bulgarian=$(cd "$1" 2>/dev/null && pwd) || fail "no such folder: $1"
shared=$(cd "$2" 2>/dev/null && pwd) || fail "no such folder: $2"
app=$(cd "$(dirname "$0")/../app" && pwd)

check_model "$bulgarian" "${BULGARIAN[@]}"
check_model "$shared" "${SHARED[@]}"
fetch_library "$app/libs"
copy_model "$bulgarian" "$app/src/main/assets/speech" "${BULGARIAN[@]}"
copy_model "$shared" "$app/src/main/assets/speech-latin" "${SHARED[@]}"
echo "Speech files are in place."
