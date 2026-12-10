<div align="center">

<img src="docs/images/app_icon.png" alt="ElectroHunt App Icon" width="96" />

# ElectroHunt — إلكترو هانت

**Real-time price & stock comparison for electronic components across 12 verified Egyptian electronics stores.**

[![Download Latest APK](https://img.shields.io/badge/Download-Latest%20APK-00B4D8?style=for-the-badge&logo=android&logoColor=white)](../../releases/latest)
[![Build Signed Release](https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-0077B6?style=for-the-badge&logo=githubactions&logoColor=white)](.github/workflows/build_release.yml)
[![Material 3](https://img.shields.io/badge/Material%203-Dark%20%26%20Light-0F172A?style=for-the-badge)]()
[![Bilingual](https://img.shields.io/badge/Lang-EN%20%2F%20%D8%B9%D8%B1%D8%A8%D9%8A%20RTL-059669?style=for-the-badge)]()

<img src="docs/images/hero_banner.jpg" alt="ElectroHunt Workbench Banner" width="760" />

</div>

---

## Overview

**ElectroHunt** helps makers, robotics teams, and embedded engineers in Egypt find electronic components (ESP32, STM32, sensors, ICs, tools) by querying **12 Egyptian stores concurrently**—ranking matches by lowest price in **EGP (ج.م)** with real-time stock status and one-tap store actions.

### Key Features
- **Concurrent Store Search:** Queries all 12 stores in parallel (WooCommerce Store API, Shopify JSON, and Jsoup HTML parser) with per-store timeouts and shimmer loading skeletons.
- **Grid & List View Toggle:** Switch seamlessly between detailed horizontal **List View** cards and compact 2-column **Grid View** cards (persisted via DataStore).
- **Smart Filters:** Filter by **In Stock Only**, **Lowest Price**, or specific stores.
- **One-Tap Store Actions:** Open product pages, search the exact address in **Google Maps**, send pre-filled **WhatsApp** component inquiries, or visit official **Facebook** pages.
- **Project BOM Calculator:** Bookmark components, adjust quantities, view per-store cost totals, and share your Bill of Materials.
- **Bilingual & Theme-Ready:** Instant **English / العربية (RTL)** and **Light / Dark / System** switching.
- **In-App OTA Auto-Updater:** Checks GitHub Releases and installs signed APK updates in-place without losing saved BOM lists or search history.

---

## Screenshots

| Search Results (List View — Dark) | Search Results (Grid View — Dark) |
| :---: | :---: |
| <img src="docs/screenshots/search_list.png" alt="Search Results List View" width="260" /> | <img src="docs/screenshots/search_grid.png" alt="Search Results Grid View" width="260" /> |

| Project BOM Calculator (Light) | Verified Stores Directory (Light) |
| :---: | :---: |
| <img src="docs/screenshots/bom_calculator.png" alt="BOM Cost Calculator" width="260" /> | <img src="docs/screenshots/stores_directory.png" alt="Stores Directory" width="260" /> |

---

## 12 Verified Egyptian Stores

| # | Store | Area / Address | Links |
| :-: | :--- | :--- | :--- |
| 1 | **Micro Ohm Electronics** | Hadayek El-Zaitoun, Cairo | [Website](https://microohm-eg.com) · [WhatsApp](https://wa.me/201044539059) · [Facebook](https://www.facebook.com/microohm.eg) |
| 2 | **RAM Electronics** | Bab El-Louk / Downtown, Cairo | [Website](https://ram-e-shop.com) · [WhatsApp](https://wa.me/201222117788) · [Facebook](https://www.facebook.com/ram.electronics.shop) |
| 3 | **Future Electronics Egypt** | Abbassia, Cairo | [Website](https://store.fut-electronics.com) · [WhatsApp](https://wa.me/966543167350) · [Facebook](https://www.facebook.com/FutureElectronicsEgypt) |
| 4 | **Free Electronic** | Bab El-Louk, Cairo | [Website](https://free-electronic.com) · [WhatsApp](https://wa.me/201019578773) · [Facebook](https://www.facebook.com/free.electronic) |
| 5 | **Makers Electronics** | El Ibrahimeya, Alexandria & Cairo | [Website](https://makerselectronics.com) · [WhatsApp](https://wa.me/201211981188) · [Facebook](https://www.facebook.com/makerselectronics) |
| 6 | **Ampere Electronics** | 10th of Ramadan City, Ash Sharqiyah | [Website](https://ampere-electronics.com) · [WhatsApp](https://wa.me/20554368101) · [Facebook](https://www.facebook.com/AmpereElectronicsEG) |
| 7 | **UGE Electronics** | Heliopolis, Cairo | [Website](https://uge-one.com) · [WhatsApp](https://wa.me/201066552125) · [Facebook](https://www.facebook.com/UGEElectronics) |
| 8 | **Lampa Tronics** | Bab El-Louk / Downtown Cairo | [Website](https://lampatronics.com) · [WhatsApp](https://wa.me/201050609789) · [Facebook](https://www.facebook.com/lampatronics) |
| 9 | **Most Electronics** | El-Abbassia, Cairo | [Website](https://mostelectronic.com) · [WhatsApp](https://wa.me/201021378051) · [Facebook](https://www.facebook.com/mostelectronic) |
| 10 | **MTM Electronic** | Bab El-Louk / Downtown Cairo | [Website](https://mtm-electronic.com) · [WhatsApp](https://wa.me/201097774499) · [Facebook](https://www.facebook.com/mtmelectronics) |
| 11 | **El Nekhely Electronics Mall** | Bab El-Louk, Abdeen, Cairo | [Website](https://nekhely.store) · [WhatsApp](https://wa.me/201270900005) · [Facebook](https://www.facebook.com/ElNekhelyElectronicsMall) |
| 12 | **HD Electronics** | 6th of October City, Giza | [Website](https://hdelectronicseg.com) · [WhatsApp](https://wa.me/201229718562) · [Facebook](https://www.facebook.com/HDElectronicsEG) |

---

## Automated CI/CD & Screenshots

On every push to `main` or `v*` tag, [`.github/workflows/build_release.yml`](.github/workflows/build_release.yml):
1. Runs `ScreenshotGeneratorTest` to render and commit updated UI PNGs in `docs/screenshots/`.
2. Builds a consistently signed release APK (`app-release.apk`) and publishes it to [GitHub Releases](../../releases/latest).
