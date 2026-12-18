# React Native UI Migration

## Goal
Move the Apna Karobar presentation layer from Jetpack Compose to React Native while preserving the existing Android-native data and map capabilities.

## Architecture decision
- React Native + TypeScript owns screens, navigation, design system, forms, dialogs, and interaction states.
- Existing Kotlin SQLiteOpenHelper database, encrypted backup/restore, photo storage, location permissions, and MapLibre Native remain Android-native behind typed React Native modules/views.
- No business records are uploaded. Offline-first behavior remains a product invariant.
- MapLibre remains native initially; the React Native map screen hosts the native MapLibre view so map attribution, offline tile policy, and existing map behavior are not lost.

## UI design system
- Consistent spacing, typography, colors, elevation, corner radii, and touch targets.
- Reusable primary, secondary, icon, destructive, and loading buttons.
- Accessible pressed/disabled/loading states and subtle transitions; avoid excessive motion.
- Light and dark themes.
- Responsive layouts for compact Android phones and larger screens.
- Urdu/English-ready labels and PKR formatting.

## Migration sequence
1. Establish React Native Android build and TypeScript app shell on a dedicated branch.
2. Implement and test typed native bridges for existing SQLite data, backup/restore, photos, location, and MapLibre.
3. Rebuild dashboard, shop directory/search, shop details, and add/edit flows in React Native. (UI scaffold is committed; detail/edit/delete UI and the SQLite shop CRUD bridge are in place, pending host registration and Android verification.)
4. Rebuild map and inventory screens, including map selection, markers, and navigation hand-off. (Not started; current React Native map tab is still a placeholder and Compose remains active.)
5. Add light/dark themes and polish all buttons, menus, dialogs, empty/loading/error states.
6. Remove the old Compose presentation only after feature parity and regression checks.

## Non-negotiable regression checks
- Existing shop and product records survive app upgrades and restarts.
- Backup/restore remains encrypted and works offline.
- MapLibre attribution and permitted offline map downloads remain intact.
- Shop add/edit/archive/delete confirmation, photos, GPS, search, and navigation hand-off work.
- No build is described as verified unless the Android build and relevant tests actually pass.

## Current branch status (2026-12-18)
- Working branch: `feature/react-native-ui` only; do not merge to `main` unless explicitly requested.
- React Native TypeScript dashboard, shop list/search, summary cards, add-shop sheet, shop details, edit and delete actions are scaffolded.
- A local SVG icon set avoids the React 18-only peer dependency of the earlier icon package.
- Android React Native runtime dependency and a Kotlin package exposing shop CRUD, last-known location, and navigation intents have been added. The package is not registered because the React Native host is not yet the launcher.
- Existing shop photos are preserved by the update bridge; deleting a shop deletes its ledger rows transactionally.
- GitHub Actions TypeScript validation passed for commit `1ed63b7`; a newer validation run is in progress. Android APK build and device testing have not been performed for this migration.
- Encrypted backup/restore bridge, MapLibre React Native view/lifecycle, inventory bridge, and launcher cutover remain outstanding.
