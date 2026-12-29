# Third-Party Notices & Open-Source Licenses

PickupCode incorporates or derives from the following open-source libraries, assets, and design references. All third-party components listed below remain under their respective licenses.

## 1. Derived Vector Assets

### Microsoft Fluent UI Emoji (`microsoft/fluentui-emoji`)
- **Repository**: https://github.com/microsoft/fluentui-emoji
- **License**: MIT License
- **Derived Files**:
  - `app/src/main/res/drawable/ic_new_year_sparkles.xml` (derived from `Sparkles/Flat/sparkles_flat.svg`)
  - `app/src/main/res/drawable/ic_new_year_fireworks.xml` (derived from `Fireworks/Flat/fireworks_flat.svg`)

```text
MIT License

Copyright (c) Microsoft Corporation.

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE
```

---

## 2. Third-Party Libraries (Gradle Dependencies)

| Library | Repository / Source | License | Usage |
| :--- | :--- | :--- | :--- |
| **RapidOCR / RapidOCR4J-Android** | https://github.com/RapidAI/RapidOCR<br>https://github.com/hzkitty/RapidOCR4J | Apache-2.0 | On-device offline OCR engine (`full` edition) |
| **ONNX Runtime Android** | https://github.com/microsoft/onnxruntime | MIT | On-device neural network inference (`full` edition) |
| **OpenCV Android** | https://github.com/opencv/opencv | Apache-2.0 | Local image preprocessing for OCR (`full` edition) |
| **ZXing Core** | https://github.com/zxing/zxing | Apache-2.0 | Local QR code generation & image decoding |
| **Reorderable** | https://github.com/Calvin-LL/Reorderable | Apache-2.0 | Smooth drag-and-drop list reordering |
| **compose-wheel-picker** | https://github.com/zj565061763/compose-wheel-picker | MIT | Wheel pickers for closing-time & overdue settings |
| **AndroidX / Jetpack Compose / Room / DataStore** | https://developer.android.com/jetpack | Apache-2.0 | Core Android UI, storage & lifecycle framework |
| **Kotlin & Kotlinx Coroutines** | https://github.com/JetBrains/kotlin | Apache-2.0 | Language runtime & structured concurrency |

---

## 3. Design & Feature References

- **[compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)** (Apache-2.0): Referenced for same-window overlay dialog architecture, nested pull-to-dismiss sheets, and spring motion tuning.
- **[ranhou2/takegai-fastcode](https://github.com/ranhou2/takegai-fastcode)** (MIT): Referenced for multi-platform DeepLink routes and feature inspiration (item remark presets and merge backup restore concepts).
