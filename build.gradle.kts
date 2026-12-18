// Top-level build file.
// AGP 9.x ships with built-in Kotlin (KGP 2.2.10), so we no longer apply the
// standalone `org.jetbrains.kotlin.android` plugin. The Compose compiler plugin
// is still applied per-module and must align with the bundled Kotlin version.
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
    id("com.google.devtools.ksp") version "2.3.15" apply false
}
