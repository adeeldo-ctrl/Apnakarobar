// Shared Android SDK values for React Native native modules.
extra["compileSdkVersion"] = 35
extra["minSdkVersion"] = 26
extra["targetSdkVersion"] = 35
// react-native-svg resolves React Native relative to the repository root.
extra["REACT_NATIVE_NODE_MODULES_DIR"] = file("frontend/node_modules/react-native").absolutePath

plugins {
    id("com.android.application") version "8.10.1" apply false
    id("org.jetbrains.kotlin.android") version "2.2.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
    id("com.facebook.react") version "0.81.5" apply false
}
