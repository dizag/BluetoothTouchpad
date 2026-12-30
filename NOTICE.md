# NOTICE: third parties

## The trackpad

The Android app contains the following third-party components. None of them is in git: `tools/fetch-speech.sh` puts them in place before the build.

| Component | Author | Licence | Source |
|---|---|---|---|
| Recognition model bulgarian-asr-zipformer (`encoder.int8.onnx`, `decoder.int8.onnx`, `joiner.int8.onnx`, `tokens.txt`), version 8d2f8f4f | preslaff | Apache-2.0 | https://huggingface.co/preslaff/bulgarian-asr-zipformer |
| Model for English and French `sherpa-onnx-nemo-fast-conformer-transducer-en-de-es-fr-14288-int8` (the same four file names) | NVIDIA (NeMo), converted by k2-fsa | NVIDIA NGC Terms of Use; **not a free licence** | https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models |
| sherpa-onnx 2.0.4 (Android library) | k2-fsa / Xiaomi Corporation | Apache-2.0 | https://github.com/k2-fsa/sherpa-onnx |
| ONNX Runtime (embedded in the sherpa-onnx library) | Microsoft | MIT | https://github.com/microsoft/onnxruntime |

The Bulgarian model is taken from the copy in `glas-bg`, where its files are renamed compared with the original. They have not been changed here.

The model for English and French belongs to NVIDIA and [NVIDIA's terms](https://developer.nvidia.com/legal/terms) apply to it, not a free licence. If a rights holder objects, write in Issues and the model will be removed.

## The magnifier

The magnifier is an app of its own and contains other third-party components. The models are not in git: `tools/fetch-magnifier.sh` puts them in place before the build. Gradle downloads the library.

| Component | Author | Licence | Source |
|---|---|---|---|
| PP-OCRv5_mobile_det (`detection.onnx`), finds the lines of print | PaddlePaddle (PaddleOCR) | Apache-2.0 | https://huggingface.co/PaddlePaddle/PP-OCRv5_mobile_det_onnx |
| eslav_PP-OCRv5_mobile_rec (`eslav.onnx`, `eslav.txt`), reads Cyrillic letters | PaddlePaddle (PaddleOCR) | Apache-2.0 | https://huggingface.co/PaddlePaddle/eslav_PP-OCRv5_mobile_rec_onnx |
| latin_PP-OCRv5_mobile_rec (`latin.onnx`, `latin.txt`), reads Latin letters | PaddlePaddle (PaddleOCR) | Apache-2.0 | https://huggingface.co/PaddlePaddle/latin_PP-OCRv5_mobile_rec_onnx |
| ONNX Runtime 1.28.0 (Android library) | Microsoft | MIT | https://github.com/microsoft/onnxruntime |
| bgmtts2, the Bulgarian voice: the networks (`stress.onnx`, `text.onnx`, `decoder.onnx`) and dictionaries (`stress-pieces.txt`, `symbols.txt`, `acronyms.tsv`, `number-stress.tsv`, `latin-words.tsv`); the rules and tables that turn a text into sounds and finish the wave (rewritten in Kotlin in `core/voice`); the test data in `jvmTest/resources/voice` | © 2026 Mony Dochev | MIT | https://huggingface.co/monydochev/bgmtts2, through https://github.com/dizag/ChromeAddonTalkBG |

The networks are renamed and not changed. `eslav.txt` and `latin.txt` are the lists of characters taken from the `inference.yml` beside each network. `symbols.txt` and the `.tsv` files have the content of the dictionaries of bgmtts2 in another format.

## Not verified

For the trackpad, the information about authors and licences comes from the `NOTICE.md` of `glas-bg`, which describes the browser version of sherpa-onnx. Still to be verified:

- the version of ONNX Runtime in the Android library;
- the other libraries embedded in sherpa-onnx, and their licences;
- that the full licence texts and copyright notices are shipped with the app;
- the Kotlin libraries and the libraries of `:core`, which also go into the APK.

For the magnifier, still to be verified:

- the licence of the three models, which is written here as that of PaddleOCR;
- the word lists of bgmtts2, which go into the APK and of which the test data has a few entries: part of them comes from statistics of HPLT 3.0, whose terms apply too;
- the other libraries embedded in ONNX Runtime, and their licences;
- that the full licence texts and copyright notices are shipped with the app.
