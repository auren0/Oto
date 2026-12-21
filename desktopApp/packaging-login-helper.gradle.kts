import org.gradle.internal.os.OperatingSystem

// Builds metro-wv2-helper.exe (the Windows WebView2 login helper) so release packages always contain it.
// The .NET SDK is only a build tool here; the helper itself is self-contained and the .exe is never committed.
run {
    val helperProjectDir = rootProject.layout.projectDirectory.dir("metro-wv2-helper")
    val helperOutputDir = layout.projectDirectory.dir("src/desktopMain/resources/windows")
    val helperExe = helperOutputDir.file("metro-wv2-helper.exe")
    val isWindowsHost = OperatingSystem.current().isWindows

    val buildWindowsLoginHelper =
        tasks.register<Exec>("buildWindowsLoginHelper") {
            group = "build"
            description = "Publishes metro-wv2-helper.exe into desktopApp resources (Windows only, requires the .NET SDK)."
            onlyIf { isWindowsHost }

            inputs
                .files(
                    project.fileTree(helperProjectDir) {
                        include("*.csproj", "*.cs", "global.json", "**/*.cs", "**/*.resx")
                        exclude("bin/**", "obj/**", "tests/**")
                    },
                ).withPropertyName("helperSources")
                .withPathSensitivity(PathSensitivity.RELATIVE)
            outputs.file(helperExe).withPropertyName("helperExe")

            workingDir = helperProjectDir.asFile
            commandLine(
                "dotnet",
                "publish",
                "metro-wv2-helper.csproj",
                "-c",
                "Release",
                "-r",
                "win-x64",
                "--self-contained",
                "true",
                "--output",
                helperOutputDir.asFile.absolutePath,
                "/p:PublishSingleFile=true",
                "/p:IncludeNativeLibrariesForSelfExtract=true",
                "/p:DebugType=None",
                "/p:DebugSymbols=false",
                "/p:PublishReadyToRun=true",
            )

            doFirst {
                val dotnetAvailable =
                    runCatching {
                        ProcessBuilder("dotnet", "--version").redirectErrorStream(true).start().let { process ->
                            process.inputStream.readBytes()
                            process.waitFor() == 0
                        }
                    }.getOrDefault(false)
                if (!dotnetAvailable) {
                    throw GradleException(
                        "The .NET SDK ('dotnet') was not found. It is required to build metro-wv2-helper.exe, " +
                            "without which sign-in does not work in the packaged Windows app. " +
                            "Install the SDK from global.json (metro-wv2-helper/global.json) and retry.",
                    )
                }
            }
            doLast {
                if (!helperExe.asFile.isFile) {
                    throw GradleException("dotnet publish finished but ${helperExe.asFile.absolutePath} was not produced.")
                }
            }
        }

    // Release packages must ship the helper; development runs only get a warning when it is missing.
    tasks
        .matching { it.name == "createReleaseDistributable" || it.name.startsWith("packageRelease") }
        .configureEach { dependsOn(buildWindowsLoginHelper) }
    tasks.matching { it.name == "generateSidecarChecksums" || it.name == "syncExternalResources" }.configureEach {
        mustRunAfter(buildWindowsLoginHelper)
    }
    if (isWindowsHost) {
        tasks.matching { it.name == "run" }.configureEach {
            doFirst {
                if (!helperExe.asFile.isFile) {
                    logger.warn(
                        "WARNING: ${helperExe.asFile.name} is missing, so sign-in will not work. " +
                            "Run :desktopApp:buildWindowsLoginHelper (needs the .NET SDK) or metro-wv2-helper\\build_helper.bat.",
                    )
                }
            }
        }
    }
}
