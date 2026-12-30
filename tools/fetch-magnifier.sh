#!/usr/bin/env bash
# Puts the models with which the magnifier finds and reads print, which git does not keep: one network
# that finds the lines, and for the Cyrillic and for the Latin letters a network and its characters.
# Usage: tools/fetch-magnifier.sh
set -euo pipefail
source "$(dirname "$0")/model-files.sh"

SOURCE=https://huggingface.co/PaddlePaddle

# fetch_network <name> <repository> <SHA-256>
fetch_network() {
    fetch_file "$models/$1.onnx" "$SOURCE/$2/resolve/main/inference.onnx" "$3"
}

# fetch_characters <name> <repository> <SHA-256 of inference.yml> <SHA-256 of the characters>
# The list is the last thing in inference.yml. A sign that means something in YAML is in quotes there.
fetch_characters() {
    local target=$models/$1.txt settings=$work/$1.yml list=$work/$1.txt
    if [[ -f $target ]] && matches_checksum "$target" "$4"; then
        echo "$1.txt is already there."
        return
    fi
    fetch_file "$settings" "$SOURCE/$2/resolve/main/inference.yml" "$3"
    sed -n '/^  character_dict:$/,$ s/^  - //p' "$settings" | sed "s/^'\(.*\)'\$/\1/; s/^''\$/'/" > "$list"
    matches_checksum "$list" "$4" || fail "wrong SHA-256 of the characters in $settings"
    mv "$list" "$target"
}

[[ $# == 0 ]] || fail "usage: tools/fetch-magnifier.sh"
magnifier=$(cd "$(dirname "$0")/../magnifier" && pwd)
models=$magnifier/src/main/assets/ocr
work=$magnifier/build/ocr

fetch_network detection PP-OCRv5_mobile_det_onnx \
    a431985659dc921974177a95adcfbb90fd9e51989a5e04d70d0b75f597b6e61d
fetch_network eslav eslav_PP-OCRv5_mobile_rec_onnx \
    b3018ef2b09a0250b6e0c8e871c927098363e5fd4df890cc68e8358eb0aaf1bd
fetch_characters eslav eslav_PP-OCRv5_mobile_rec_onnx \
    025039bac23eb4a308efcefa4d58eab3af440767815c6ba6938468bf6353ee5a \
    3e95f1581557162870cacdba5af91a4c6be2890710d395b0c3c7578e7ee5e6eb
fetch_network latin latin_PP-OCRv5_mobile_rec_onnx \
    7888113072263cb471b93f66dd5e2ad70548dc526fa1ace760d0d973dd121498
fetch_characters latin latin_PP-OCRv5_mobile_rec_onnx \
    0bbe984570f597af3638e50bdf2e8276f3ab26a61966096538b3b0d1849f5c84 \
    ccbcc45730b3fbbd9050c5bc74db6a99067141ef1035e3d14889a84a6b9b1aff
echo "The models of the magnifier are in place."
