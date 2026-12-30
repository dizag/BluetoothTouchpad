# NOTICE: third parties

The Android app contains the following third-party components. None of them is in git: `tools/fetch-speech.sh` puts them in place before the build.

| Component | Author | Licence | Source |
|---|---|---|---|
| Recognition model bulgarian-asr-zipformer (`encoder.int8.onnx`, `decoder.int8.onnx`, `joiner.int8.onnx`, `tokens.txt`), version 8d2f8f4f | preslaff | Apache-2.0 | https://huggingface.co/preslaff/bulgarian-asr-zipformer |
| Model for English and French `sherpa-onnx-nemo-fast-conformer-transducer-en-de-es-fr-14288-int8` (the same four file names) | NVIDIA (NeMo), converted by k2-fsa | NVIDIA NGC Terms of Use; **not a free licence** | https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models |
| sherpa-onnx 2.0.4 (Android library) | k2-fsa / Xiaomi Corporation | Apache-2.0 | https://github.com/k2-fsa/sherpa-onnx |
| ONNX Runtime (embedded in the sherpa-onnx library) | Microsoft | MIT | https://github.com/microsoft/onnxruntime |

The Bulgarian model is taken from the copy in `glas-bg`, where its files are renamed compared with the original. They have not been changed here.

The model for English and French belongs to NVIDIA and [NVIDIA's terms](https://developer.nvidia.com/legal/terms) apply to it, not a free licence. If a rights holder objects, write in Issues and the model will be removed.

## Not verified

The information about authors and licences comes from the `NOTICE.md` of `glas-bg`, which describes the browser version of sherpa-onnx. Still to be verified:

- the version of ONNX Runtime in the Android library;
- the other libraries embedded in sherpa-onnx, and their licences;
- that the full licence texts and copyright notices are shipped with the app;
- the Kotlin libraries and the libraries of `:core`, which also go into the APK.
