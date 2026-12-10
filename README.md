<div align="center">

<img src="docs/images/app_icon.png" alt="ElectroHunt App Icon" width="96" />

# ElectroHunt — إلكترو هانت

**Real-time price & stock comparison for electronic components across Egyptian stores.**

[![Build Signed Release](https://img.shields.io/badge/Android-Kotlin%20%2B%20Compose-0061A4?logo=android)](.github/workflows/build_release.yml)
[![Material 3](https://img.shields.io/badge/UI-Material%203%20Dark%20%2F%20Light-38BDF8)]()
[![Bilingual](https://img.shields.io/badge/Language-EN%20%2F%20%D8%B9%D8%B1%D8%A8%D9%8A-059669)]()

<img src="docs/images/hero_banner.jpg" alt="ElectroHunt Workbench Banner" width="760" />

</div>

---

## Key Features

- **Concurrent Store Search:** Queries Egyptian electronics stores in parallel (WooCommerce Store API, Shopify JSON, & Jsoup HTML fallback) with per-store timeouts so slow sites never block fast results.
- **Lowest Price & Stock Filters:** Sorts results by lowest price in **EGP (ج.م)** with **In Stock Only** and per-store filters.
- **One-Tap Actions:** Open product pages, **Google Maps** branch locations, pre-filled **WhatsApp** stock inquiries, and official **Facebook** pages.
- **Project BOM Calculator:** Save components, adjust quantities, view per-store cost totals, and share your BOM.
- **18+ Egyptian Stores Directory:** Includes Micro-Ohm, Future Electronics, RAM, Free, Makers, Ampere, UGX, Lampa Tronics, Most, MTM, El-Nekhely Mall, ElectroPi, Robotech, Electronic Shop Egypt, Dot Electronics, E-Components, Majd, and FabLab Egypt.
- **Bilingual & Theme-Ready:** Instant **English / العربية (RTL)** and **Light / Dark / System** switching.
- **In-App OTA Updater:** Checks GitHub Releases and installs signed `.apk` updates in-place without losing saved BOM lists or search history.

---

## Screenshots

<div align="center">
<table>
  <tr>
    <td align="center"><b>Search & Price Comparison (Dark)</b></td>
    <td align="center"><b>Project BOM Cost Calculator (Light)</b></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/compare_preview.jpg" alt="ElectroHunt Compare Screen" width="280" /></td>
    <td align="center"><img src="docs/images/bom_preview.jpg" alt="ElectroHunt BOM Screen" width="280" /></td>
  </tr>
</table>
</div>

---

## Tech Stack

- **Kotlin & Jetpack Compose** (Material 3, Navigation Compose, Edge-to-Edge)
- **OkHttp + Jsoup + Kotlinx Serialization** (Resilient concurrent scraping & API client)
- **Room + DataStore** (Local BOM persistence, search history, theme & language prefs)
- **GitHub Actions + FileProvider** (Automated signed APK releases & seamless in-app updates)

---

## Release & CI/CD Setup

Every push to `main` or `v*` tag triggers [`.github/workflows/build_release.yml`](.github/workflows/build_release.yml) to build a consistently signed `app-release.apk` and publish a GitHub Release.

See [`RELEASE_SIGNING_GUIDE.md`](RELEASE_SIGNING_GUIDE.md) for the 3-step keystore setup (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`).
