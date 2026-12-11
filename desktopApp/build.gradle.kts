import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(projects.shared)

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.belonozhko.notetakingapp.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.belonozhko.notetakingapp"
            packageVersion = "1.0.0"

            macOS {
                bundleID = "com.belonozhko.notetakingapp"
                iconFile.set(project.file("icons/app_icon.icns"))
            }
            windows {
                iconFile.set(project.file("icons/app_icon.ico"))
            }
            linux {
                iconFile.set(project.file("icons/app_icon.png"))
            }
        }
    }
}