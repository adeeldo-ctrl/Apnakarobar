# Android Native Bridge — staged migration

## Implemented in this phase
- ApnaKarobarModule exposes the existing on-device SQLite shop list, create, update and delete methods to React Native.
- The bridge validates shop names and coordinate ranges and serializes the existing shop fields.
- Deleting a shop also deletes its ledger transaction rows in one SQLite transaction.
- Current-location lookup uses Android location permissions and last-known provider locations.
- Navigation launches Google navigation when available and falls back to an Android geo intent.
- ApnaKarobarReactPackage is the package registration point for the future React Native host.

## Integration boundary
The current Compose MainActivity remains the launcher. This package is not registered yet because the React Native host/application bootstrap and MapLibre native view lifecycle must be integrated and tested together. No existing screen has been replaced, and the existing database schema/data remain intact.

Encrypted backup/restore continues to use the existing BackupManager; its document-picker flow is not exposed through this bridge yet. The map remains on the current native MapLibre implementation until a lifecycle-safe React Native view wrapper is added.
