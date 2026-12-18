# React Native UI Migration

## Goal
Move the Apna Karobar presentation layer from Jetpack Compose to React Native while preserving existing Android-native data and map capabilities.

## Architecture
- React Native + TypeScript owns screens, navigation, design system, forms, dialogs, and interaction states.
- Existing Kotlin SQLiteOpenHelper database, encrypted backup/restore, photo storage, location permissions, and MapLibre Native remain Android-native behind typed React Native modules/views.
- Business records stay local. Offline-first behavior remains a product invariant.
- MapLibre remains native initially so attribution, permitted offline tile downloads, and existing map behavior are preserved.

## Migration sequence and status
1. React Native Android build and TypeScript app shell: Gradle plugin, autolinking, Hermes, Application host, and a separate non-launcher React Native activity are configured.
2. Native data bridges: shop CRUD, inventory reads/writes/stock adjustments, and encrypted backup/restore are implemented and registered in the staged host. Photo picker bridging remains outstanding.
3. React Native dashboard, shop directory/search, details, add/edit/delete: UI scaffold and shop SQLite bridge are committed. The Compose screen remains the active launcher.
4. Inventory screen: React Native product list, add/edit forms, low-stock indicators, and stock-in/stock-out actions are connected to the existing local SQLite inventory bridge. A native MapLibre React Native view manager now renders saved shop pins using the existing OpenFreeMap Liberty style; current-location centering, map taps for shop creation, and offline-area downloads still need to be connected to the React Native screen.
5. Complete theme polish and loading/error/empty states.
6. Remove Compose presentation only after feature parity and regression checks.

## Safe Android setup
- Install JavaScript dependencies from the frontend directory before opening/building the Android project (npm install).
- React Native Gradle plugin resolves from frontend/node_modules/@react-native/gradle-plugin.
- Autolinking runs with frontend as its working directory; frontend/react-native.config.js points the CLI at this repository's existing app module.
- Existing Compose MainActivity deliberately remains the exported launcher. ReactNativeActivity is a separate, non-exported entry point for controlled internal testing after an Android build.
- Do not replace the Compose launcher until database, encrypted backup/restore, photos, GPS, navigation, MapLibre, and inventory behavior have parity and device regression checks pass.

## Non-negotiable regression checks
- Existing shop and product records survive upgrades and restarts.
- Backup/restore remains encrypted and works offline.
- MapLibre attribution and permitted offline map downloads remain intact.
- Shop add/edit/delete confirmation, photos, GPS, search, and navigation work.
- No build is described as verified unless Android build and relevant tests actually pass.

## Current branch
- All work is confined to feature/react-native-ui; do not merge to main unless explicitly requested.
- The React Native Android host is staged, but the old Compose launcher remains active.
- Shop CRUD, inventory CRUD/stock adjustments, last-known location, navigation, and encrypted backup/restore have native bridge methods. React Native inventory and encrypted backup UI are wired to the native bridges.
- The React Native map screen now embeds a native MapLibre view and displays saved shop pins from SQLite. The map view owns its MapView lifecycle and uses the existing OpenFreeMap Liberty style.
- Photo picker bridging, interactive map tap-to-add, current-location permission prompting/centering, and React Native offline-area downloads remain outstanding.
- Earlier GitHub Actions TypeScript checks passed. No Android Gradle build or device test has been run for this migration.


### Encrypted backup bridge
- React Native settings now expose create/restore backup flows with a password prompt and Android Storage Access Framework document picker.
- The native bridge delegates to the existing AES-GCM/PBKDF2 `BackupManager`; backup files remain user-selected and are not uploaded.
- Restore merges matching records and adds missing records using the existing SQLite restore implementation; it is not a wipe-and-replace operation.
- Android/Kotlin integration still requires a device build and runtime test before the React Native activity can replace Compose.
