package com.metrolist.desktop.utils

import java.io.File
import java.lang.management.ManagementFactory

private const val ARCHIVE_OPTION = "-XX:SharedArchiveFile="
private const val ARCHIVE_PREFIX = "appcds-"

/**
 * Each build records its own AppCDS archive of about 100 MB, named after the build, so an update would leave the
 * previous one behind. Deletes the archives of other builds beside the one this JVM uses. An archive a running JVM
 * still maps cannot be deleted on Windows and goes on a later start.
 */
internal fun deleteStaleSharedArchives(inputArguments: List<String> = ManagementFactory.getRuntimeMXBean().inputArguments) {
    val archive = inputArguments.lastOrNull { it.startsWith(ARCHIVE_OPTION) }?.removePrefix(ARCHIVE_OPTION) ?: return
    val current = File(archive)
    val build = current.name.removeSuffix(".jsa").removeSuffix("-relaunched")
    if (!build.startsWith(ARCHIVE_PREFIX)) return

    val kept = setOf("$build.jsa", "$build-relaunched.jsa")
    current.parentFile
        ?.listFiles { file -> file.name.startsWith(ARCHIVE_PREFIX) && file.name.endsWith(".jsa") && file.name !in kept }
        ?.forEach { it.delete() }
}
