plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.ktor) apply false
    alias(libs.plugins.kotlinSerialization) apply false
}
val releaseTag = Regex("""v(\d+\.\d+\.\d+)-(\d+)-g[0-9a-f]+""")

val gitVersion = providers.exec {
    commandLine("git", "describe", "--tags", "--long", "--match", "v[0-9]*.[0-9]*.[0-9]*")
    isIgnoreExitValue = true
}.standardOutput.asText.map { output ->
    releaseTag.matchEntire(output.trim())?.destructured?.let { (version, commits) ->
        if (commits == "0") version else "$version-dev.$commits"
    }
}

version = providers.gradleProperty("xo.version").orElse(gitVersion).getOrElse("0.0.0-dev")
