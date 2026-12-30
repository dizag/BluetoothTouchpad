# NOTICE: third parties

The trackpad and LoudLens, the magnifier, are one Android app, and its APK carries what both parts below list.

## The trackpad

For the trackpad and the dictation, the Android app contains the following third-party components. None of them is in git: `tools/fetch-speech.sh` puts them in place before the build.

| Component | Author | Licence | Source |
|---|---|---|---|
| Recognition model bulgarian-asr-zipformer (`encoder.int8.onnx`, `decoder.int8.onnx`, `joiner.int8.onnx`, `tokens.txt`), version 8d2f8f4f | preslaff | Apache-2.0 | https://huggingface.co/preslaff/bulgarian-asr-zipformer |
| Model for English and French `sherpa-onnx-nemo-fast-conformer-transducer-en-de-es-fr-14288-int8` (the same four file names) | NVIDIA (NeMo), converted by k2-fsa | NVIDIA NGC Terms of Use; **not a free licence** | https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models |
| sherpa-onnx 2.0.4 (Android library) | k2-fsa / Xiaomi Corporation | Apache-2.0 | https://github.com/k2-fsa/sherpa-onnx |
| ONNX Runtime 1.28.2 (embedded in the sherpa-onnx library) | Microsoft | MIT | https://github.com/microsoft/onnxruntime |
| kaldi-native-fbank 1.23.3, kaldi-decoder 0.6.5, kaldifst 1.9.2 (embedded in the sherpa-onnx library) | k2-fsa and Xiaomi Corporation | Apache-2.0 | https://github.com/k2-fsa/sherpa-onnx/tree/v2.0.4/cmake |
| simple-sentencepiece 0.7 (embedded in the sherpa-onnx library) | pkufool | Apache-2.0 | https://github.com/pkufool/simple-sentencepiece |
| JSON for Modern C++ 3.12.0 (embedded in the sherpa-onnx library) | Niels Lohmann | MIT | https://github.com/nlohmann/json |
| kotlinx-serialization 1.13.0 | JetBrains | Apache-2.0 | https://github.com/Kotlin/kotlinx.serialization |

The Bulgarian model is taken from the copy in `glas-bg`, where its files are renamed compared with the original. They have not been changed here.

The model for English and French belongs to NVIDIA and [NVIDIA's terms](https://developer.nvidia.com/legal/terms) apply to it, not a free licence. If a rights holder objects, write in Issues and the model will be removed.

## The magnifier

The magnifier is a part of the same Android app and brings other third-party components into it. The models are not in git: `tools/fetch-magnifier.sh` puts them in place before the build. Gradle downloads the libraries.

| Component | Author | Licence | Source |
|---|---|---|---|
| PP-OCRv5_mobile_det (`detection.onnx`), finds the lines of print | PaddlePaddle (PaddleOCR) | Apache-2.0 | https://huggingface.co/PaddlePaddle/PP-OCRv5_mobile_det_onnx |
| eslav_PP-OCRv5_mobile_rec (`eslav.onnx`, `eslav.txt`), reads Cyrillic letters | PaddlePaddle (PaddleOCR) | Apache-2.0 | https://huggingface.co/PaddlePaddle/eslav_PP-OCRv5_mobile_rec_onnx |
| latin_PP-OCRv5_mobile_rec (`latin.onnx`, `latin.txt`), reads Latin letters | PaddlePaddle (PaddleOCR) | Apache-2.0 | https://huggingface.co/PaddlePaddle/latin_PP-OCRv5_mobile_rec_onnx |
| ONNX Runtime 1.28.0 (Android library) | Microsoft | MIT | https://github.com/microsoft/onnxruntime |
| CameraX 1.7.0 (`camera-core`, `camera-camera2`, `camera-camera2-pipe`, `camera-common`, `camera-featurecombinationquery`, `camera-lifecycle`) | Google (The Android Open Source Project) | Apache-2.0; `camera-core` also BSD-3-Clause | https://developer.android.com/jetpack/androidx/releases/camera |
| Other AndroidX libraries that CameraX brings (Annotation, Architecture Components, Collection, Concurrent, Core, ExifInterface, Lifecycle, Tracing, VersionedParcelable) | Google (The Android Open Source Project) | Apache-2.0 | https://developer.android.com/jetpack/androidx |
| Dagger 2.59, brought by CameraX | Google | Apache-2.0 | https://github.com/google/dagger |
| ListenableFuture 1.0 (Guava), brought by CameraX | Google | Apache-2.0 | https://github.com/google/guava |
| AutoValue annotations 1.6.3, brought by CameraX | Google | Apache-2.0 | https://github.com/google/auto |
| Jakarta Inject 2.0.1 and javax.inject 1, brought by CameraX | their authors | Apache-2.0 | https://github.com/jakartaee/inject, https://github.com/javax-inject/javax-inject |
| JSpecify 1.0.0, brought by CameraX | The JSpecify Authors | Apache-2.0 | https://github.com/jspecify/jspecify |
| Kotlin standard library, kotlinx-coroutines 1.9.0, atomicfu 0.28.0, JetBrains annotations | JetBrains | Apache-2.0 | https://github.com/JetBrains/kotlin, https://github.com/Kotlin |
| bgmtts2, the Bulgarian voice: the networks (`stress.onnx`, `text.onnx`, `decoder.onnx`) and dictionaries (`stress-pieces.txt`, `symbols.txt`, `acronyms.tsv`, `number-stress.tsv`, `latin-words.tsv`); the rules and tables that turn a text into sounds and finish the wave (rewritten in Kotlin in `magnifier-core`, package `core.voice`); the test data in `magnifier-core/src/jvmTest/resources/voice` | © 2026 Mony Dochev | MIT | https://huggingface.co/monydochev/bgmtts2, through https://github.com/dizag/ChromeAddonTalkBG |


The networks are renamed and not changed. `eslav.txt` and `latin.txt` are the lists of characters taken from the `inference.yml` beside each network. `symbols.txt` and the `.tsv` files have the content of the dictionaries of bgmtts2 in another format.

## Licence texts

This file and the texts below are also inside the APK, in `assets/`.

- [Apache License 2.0](licenses/apache-2.0.txt), for every part listed under it above
- [ONNX Runtime](licenses/onnxruntime.txt)
- [JSON for Modern C++](licenses/nlohmann-json.txt)
- [bgmtts2](licenses/bgmtts2.txt)

## Not verified

For the trackpad, the information about authors and licences comes from the `NOTICE.md` of `glas-bg`, which describes the browser version of sherpa-onnx. Still to be verified:

- which other libraries of the sherpa-onnx build end up in the Android library: its build files also name OpenFst, Eigen,
  KISS FFT, hclust-cpp and utf8proc, and their texts are not shipped yet.

For the magnifier, still to be verified:

- the word lists of bgmtts2, which go into the APK and of which the test data has a few entries: part of them comes from statistics of HPLT 3.0. HPLT gives its packaging of the texts under CC0 and says that it does not own the texts; its pages say nothing about statistics made from them;
- the other libraries embedded in ONNX Runtime: Microsoft lists them in its `ThirdPartyNotices.txt`, which is not shipped yet;
- the native code inside `camera-core` (the POM names BSD-3-Clause beside Apache-2.0), and whose it is;
- the licences of the libraries that CameraX brings, which are taken from their POM files or the parents of those, not from the licence texts.
