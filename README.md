<div align="center">

# Photon BMP · Santoni & Jacquard 8-Bit CAD Studio

**Exact 8-bit indexed BMP studio (ZERO anti-aliasing) for Santoni TOP2 / EVO seamless knitting, sock & hosiery Jacquard, and circular textile programming — for Android & Windows PC.**

[![Latest Release](https://img.shields.io/github/v/release/vn-1993/photon-bmp?label=Download%20Latest&color=0E5CAD&style=for-the-badge)](https://github.com/vn-1993/photon-bmp/releases/latest)
[![Android APK](https://img.shields.io/badge/Android-Signed%20APK-15803D?style=for-the-badge&logo=android&logoColor=white)](https://github.com/vn-1993/photon-bmp/releases/latest)
[![Windows PC](https://img.shields.io/badge/Windows-Portable%20.EXE-0284C7?style=for-the-badge&logo=windows&logoColor=white)](https://github.com/vn-1993/photon-bmp/releases/latest/download/PhotonBMP-win64-portable.zip)
[![Languages](https://img.shields.io/badge/Languages-9%20(inc.%20RTL%20AR%20%26%20UR)-6D28D9?style=for-the-badge)](#multilingual-9-languages)

</div>

---

## Downloads · Descargas Directas

| Platform | Direct Link | Notes |
| --- | --- | --- |
| **Android (Phone & Tablet)** | [**Download Latest `.apk`**](https://github.com/vn-1993/photon-bmp/releases/latest) | Auto-updates in-app via GitHub Releases (OTA) |
| **Windows 10/11 (64-bit PC)** | [**Download `PhotonBMP-win64-portable.zip`**](https://github.com/vn-1993/photon-bmp/releases/latest/download/PhotonBMP-win64-portable.zip) | Portable `.exe` with built-in QR code to install Android APK |

> **Cross-device handoff:** From the Android Hamburger Menu tap **Send PC version (Windows .exe)** to share the PC link to yourself. From the Windows PC app click **App Android (QR)** to scan and download the APK directly to your phone.

---

## Why Photon BMP? · ¿Por qué Photon BMP?

Standard raster editors (Photoshop, Paint, mobile apps) silently introduce anti-aliasing, RGB color drift, or convert files to 24-bit — ruining indexed knitting maps (`SDI` / `DIS` / `PAT`). **Photon BMP** operates directly on a **native 8-bit indexed palette buffer** (`ByteArray` with exact Santoni TOP2 21-color & EVO 57-color indices) with **ZERO anti-aliasing**.

### Key Pro Features · Funciones Principales

- **1:1 Native Edge Refine (`De-jag`)**: Cleans irregular staircase/jagged steps on diagonal lines and curves at exact 1:1 resolution without adding anti-aliasing or breaking thin 1–2 px stripes.
- **Align Orthogonal (`H/V`)**: Straightens long 1–4 px drifts on horizontal and vertical stripes while leaving diagonals and curves untouched.
- **8-Feed Collision Fix (`Colisiones 8S`)**: Detects and closes connected color blocks clashing against boundary lines (Santoni 8-feed rules), stopping cleanly at divider lines.
- **Image Trace (`PowerTRACE`)**: CorelDRAW/Illustrator-style bitmap-to-Bézier vectorization with Detail, Smoothing, Corner Smoothness, Background Removal, SVG export, and clean 8-bit BMP rasterization.
- **Visual + Numeric Crop Canvas (`Recortar`)**: Drag any of the 4 edges/corners visually or enter exact pixel coordinates (`Left X1`, `Top Y1`, `Right X2`, `Bottom Y2`) with `-10 / -1 / +1 / +10` nudge controls and 1-tap **Auto-trim margins**.
- **Pixel-Exact Area Selection**: Drag a selection or tap **Full area**, then fine-tune all 4 sides numerically to the exact pixel. Copy/Cut to transparent, single-color transparency filter, Mirror H/V, Rotate 90°, or 1-tap Crop.
- **Lossless BMP Compression (`BI_RLE8`)**: Open and save both classic uncompressed 8-bit BMPs and **lossless RLE8 compressed BMPs** (up to 85% smaller file size with identical pixel-for-pixel indices).
- **Sock / Hosiery & Seamless Presets**: Instant canvases for Santoni (`1440×4360`, `1440×5040`, `1440×6360`, `720×1200`) and Sock/Jacquard (`144×200`, `168×220`, `200×260`), plus live **Colors in design & Max colors per course (row)** telemetry.
- **Stitch Pattern Library & `.bmp` Export**: Organize custom stitches into size folders, design with 2×2 live repeat preview, apply `SDI → DIS` conversion recipes, and download individual patterns as `.bmp`.
- **Pixel Grid & Full-App Customizable Themes**: Crisp Paint/Photoshop pixel grid when zoomed in, plus 4 complete UI themes (**Photon Classic Light**, **Dark Pro Photoshop**, **Midnight CAD**, **Neutral Gray**) and custom canvas backdrops.
- **Clean Mobile Workspace — 2 Magnetic Floating Menus (4 Sides + 4 Corners Fan Mode)**:
  - One **Hamburger Menu (`☰`)** with `ℹ️` explanations for every feature — zero duplicate clutter.
  - Only **2 floating menus** on canvas (**Tools** and **Colors**) that magnetically snap to all **4 sides** (compact linear bar) and all **4 corners** (**Radial Fan Mode**).
  - Built-in **Interactive Step-by-Step Guided Tour** (coach marks) for new users, replayable anytime from the menu.

---

## Live Cloud Template Library (`SDI` / `DIS` / `PAT`)

The app connects directly to the [`SDI/`](./SDI), [`DIS/`](./DIS), and [`PAT/`](./PAT) folders in this repository:
- Upload any `.bmp` alongside a companion preview photo with the same base name (`.jpg`, `.png`, or `.webp`, e.g., `0003PL33-SDI.bmp` + `0003PL33-SDI.jpg`).
- On the PicsArt-style Start Screen, designers browse the real garment photos, peek at the underlying `.bmp` with one tap, and tap to open the exact 8-bit `.bmp` directly in the editor.

---

## Multilingual (9 Languages)

Switch language instantly in-app without losing your canvas:

| Language | Flag | Direction |
| --- | --- | --- |
| Español | 🇪🇸 | LTR |
| English | 🇬🇧 | LTR |
| اردو (Urdu) | 🇵🇰 | **RTL** |
| Français | 🇫🇷 | LTR |
| Português | 🇧🇷 | LTR |
| Italiano | 🇮🇹 | LTR |
| Türkçe | 🇹🇷 | LTR |
| العربية (Arabic) | 🇸🇦 | **RTL** |
| 中文 (Chinese) | 🇨🇳 | LTR |

---

## Build from Source

### Android (`:app`)
```bash
# Run all unit tests
./gradlew :app:testDebugUnitTest

# Assemble release APK
./gradlew :app:assembleRelease
```

### Windows Desktop (`:desktop`)
```bash
# Run desktop unit tests & build runnable uber-JAR
./gradlew :desktop:test :desktop:fatJar
```

---

## Contact & Technical Support · Contacto

- **Email**: [jesusvallejomplvt@gmail.com](mailto:jesusvallejomplvt@gmail.com)
- **GitHub**: [https://github.com/vn-1993/photon-bmp](https://github.com/vn-1993/photon-bmp)
- **WhatsApp**: [+52 445 122 9267](https://wa.me/524451229267) *(Technical support & textile design community only — no sales or spam)*
