# Apna Karobar React Native UI

This folder contains the new React Native + TypeScript presentation layer.

## Current status
- Dashboard, shop directory/search, summary cards, settings shell, bottom navigation, add-shop sheet, and reusable button/card styles are scaffolded.
- Lucide icons and a consistent spacing/color/radius system are in place.
- A typed native-module boundary is defined for shops, location, navigation and backup.
- The native-module implementation and Android launcher integration are intentionally not switched on yet. The existing Kotlin/Compose app remains the active app until feature parity is reached.

## Run type checks
Use Node.js 20.19.4 or newer:
```sh
npm install
npm run typecheck
```

## Migration rule
Do not remove the existing Kotlin implementation or alter the SQLite schema as part of UI work. Implement and test the Android bridge against the current database APIs first, then migrate one screen at a time. Keep the map on the existing MapLibre Native implementation until its React Native host is tested on the target Android devices.
