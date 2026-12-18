# React Native UI Migration

## Goal
Move the Apna Karobar presentation layer from Jetpack Compose to React Native while preserving the existing Android-native data and map capabilities.

## Architecture decision
- React Native + TypeScript owns screens, navigation, design system, forms, dialogs, and interaction states.
- Existing Kotlin Room/SQLite database, encrypted backup/restore, photo storage, location permissions, and MapLibre Native remain Android-native behind typed React Native modules/views.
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
2. Implement and test typed native bridges for existing Room data, backup/restore, photos, location, and MapLibre.
3. Rebuild dashboard, shop directory/search, shop details, and add/edit flows in React Native.
4. Rebuild map and inventory screens, including map selection, markers, and navigation hand-off.
5. Add light/dark themes and polish all buttons, menus, dialogs, empty/loading/error states.
6. Remove the old Compose presentation only after feature parity and regression checks.

## Non-negotiable regression checks
- Existing shop and product records survive app upgrades and restarts.
- Backup/restore remains encrypted and works offline.
- MapLibre attribution and permitted offline map downloads remain intact.
- Shop add/edit/archive/delete confirmation, photos, GPS, search, and navigation hand-off work.
- No build is described as verified unless the Android build and relevant tests actually pass.
