plugins {
    id("com.android.application") version "9.5.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.20"
    id("com.google.devtools.ksp") version "2.3.14"
}

val githubReleaseRepository = providers.gradleProperty("irlGithubRepository").orElse("")
val githubRepo = githubReleaseRepository.get().trim()
require(githubRepo.isEmpty() || githubRepo.matches(Regex("[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9_.-]+")) &&
    githubRepo.substringAfter('/') !in setOf(".", "..")) {
    "Set irlGithubRepository to the GitHub repository in owner/repo format."
}
val githubReleaseUrl = if (githubRepo.isEmpty()) "" else "https://github.com/$githubRepo/releases/latest"
val optimizedCreator = providers.gradleProperty("irlOptimizedCreator").map(String::toBooleanStrict).orElse(false)

abstract class PackageMascotCatalogue : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val manifest: RegularFileProperty

    @get:OutputDirectory
    abstract val assets: DirectoryProperty

    @TaskAction
    fun packageCatalogue() {
        val destination = assets.file("mascot/dialogue.json").get().asFile
        destination.parentFile.mkdirs()
        manifest.get().asFile.copyTo(destination, overwrite = true)
    }
}

androidComponents.onVariants { variant ->
    val catalogue = tasks.register<PackageMascotCatalogue>("package${variant.name.replaceFirstChar { it.uppercaseChar() }}MascotCatalogue") {
        manifest.set(rootProject.layout.projectDirectory.file("tools/mascot/dialogue.json"))
    }
    variant.sources.assets?.addGeneratedSourceDirectory(catalogue, PackageMascotCatalogue::assets)
}

android {
    androidResources.noCompress += "flac"
    namespace = "com.irl.app"
    compileSdk = 37
    sourceSets.getByName("androidTest").assets.srcDir("schemas")

    defaultConfig {
        applicationId = "com.irl.app"
        minSdk = 29
        targetSdk = 37
        versionCode = 9
        versionName = "1"
        buildConfigField("String", "GITHUB_RELEASE_URL", "\"$githubReleaseUrl\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        debug {
            if (optimizedCreator.get()) {
                isDebuggable = false
                isMinifyEnabled = true
                isShrinkResources = true
                proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
                testProguardFiles("creator-test-r8.pro")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

ksp {
    arg("room.schemaLocation", layout.projectDirectory.dir("schemas").asFile.path)
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.03.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.navigation:navigation-compose:2.9.7")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.2.1")
    implementation("androidx.work:work-runtime-ktx:2.11.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.room:room-testing:2.8.5")
    androidTestImplementation("androidx.work:work-testing:2.11.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
