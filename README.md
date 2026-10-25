# Axiom Studio — Enterprise CAS, Scientific & Financial Engine for Android
**Commercial Non-Exclusive License & Source Code Distribution (License Fee: $79 USD)**

Axiom Studio is an all-in-one, high-performance mathematical, scientific, financial, and analytical computing engine built natively for Android using **Kotlin** and **Jetpack Compose (Material Design 3)**.

---

## 🚀 Key Features & Capabilities

### 1. Computer Algebra System (CAS) & Symbolic Mathematics
- **Symbolic Differentiation & Limits**: Evaluate derivative operators, expressions, and limits $\lim_{x \to a} f(x)$.
- **Integral Calculus**: Symbolic integration and high-precision numerical quadrature (Simpson's Rule, Adaptive Quadrature).
- **Special Functions**: High-precision Gamma function $\Gamma(x)$, Beta function $B(x, y)$, error functions, Bessel functions, and factorial computations.
- **Variable & Function Binding**: Full dynamic variable assignments and custom user-defined multi-variable functions.

### 2. Financial & Quantitative Engine
- **NPV & IRR Solver**: Net Present Value & Internal Rate of Return calculations utilizing Newton-Raphson cash flow discount algorithms with Year 0 initial outflows ($T_0$).
- **Time Value of Money (TVM)**: Solve for Present Value (PV), Future Value (FV), Payment (PMT), Interest Rate (I/Y), and Number of Periods (N) with Annuity Due and Ordinary Annuity toggles.
- **Loan Amortization Schedule**: Complete amortization tables with principal/interest breakdowns, cumulative totals, and CSV/PDF export options.
- **Black–Scholes Options Pricing**: Call and Put options valuation engine using the Black–Scholes–Merton continuous model with Greeks ($\Delta, \Gamma, \Theta, \mathcal{V}, \rho$).
- **IEEE 754 Floating-Point Inspector**: 32-bit (Single) and 64-bit (Double) IEEE 754 floating-point visualizer, displaying sign bit, biased exponent, mantissa, and exact hex representation.

### 3. Graphics, Plotting & Statistical Distributions
- **Interactive 2D Grapher**: Cartesian ($y = f(x)$), Polar ($r = f(\theta)$), and Parametric ($x(t), y(t)$) function plotting with real-time pinch-to-zoom, pan, tracing, and root-finding.
- **3D Surface Grapher**: Interactive 3D mesh renderer for $z = f(x, y)$ with touch rotation, camera zooming, contour slicing, and high-resolution image export.
- **Probability Distributions**: Normal (Gaussian) distribution calculator with interactive probability density function (PDF) and cumulative distribution function (CDF) curves.

### 4. Matrix & Linear Algebra Engine
- High-precision matrix operations: Determinants, Inverses, Eigenvalues, Eigenvectors, Gaussian Elimination, Matrix Multiplication, LU Decomposition, and Rank evaluation.

### 5. Enterprise & Productivity Features
- **PDF & CSV Export Engine**: Export amortization schedules, financial cash flow reports, regression analytics, and calculation histories to PDF and CSV files.
- **Live Currency Converter API**: Real-time exchange rate updates with offline fallback caching and multi-currency support.
- **Cloud Backup & Cloud Sync**: Firebase-ready cloud history synchronization, custom formulas backup, and multi-device state restore.
- **Natural Language Math Solver (NLP)**: Offline mathematical parsing engine capable of interpreting human natural language prompts (e.g., *"calculate NPV for 100000 with 10% rate"*).
- **Scripting & Sandbox Engine**: Embeddable mathematical interpreter for batch computations and user scripts.
- **Internationalization (i18n)**: Native UI localization support in **English, Sinhala (සිංහල), Spanish, French, German, and Japanese**.
- **Wear OS Companion UI**: Dedicated compact layout screen designed for Android smartwatches and Wear OS devices.

---

## 🛠 Tech Stack & Architecture

- **Language**: 100% Native Kotlin
- **UI Framework**: Jetpack Compose with Material Design 3 (Dynamic Color, Light/Dark Modes)
- **Architecture**: MVVM + Clean Architecture principles with state flow management (`StateFlow`, `collectAsStateWithLifecycle`)
- **Async & Reactive**: Kotlin Coroutines & Flows
- **Local Storage**: DataStore & Room ready
- **Export Drivers**: Android PDF Document API & Custom CSV Formatter

---

## 📂 Project Directory Structure

```
.
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/axiom/studio/
│   │       │   ├── ai/          # Natural Language Math Engine
│   │       │   ├── cas/         # Computer Algebra System & Parser
│   │       │   ├── export/      # PDF & CSV Export Manager
│   │       │   ├── financial/   # TVM, NPV/IRR, Amortization, Black-Scholes, Currency
│   │       │   ├── graphics/    # 2D/3D Graphers & Probability Distributions
│   │       │   ├── history/     # Cloud & Local Calculation History
│   │       │   ├── localization/# Multi-language Language Manager
│   │       │   ├── matrix/      # Linear Algebra Engine
│   │       │   ├── scripting/   # Mathematical Scripting Sandbox
│   │       │   └── ui/          # Jetpack Compose Screens, Navigation, & Wear Companion
│   │       ├── res/             # Android Resources, Strings, Styles
│   │       └── AndroidManifest.xml
│   └── build.gradle.kts
├── gradle/
│   └── wrapper/                 # Full Gradle Wrapper Binaries
├── gradlew                      # Executable Linux/macOS build script
├── gradlew.bat                  # Executable Windows build script
├── README.md                    # Project Documentation
└── LICENSE                      # Commercial Non-Exclusive License Agreement
```

---

## 💻 How to Build & Run

### Prerequisites
- **Android Studio**: Ladybug / Jellyfish or newer (2024.1+)
- **JDK**: Java 17 or Java 21
- **Android SDK**: API Level 34 (Android 14) minimum build target

### Steps
1. **Clone or Extract Source Code**:
   ```bash
   git clone <repository_url>
   # or extract the package ZIP archive
   ```
2. **Open in Android Studio**:
   - Open Android Studio $\to$ `File` $\to$ `Open...` $\to$ Select the root directory of this project.
   - Android Studio will automatically recognize the included **Gradle Wrapper** (`gradlew` / `gradlew.bat`).
3. **Build via Command Line**:
   - **Windows**:
     ```cmd
     gradlew.bat assembleDebug
     ```
   - **macOS / Linux**:
     ```bash
     ./gradlew assembleDebug
     ```
4. **Run on Emulator or Device**:
   - Press **Shift + F10** or click the **Run** button in Android Studio.

### 🤖 Automatic GitHub Actions CI/CD Build (APKs)
This repository includes an automated GitHub Actions CI/CD workflow (`.github/workflows/build.yml`).
- Every `git push` or `pull request` automatically builds **Debug APK** and **Release APK**.
- You can also manually trigger a build from GitHub under **Actions** $\to$ **Android APK CI/CD Build** $\to$ **Run workflow**.
- Compiled APK files can be downloaded directly from the **Artifacts** section of any completed GitHub Actions workflow run.

---

## 📜 Commercial Non-Exclusive License

This source code repository is distributed under a **Non-Exclusive Commercial Source Code License ($79.00 USD)**.
Upon purchasing this license, the Licensee is granted perpetual, worldwide, non-exclusive rights to customize, build, monetize, and publish compiled applications based on this codebase on Google Play Store or other distribution platforms.

For full license terms and restrictions, see the [`LICENSE`](./LICENSE) file included in the root directory.

---

## 📞 Contact & Developer Support

For licensing inquiries, source code support, customization requests, or purchase verification, please contact the author directly:

- **Email**: [ssasmitha616@gmail.com](mailto:ssasmitha616@gmail.com)
- **WhatsApp**: [+94 70 182 0939](https://wa.me/94701820939)


