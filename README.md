# Apna Karobar

An Android-first, offline-first shop and sales map for independent sellers.

## Product principles
- Each seller uses their own device and keeps customer/business records locally.
- No customer data is uploaded to a cloud service.
- Map tiles are provided by OpenStreetMap-based services through MapLibre; map downloads are separate from business data.
- Shop locations can be saved first and completed later.
- Encrypted, user-controlled backup files can be transferred to another phone and restored.

## Technology
- Kotlin + Jetpack Compose
- MapLibre Native Android
- Room/SQLite local persistence
- Android Storage Access Framework for backup export/import
- Android Keystore-backed encryption

## Build
Open this repository in Android Studio (Hedgehog or newer) and run the `app` configuration.
A GitHub Actions workflow is included to assemble a debug APK.

## Map attribution and tile policy
Map data attribution must remain visible in the app. Offline map downloads must use a tile/style provider whose terms explicitly permit offline downloads. Do not bulk-download from the public OpenStreetMap standard tile server.
