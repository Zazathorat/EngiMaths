# EngiMaths 📐

**An Android app that solves engineering mathematics problems step by step — and shows you the maths with graphs.**

Pick a module, pick the *type* of question, type in your own values, and EngiMaths writes out the full worked solution the way a model exam answer is laid out — revealed one step at a time — then visualises the result. Every answer is also cross-checked by an independent numerical method.

Built for second-year Computer Engineering (Mumbai University syllabus): **Engineering Mathematics III & IV**.

<p align="center">
  <img src="docs/fourier.png" width="720" alt="Fourier partial sums converging to a square wave">
</p>

## ⬇️ Download

Grab the latest APK from the **[Releases](../../releases)** page, open it on your phone and allow *Install unknown apps* when asked. Requires Android 7.0+.

## ✨ What it does

| Module | Problem types (each with its own input screen + step-by-step solver) |
|---|---|
| **Laplace Transform** | L{k·e^(at)·tⁿ·f(ct)} · evaluate ∫₀^∞ e^(−pt) f(t) dt · L{f(t)/t} · inverse Laplace by partial fractions (incl. e^(−as)) · inverse by convolution · **solve ODEs** · numerical checker · shifting-theorem visualiser |
| **Fourier Series** | Full range on any interval (piecewise f) · half-range sine · half-range cosine · deduction at a point · Parseval's identity — with the **general term** detected, e.g. aₙ = 4(−1)ⁿ/n² |
| **Number Theory** | Euclid · extended Euclid / Bézout · inverse mod m · linear congruences · modular exponentiation (Fermat/Euler) · CRT · prime factors, φ(n) |
| **Relations & Digraphs** | Property check *with counterexamples* · matrix & digraph drawing · closures · Warshall's algorithm step by step · paths of length 2 · equivalence classes |
| **Matrices** (EM-IV) | Eigenvalues & eigenvectors, diagonalisation (P, D) · Cayley–Hamilton & A⁻¹ · 2×2 transformation view |
| **Graph plotter** | Up to 4 functions, pinch-zoom, pan, tap to read values |

<p align="center">
  <img src="docs/mockup.png" width="230" alt="Worked-solution layout">
  &nbsp;&nbsp;
  <img src="docs/digraph.png" width="300" alt="Digraph with transitive-closure edges">
</p>

## 🧠 How it works

No external CAS — a small maths engine written in pure Kotlin solves problems the way a student would:

- **Expression parser** that understands how students type: `3sin(2x)`, `(x+1)(x-1)`, `e^(-t)`, `u(t-2)`.
- **Laplace** from standard results + theorems: multiplication by t via d/ds[N/qᵐ] = (N′q − mNq′)/qᵐ⁺¹, then first shifting.
- **Partial fractions for any poles** — roots by Durand–Kerner, coefficients from a Taylor expansion at each pole (real, repeated and complex), written in exam form e^(αt)(B cos ωt + C sin ωt).
- **ODEs** transformed term by term with initial conditions, solved for Y(s), inverted — and verified against an **RK4** numerical solution.
- **Fourier** coefficients by Simpson's rule, then matched to exam-style general terms (c/nᵖ, c(−1)ⁿ/nᵖ, c/(n² ± 1)…) and printed in exact form (fractions, π, √, sinh π).
- Discrete maths & matrices: Euclid tables, CRT, Warshall, Faddeev–LeVerrier characteristic polynomial, eigenspaces.

<p align="center">
  <img src="docs/arch.png" width="640" alt="Architecture">
</p>
<p align="center">
  <img src="docs/ode.png" width="640" alt="Laplace solution vs RK4">
</p>

## ✅ Tested against textbook answers

| Question | Result |
|---|---|
| L{t e^(−2t) sin 3t} | 6(s + 2)/((s + 2)² + 9)² ✓ |
| L⁻¹{s/(s² + 4)²} | ¼ t sin 2t ✓ |
| y″ − 3y′ + 2y = 4e^(3t), y(0)=−3, y′(0)=5 | −9eᵗ + 4e^(2t) + 2e^(3t) ✓ |
| Fourier: x² on (−π, π) | π²/3 + Σ 4(−1)ⁿ/n² cos nx ✓ |
| Fourier: x sin x on (−π, π) | a₁ = −½, aₙ = −2(−1)ⁿ/(n² − 1) ✓ |
| x ≡ 2, 3, 2 (mod 3, 5, 7) | x ≡ 23 (mod 105) ✓ |
| Eigen of [[2,1,1],[1,2,1],[0,0,1]] | λ = 1, 1, 3 — diagonalisable ✓ |

## 🛠️ Build it yourself

1. Install [Android Studio](https://developer.android.com/studio).
2. `git clone https://github.com/Zazathorat/EngiMaths.git` and open the folder.
3. Let Gradle sync, then **Build → Generate App Bundles or APKs → Generate APKs**.

Open `ui/Previews.kt` in **Split** view to see every screen in the Compose Preview.

**Tech:** Kotlin 2.0 · Jetpack Compose · Material 3 · Navigation Compose · Compose Canvas · min SDK 24.

## 📁 Project structure

```
app/src/main/java/com/shubham/engimaths/
├── data/Syllabus.kt        ← subjects → modules → problem types (drives the whole app)
├── math/                   ← pure-Kotlin solving engine (no Android dependencies)
├── ui/problems/            ← one file per module: inputs → steps → visuals
├── ui/screens/             ← home, module, problem router, plotter
└── ui/GraphCanvas.kt, Components.kt, Previews.kt
```

Adding a module = add it to `Syllabus.kt`, write a solver in `math/` that returns `Step`s, and a screen in `ui/problems/`.

## 🗺️ Roadmap

- Remaining EM-III and EM-IV modules
- Past-paper mode — university questions grouped by type, straight into the solver
- Practice mode with fresh questions and answer checking
- Export a worked solution as PDF

## 👤 Author

**Shubham Thorat** — SY Computer Engineering, Pillai College of Engineering, New Panvel

## 📄 License

[MIT](LICENSE)
