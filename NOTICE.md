# NOTICE — трети страни

Приложението за Android съдържа следните чужди компоненти. Нито един от тях не е в git: `tools/fetch-speech.sh` ги слага преди компилиране.

| Компонент | Автор | Лиценз | Източник |
|---|---|---|---|
| Модел за разпознаване bulgarian-asr-zipformer (`encoder.int8.onnx`, `decoder.int8.onnx`, `joiner.int8.onnx`, `tokens.txt`), версия 8d2f8f4f | preslaff | Apache-2.0 | https://huggingface.co/preslaff/bulgarian-asr-zipformer |
| sherpa-onnx 2.0.4 (библиотека за Android) | k2-fsa / Xiaomi Corporation | Apache-2.0 | https://github.com/k2-fsa/sherpa-onnx |
| ONNX Runtime (вграден в библиотеката на sherpa-onnx) | Microsoft | MIT | https://github.com/microsoft/onnxruntime |

Моделът е взет от копието в `glas-bg`, където файловете му са преименувани спрямо оригинала. Тук не са променяни.

## Непроверено

Сведенията за авторите и лицензите са от `NOTICE.md` на `glas-bg`, който описва версията на sherpa-onnx за браузър. Преди разпространение на APK остава да се провери:

- версията на ONNX Runtime в библиотеката за Android;
- другите библиотеки, вградени в sherpa-onnx, и техните лицензи;
- пълните текстове на лицензите и бележките за авторски права да вървят с приложението;
- библиотеките на Kotlin и на `:core`, които също влизат в APK.
