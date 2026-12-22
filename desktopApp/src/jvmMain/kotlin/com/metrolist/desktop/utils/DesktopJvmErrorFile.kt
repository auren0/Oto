package com.metrolist.desktop.utils

import com.metrolist.shared.utils.XdgUtils
import java.io.File
import java.lang.management.ManagementFactory
import kotlin.system.exitProcess

internal fun configureDesktopJvmErrorFile() {
    if (System.getProperty("jpackage.app-path").isNullOrBlank() && System.getenv("APPIMAGE").isNullOrBlank()) return
    runCatching {
        val directory = File(XdgUtils.getXdgStateHome(), "symphon/logs")
        check(directory.isDirectory || directory.mkdirs()) { "Cannot create JVM crash log directory: $directory" }
        val pattern = jvmErrorFilePattern(directory)
        val arguments = ManagementFactory.getRuntimeMXBean().inputArguments
        val configured = arguments.lastOrNull { it.startsWith("-XX:ErrorFile=") }
        if (configured?.substringAfter('=')?.let { File(it).path } == pattern) return

        ProcessBuilder(desktopRestartCommand())
            .withJvmErrorFile(directory)
            .withOwnSharedArchive(arguments)
            .prepareDesktopRelaunch(resetWaylandFallback = false)
            .inheritIO()
            .start()
        exitProcess(0)
    }.onFailure { System.err.println("Unable to configure JVM crash log: ${it.message}") }
}

internal fun jvmErrorFilePattern(directory: File): String = directory.absolutePath.replace("%", "%%") + File.separator + "hs_err_pid%p.log"

internal fun ProcessBuilder.withJvmErrorFile(directory: File): ProcessBuilder =
    withJavaOption("-XX:ErrorFile=${jvmErrorFilePattern(directory)}")

/**
 * The exiting launcher process writes the AppCDS archive with only the few classes it loaded. The relaunched app
 * needs a file of its own, or it adopts that archive and every start loads the app classes from the jars.
 */
private fun ProcessBuilder.withOwnSharedArchive(arguments: List<String>): ProcessBuilder {
    val archive = arguments.lastOrNull { it.startsWith("-XX:SharedArchiveFile=") } ?: return this
    return withJavaOption(archive.removeSuffix(".jsa") + "-relaunched.jsa")
}

private fun ProcessBuilder.withJavaOption(option: String): ProcessBuilder =
    apply {
        val quotedOption = "\"${option.replace("\"", "\"'\"'\"")}\""
        environment()["_JAVA_OPTIONS"] = listOfNotNull(environment()["_JAVA_OPTIONS"], quotedOption).joinToString(" ")
    }
