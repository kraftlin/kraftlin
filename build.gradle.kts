import com.vanniktech.maven.publish.MavenPublishBaseExtension
import org.jetbrains.dokka.gradle.DokkaExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.dokka)
    alias(libs.plugins.maven.publish) apply false
    alias(libs.plugins.axion.release)
}

dependencies {
    dokka(project(":kraftlin-command-core"))
    dokka(project(":kraftlin-command-paper"))
    dokka(project(":kraftlin-command-velocity"))
    dokka(project(":kraftlin-config-core"))
    dokka(project(":kraftlin-config-paper"))
    dokka(project(":kraftlin-config-bungee"))
    dokka(project(":kraftlin-config-velocity"))
    dokka(project(":kraftlin-message-core"))
    dokka(project(":kraftlin-message-paper"))
    dokka(project(":kraftlin-message-bungee"))
    dokka(project(":kraftlin-message-velocity"))
}

allprojects {
    repositories {
        mavenCentral()
        maven("https://libraries.minecraft.net/")
        maven("https://repo.papermc.io/repository/maven-public/")
    }
}

scmVersion {
    tag {
        prefix.set("v")
    }
    versionIncrementer("incrementMinor")
}

group = "io.github.kraftlin"
version = scmVersion.version

subprojects {
    group = rootProject.group
    version = rootProject.version

    val isBom = project.name == "kraftlin-bom"

    if (!isBom) {
        apply(plugin = "org.jetbrains.kotlin.jvm")
        apply(plugin = "java-library")
        apply(plugin = "org.jetbrains.dokka")
    }
    apply(plugin = "com.vanniktech.maven.publish")

    if (!isBom) {
        extensions.configure<KotlinJvmProjectExtension> {
            explicitApi()
            jvmToolchain(21)
            // Oldest Kotlin a consumer needs, independent of the compiler that builds kraftlin.
            // Raised deliberately, when a release needs a newer language feature or stdlib API.
            coreLibrariesVersion = "2.4.0"
            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_21)
                apiVersion.set(KotlinVersion.KOTLIN_2_4)
                languageVersion.set(KotlinVersion.KOTLIN_2_4)
            }
        }

        extensions.configure<DokkaExtension> {
            dokkaSourceSets.configureEach {
                val docFile = file("docs/${project.name}.md")
                if (docFile.isFile) {
                    includes.from(docFile)
                }
            }
        }
    }

    extensions.configure<MavenPublishBaseExtension> {

        publishToMavenCentral()
        signAllPublications()

        coordinates(project.group.toString(), project.name, project.version.toString())

        pom {
            name.set(project.name)
            description.set(
                when (project.name) {
                    "kraftlin-command-core" -> "Kotlin DSL wrapper for Mojang Brigadier."
                    "kraftlin-command-paper" -> "Paper integration for Kraftlin commands."
                    "kraftlin-command-velocity" -> "Velocity integration for Kraftlin commands."
                    "kraftlin-config-core" -> "Type-safe Kotlin delegates for structured configuration."
                    "kraftlin-config-paper" -> "Paper-specific config implementation."
                    "kraftlin-config-bungee" -> "BungeeCord-specific config implementation."
                    "kraftlin-config-velocity" -> "Velocity-specific config implementation."
                    "kraftlin-message-core" -> "Kotlin DSL for building Adventure components."
                    "kraftlin-message-paper" -> "Paper-specific message helpers."
                    "kraftlin-message-bungee" -> "BungeeCord-specific message helpers."
                    "kraftlin-message-velocity" -> "Velocity message helpers (pulls in kraftlin-message-core)."
                    "kraftlin-bom" -> "Bill of Materials for Kraftlin libraries."
                    else -> "Kraftlin module: ${project.name}"
                }
            )
            inceptionYear.set("2026")
            url.set("https://kraftlin.github.io/")

            licenses {
                license {
                    name.set("Apache License, Version 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                    distribution.set("repo")
                }
            }

            developers {
                developer {
                    id.set("minoneer")
                    name.set("minoneer")
                    email.set("minoneer@gmail.com")
                    url.set("https://github.com/minoneer")
                }
            }

            scm {
                url.set("https://github.com/kraftlin/kraftlin")
                connection.set("scm:git:https://github.com/kraftlin/kraftlin.git")
                developerConnection.set("scm:git:ssh://git@github.com:kraftlin/kraftlin.git")
            }

            issueManagement {
                system.set("GitHub Issues")
                url.set("https://github.com/kraftlin/kraftlin/issues")
            }

            ciManagement {
                system.set("GitHub Actions")
                url.set("https://github.com/kraftlin/kraftlin/actions")
            }

            organization {
                name.set("kraftlin")
                url.set("https://github.com/kraftlin")
            }
        }
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}

val semverStrict = Regex("^\\d+\\.\\d+\\.\\d+$")

tasks.matching { it.name == "publishAndReleaseToMavenCentral" }.configureEach {
    doFirst {
        val v = project.version.toString()
        require(semverStrict.matches(v)) {
            "Refusing to publish a release with a non-semver version: version=$v (expected X.Y.Z)"
        }
    }
}
