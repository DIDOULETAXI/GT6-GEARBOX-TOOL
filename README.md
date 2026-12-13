# GT6 Gearbox Tool V1.6.1

**[Download the APK](https://github.com/DIDOULETAXI/GT6-GEARBOX-TOOL/releases/latest)**

## What's new in V1.6.1

- Transmission Flip instructions now remain fixed when adjusting Final Gear.
- Removed the duplicate Final Gear setting from the Transmission Flip panel. Adjust Final Gear below the chart.
- Gearbox calculations, vehicle data and chart features remain unchanged.

## What's new in V1.6

- Exact / Scale: switch between precise gear speeds and shift RPM values or standard chart scales.
- Downshift: display the maximum downshift speed for each gear, with white labels arranged in a staircase and diagonal guide lines.
- Improved gear colors, red rev limiter and red shift markers.
- Exact speeds are permanently staggered across two rows with matching colored dotted guides, keeping the chart height stable when adjusting Final Gear.
- Compact single-row chart controls.

The existing gearbox calculations and vehicle database remain unchanged.

<p align="center">
  <img src="docs/gt6-gearbox-tool-screenshot.webp" alt="GT6 Gearbox Tool V1.5 screenshot" width="240">
  <img src="docs/formula-gran-turismo.webp" alt="Formula Gran Turismo gearbox setup" width="240">
  <img src="docs/oullim-motors-spirra-prototype-04.webp" alt="Oullim Motors Spirra Prototype 2004 gearbox setup" width="240">
  <img src="docs/gt6-gear-chart-v1.6.webp" alt="GT6 Gearbox Tool V1.6 — Exact and Downshift chart" width="240">
</p>

Free offline gearbox tuning tool for Gran Turismo 6, based on the transmission Flip method. Android 6.0 or later.

- 1,247 vehicles from 108 manufacturers; 1,239 standard Flip configurations.
- Final Gear and individual gear ratio adjustments, calculated speeds and shift RPM, gear chart, km/h or mph.
- Portrait and landscape layouts.

## Transmission Flip

1. Install the fully customizable transmission and reset its settings to default.
2. Set Final Gear to its maximum.
3. Set Max. Speed to its minimum.
4. Adjust Final Gear and the individual ratios as indicated by the tool.

Eight nonstandard vehicles do not have a standard Flip calculator. Speeds are calculated from the selected gear ratios and engine RPM limit.

## Build from source

Android SDK 35, JDK 17, Gradle 8.9, Android Gradle Plugin 8.7.3 and Kotlin 2.0.21. Use Android Studio or run `gradle :app:assembleDebug` with Gradle 8.9 installed. Android 6.0+ (API 23). The distribution signing key is private.

## License

[PolyForm Noncommercial License 1.0.0](LICENSE). Free noncommercial use, modification and sharing. Commercial use or sale requires separate permission from DIDOU__3D.

## Community feedback

If you notice any incorrect values, bugs or other issues, please let me know.

Enjoy!

**DIDOU__3D**