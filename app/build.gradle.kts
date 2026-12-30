import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.nitigeeta.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.nitigeeta.app"
        minSdk = 31
        targetSdk = 34
        versionCode = 2
        versionName = "1.0.1"
    }

    // Release signing comes from the environment, so no key is ever stored in the repository
    val keystorePath = System.getenv("NITI_KEYSTORE_FILE")
    if (!keystorePath.isNullOrBlank()) {
        signingConfigs {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("NITI_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NITI_KEY_ALIAS")
                keyPassword = System.getenv("NITI_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.webkit:webkit:1.11.0")
}

/** Merges index.html, quotes.json, backdrops.json and photos/ into one offline page. */
abstract class BuildWebPage : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val webDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun build() {
        val web = webDir.get().asFile
        val quotes = readList(web.resolve("quotes.json"), listOf("id", "text", "source", "ref", "theme"))
        val photos = readList(web.resolve("backdrops.json"), listOf("id", "name", "file")).map {
            val bytes = web.resolve("photos/${it["file"]}").readBytes()
            mapOf(
                "id" to it["id"],
                "name" to it["name"],
                "src" to "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(bytes)
            )
        }
        var html = web.resolve("index.html").readText()
        html = fill(html, "/*__QUOTES__*/[]", quotes)
        html = fill(html, "/*__PHOTOS__*/[]", photos)
        outputDir.get().asFile.resolve("index.html").writeText(html)
    }

    private fun readList(file: File, fields: List<String>): List<Map<*, *>> {
        val items = (JsonSlurper().parse(file, "UTF-8") as List<*>).map { it as Map<*, *> }
        items.forEach { item ->
            fields.forEach { check(!(item[it] as? String).isNullOrBlank()) { "${file.name}: missing '$it' in $item" } }
        }
        val repeated = items.groupBy { it["id"] }.filterValues { it.size > 1 }.keys
        check(repeated.isEmpty()) { "${file.name}: duplicate ids $repeated" }
        return items
    }

    private fun fill(html: String, marker: String, data: Any): String {
        check(html.split(marker).size == 2) { "index.html must contain $marker exactly once" }
        // Escape "<" so no value can close the script tag
        return html.replace(marker, JsonOutput.toJson(data).replace("<", "\\u003c"))
    }
}

val buildWebPage = tasks.register<BuildWebPage>("buildWebPage") {
    webDir.set(layout.projectDirectory.dir("src/main/web"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(buildWebPage, BuildWebPage::outputDir)
    }
}
