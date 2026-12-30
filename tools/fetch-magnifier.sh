#!/usr/bin/env bash
# Puts in place the models of the magnifier, which git does not keep. Those that read print are downloaded: one network
# that finds the lines, and for the Cyrillic and for the Latin letters a network and its characters. The Bulgarian voice
# is copied from the browser extension that has it: three networks and their dictionaries.
# Usage: tools/fetch-magnifier.sh <folder "extension" of a clone of https://github.com/dizag/ChromeAddonTalkBG>
# The clone needs Git LFS, or its scripts/prepare-assets.sh, which downloads the same files.
set -euo pipefail
source "$(dirname "$0")/model-files.sh"

SOURCE=https://huggingface.co/PaddlePaddle
# <repository>/resolve/<commit>: what is published there later is another file.
DETECTION=PP-OCRv5_mobile_det_onnx/resolve/e6f4fa85f00e168c862bc462aebca69eef9b3d3d
ESLAV=eslav_PP-OCRv5_mobile_rec_onnx/resolve/9a32171fc5718746875e1a261818884517975013
LATIN=latin_PP-OCRv5_mobile_rec_onnx/resolve/89d3a50e2c27e2e7cceeab0e944c25c807d5db4f
EXTENSION=https://github.com/dizag/ChromeAddonTalkBG

# fetch_network <name> <repository at a commit> <SHA-256>
fetch_network() {
    fetch_file "$models/$1.onnx" "$SOURCE/$2/inference.onnx" "$3"
}

# fetch_characters <name> <repository at a commit> <SHA-256 of inference.yml> <SHA-256 of the characters>
# The list is the last thing in inference.yml. A sign that means something in YAML is in quotes there.
fetch_characters() {
    local target=$models/$1.txt settings=$work/$1.yml list=$work/$1.txt
    if is_in_place "$target" "$4"; then return; fi
    fetch_file "$settings" "$SOURCE/$2/inference.yml" "$3"
    sed -n '/^  character_dict:$/,$ s/^  - //p' "$settings" | sed "s/^'\(.*\)'\$/\1/; s/^''\$/'/" > "$list"
    matches_checksum "$list" "$4" || fail "wrong SHA-256 of the characters in $settings"
    mv "$list" "$target"
}

# copy_voice <name> <SHA-256> <source> <SHA-256 of the source> [<command that turns the source into the file>]
copy_voice() {
    local target=$voice/$1 source=$extension/$3 new=$work/$1
    if is_in_place "$target" "$2"; then return; fi
    [[ -f $source ]] || fail "there is no $3 in $extension"
    matches_checksum "$source" "$4" || fail "wrong SHA-256 of $source; is it only a pointer of Git LFS?"
    "${5:-cat}" < "$source" > "$new"
    matches_checksum "$new" "$2" || fail "wrong SHA-256 of $1 made from $source"
    mv "$new" "$target"
}

# {"word":"value","word":"value"}, also in named groups, becomes lines with a tab between the word and the value.
table_of_json() {
    LC_ALL=C sed 's/"[a-z]*":{//g; s/[{}]//g' |
        LC_ALL=C awk '{ gsub(/,"/, "\n"); gsub(/":/, "\t"); gsub(/"/, ""); print }'
}

# ["entry", "entry"] becomes lines.
list_of_json() {
    LC_ALL=C awk '{ gsub(/^\["|"\]$/, ""); gsub(/", "/, "\n"); print }' | LC_ALL=C sed 's/^\\"$/"/'
}

[[ $# == 1 && -d $1 ]] || fail "usage: tools/fetch-magnifier.sh <folder \"extension\" of a clone of $EXTENSION>"
extension=$(cd "$1" && pwd)
magnifier=$(cd "$(dirname "$0")/../magnifier" && pwd)
models=$magnifier/src/main/assets/ocr
voice=$magnifier/src/main/assets/voice
work=$magnifier/build/models
mkdir -p "$voice" "$work"

fetch_network detection "$DETECTION" \
    a431985659dc921974177a95adcfbb90fd9e51989a5e04d70d0b75f597b6e61d
fetch_network eslav "$ESLAV" \
    b3018ef2b09a0250b6e0c8e871c927098363e5fd4df890cc68e8358eb0aaf1bd
fetch_characters eslav "$ESLAV" \
    025039bac23eb4a308efcefa4d58eab3af440767815c6ba6938468bf6353ee5a \
    3e95f1581557162870cacdba5af91a4c6be2890710d395b0c3c7578e7ee5e6eb
fetch_network latin "$LATIN" \
    7888113072263cb471b93f66dd5e2ad70548dc526fa1ace760d0d973dd121498
fetch_characters latin "$LATIN" \
    0bbe984570f597af3638e50bdf2e8276f3ab26a61966096538b3b0d1849f5c84 \
    ccbcc45730b3fbbd9050c5bc74db6a99067141ef1035e3d14889a84a6b9b1aff

# The stress model is in parts of which there is one, so there is nothing to join.
copy_voice stress.onnx 608529df8a9050bb18e2c2ba586b0d5bc7aa095ad91cf0c470b20d3cfef6f5c8 \
    stress/small.onnx.part00 608529df8a9050bb18e2c2ba586b0d5bc7aa095ad91cf0c470b20d3cfef6f5c8
copy_voice text.onnx c15474d6576b480438502b0225dc94c20536b4df3e77ed5470d349c1c3e0a598 \
    models/bgmtts2q/text.fp16.onnx c15474d6576b480438502b0225dc94c20536b4df3e77ed5470d349c1c3e0a598
copy_voice decoder.onnx 777e6d3c82a9ccfa9f9ef2d9766d85d3bdd7330955447fd3835c8576b8465103 \
    models/bgmtts2q/decoder.mix.onnx 777e6d3c82a9ccfa9f9ef2d9766d85d3bdd7330955447fd3835c8576b8465103
copy_voice stress-pieces.txt 3e96eb31eae896b2ec2fd982c6626e6d2259f5ccdca6a259b1df7cb9ec0eb868 \
    stress/vocab.txt 3e96eb31eae896b2ec2fd982c6626e6d2259f5ccdca6a259b1df7cb9ec0eb868
copy_voice symbols.txt 1db1980c44eef46402399098716390055b904bd5191cea4df58f229a1f1b8a7f \
    models/symbols.json fd0ab54492ee36ef7e373169f79d50676537799a95996c4ac4036ff325d31b7f list_of_json
copy_voice acronyms.tsv 6d699da7bf18afc5e3e53104149c4af3cadbf7a77ac35874b23e56e8180070a4 \
    g2p/acronyms.json 394baf234d5aa4e5e3ab195aaeaf88d5f2f252614f88c2f09b016d0dede6ec4e table_of_json
copy_voice number-stress.tsv 592ddd326674855b71aae4ec4dfa861192463dc1fe7696ee54cb7f9a2baecda9 \
    g2p/num_stress.json 514f0f64d4e225a34cf73c71a0cd120376eefa26213c11fba3e35ef31aad74b9 table_of_json
copy_voice latin-words.tsv ef4bf840ae8d50f6e2fcb2998f23a605242e26f7e97a085d0a65073af5b4c3ce \
    g2p/en_bg.tsv.gz d0a50f4d8d9214c3c62bcbad65f702cef0d6226727bea370d0e76f9e15646335 gunzip
echo "The models of the magnifier are in place."
