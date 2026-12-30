import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.1.20"
    id("org.jetbrains.intellij.platform") version "2.5.0"
}

group = "com.kikimanjaro.markdowntable"
version = "1.0.0"

repositories {
    mavenCentral()
    intellijPlatform { defaultRepositories() }
}

dependencies {
    intellijPlatform {
        create("IC", "2024.2")
        bundledPlugin("com.intellij.java")
    }
    testImplementation(kotlin("test-junit5"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}

kotlin { jvmToolchain(21) }

intellijPlatform {
    pluginConfiguration {
        name = "Markdown Table Editor — Beautiful"
        version = project.version.toString()
        description = """
            Beautiful visual editor for Markdown tables. Edit tables like a spreadsheet — not like ASCII art.<br/>
            Features: visual grid editor • add/remove rows & columns • alignment per column • auto-format & normalize • create table from selection • keyboard-friendly.<br/>
            Detects any GFM table under your caret and opens a gorgeous editor. Formatting preserves your document, only the table is rewritten — cleanly aligned and padded.
        """.trimIndent()
        ideaVersion { sinceBuild = "242"; untilBuild = provider { null } }
        changeNotes = """
            <h3>1.0.0</h3>
            <ul>
                <li>Initial release — beautiful Markdown table editor</li>
                <li>Visual grid editor (add/remove/move rows & columns, sort, duplicate)</li>
                <li>Per-column alignment: left / center / right with live preview</li>
                <li>Auto-format: normalize, pad and align pipes — one shortcut</li>
                <li>Insert new table with configurable size</li>
                <li>Smart detection: caret inside any GFM table</li>
                <li>Beautiful UI: striped rows, header styling, inline alignment toggles</li>
            </ul>
        """.trimIndent()
    }
    publishing { token = providers.environmentVariable("PUBLISH_TOKEN") }
    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }
    pluginVerification { ides { create("IC", "2024.2") } }
}

tasks {
    test { useJUnitPlatform() }
    withType<JavaCompile> { sourceCompatibility = "21"; targetCompatibility = "21" }
    withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
        compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
    patchPluginXml { sinceBuild.set("242"); untilBuild.set(provider { null }) }
    signPlugin {
        certificateChainFile.set(file("chain.crt"))
        privateKeyFile.set(file("private.pem"))
        password.set(System.getenv("PRIVATE_KEY_PASSWORD"))
    }
    publishPlugin { token.set(System.getenv("PUBLISH_TOKEN")); channels.set(listOf("default")) }
}
