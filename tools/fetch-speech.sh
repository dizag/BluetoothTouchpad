#!/usr/bin/env bash
# Puts the two things the app needs for speech and git does not keep: the sherpa-onnx library
# and the files of the two models: one for Bulgarian, one shared by English and French.
# Usage: tools/fetch-speech.sh <Bulgarian model folder> <shared model folder>
set -euo pipefail

AAR=sherpa-onnx-static-link-onnxruntime-2.0.4.aar
URL=https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.4/$AAR
SHA256=0a8a733aeec4da28f0a22375606ee1c7d8b9c7125babd707a9a0d4e3a3975087
BULGARIAN=(
    encoder.int8.onnx:60f331e122d6ed3b5845e151a608eee8e94bf12f0bd86130007b4a482221b7cc
    decoder.int8.onnx:6b5af659e54db0b1b42d046c8255ad9e7c0e13dc7a9eccd4a38e9eb9a4f69a85
    joiner.int8.onnx:a9c0f45365455b236e67cf29e5a53231c035700a22551212f930f1ff2ea0c8ab
    tokens.txt:863ff314c172148a74301a4579eda890e1c957ae797ffffafd295473d9f0f3f5
)
SHARED=(
    encoder.int8.onnx:96239f9b95c3aa7cd142b33bb3accaaef9c47299354aa33911192ce0ec05ef6d
    decoder.int8.onnx:035a047b0cbb3419ac3baa02ec9c15dee0fbc1954395c3f3d15602d8ee24d177
    joiner.int8.onnx:769f5e03d0e76bf4c3a9caf2e31e4d815bd476ede8ffc73e07d145998c2004ac
    tokens.txt:29effa220ddd8fcae96d2d6c78c2e24de4cd9dfaa4ceb86d54dc3d22259c1f93
)

fail() {
    echo "fetch-speech: $*" >&2
    exit 1
}

# matches_checksum <file> <SHA-256>
matches_checksum() {
    [[ "$(shasum -a 256 "$1" | cut -d ' ' -f 1)" == "$2" ]]
}

# check_model <folder> <name:SHA-256>...
check_model() {
    local folder=$1 entry file
    shift
    for entry in "$@"; do
        file=$folder/${entry%:*}
        [[ -f $file ]] || fail "missing model file: $file"
        matches_checksum "$file" "${entry#*:}" || fail "wrong SHA-256 of $file"
    done
}

# copy_model <folder> <target> <name:SHA-256>...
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
    if [[ -f $target ]] && matches_checksum "$target" "$SHA256"; then
        echo "$AAR is already there."
        return
    fi
    mkdir -p "$1"
    part=$(mktemp "$target.XXXXXX")
    trap 'rm -f "$part"' EXIT
    curl --fail --location --output "$part" "$URL"
    matches_checksum "$part" "$SHA256" || fail "wrong SHA-256 of the downloaded $AAR; nothing was installed"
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
