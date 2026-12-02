plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

// Version derived from the SUDOKU_VERSION env var (set by CI) or git describe (local builds).
// Falls back to "0.0.0-dev" only when no tags exist.
extra["appVersion"] = System.getenv("SUDOKU_VERSION") ?: run {
    ProcessBuilder("sh", "scripts/version.sh")
        .directory(rootDir)
        .redirectErrorStream(true)
        .start()
        .inputStream.bufferedReader().readText().trim()
        .ifEmpty { "0.0.0-dev" }
}
