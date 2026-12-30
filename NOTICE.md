# NOTICE — трети страни

Приложението за Android съдържа следните чужди компоненти. Нито един от тях не е в git: `tools/fetch-speech.sh` ги слага преди компилиране.

| Компонент | Автор | Лиценз | Източник |
|---|---|---|---|
| Модел за разпознаване bulgarian-asr-zipformer (`encoder.int8.onnx`, `decoder.int8.onnx`, `joiner.int8.onnx`, `tokens.txt`), версия 8d2f8f4f | preslaff | Apache-2.0 | https://huggingface.co/preslaff/bulgarian-asr-zipformer |
| Модел за английски и френски `sherpa-onnx-nemo-fast-conformer-transducer-en-de-es-fr-14288-int8` (същите четири имена на файлове) | NVIDIA (NeMo), преобразуван от k2-fsa | NGC Terms of Use на NVIDIA; **не е свободен лиценз** | https://github.com/k2-fsa/sherpa-onnx/releases/tag/asr-models |
| sherpa-onnx 2.0.4 (библиотека за Android) | k2-fsa / Xiaomi Corporation | Apache-2.0 | https://github.com/k2-fsa/sherpa-onnx |
| ONNX Runtime (вграден в библиотеката на sherpa-onnx) | Microsoft | MIT | https://github.com/microsoft/onnxruntime |

Българският модел е взет от копието в `glas-bg`, където файловете му са преименувани спрямо оригинала. Тук не са променяни.

Моделът за английски и френски принадлежи на NVIDIA и за него важат [условията на NVIDIA](https://developer.nvidia.com/legal/terms), а не свободен лиценз. Ако притежател на права възрази, пишете в Issues и моделът ще бъде махнат.

## Непроверено

Сведенията за авторите и лицензите са от `NOTICE.md` на `glas-bg`, който описва версията на sherpa-onnx за браузър. Остава да се провери:

- версията на ONNX Runtime в библиотеката за Android;
- другите библиотеки, вградени в sherpa-onnx, и техните лицензи;
- пълните текстове на лицензите и бележките за авторски права да вървят с приложението;
- библиотеките на Kotlin и на `:core`, които също влизат в APK.
