package com.metrolist.desktop.utils

import com.metrolist.shared.utils.OsUtil
import com.sun.jna.WString
import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.COM.COMUtils
import com.sun.jna.platform.win32.Shell32
import com.sun.jna.platform.win32.WinReg
import dev.nucleusframework.core.runtime.NucleusApp
import java.io.File

internal object WindowsAppIdentity {
    // A Gradle run must not share the installed app's ID: Windows would give its taskbar button the icon of the
    // installed app's Start menu shortcut.
    internal val appId: String
        get() = NucleusApp.aumid + if (isDevelopmentRun) ".Dev" else ""

    private val isDevelopmentRun: Boolean
        get() {
            if (System.getProperty("jpackage.app-path") != null) return false
            val command =
                ProcessHandle
                    .current()
                    .info()
                    .command()
                    .orElse(null) ?: return false
            return File(command).name.lowercase() in setOf("java.exe", "javaw.exe")
        }

    fun setProcessIdentity() {
        if (!OsUtil.isWindows) return
        runCatching {
            COMUtils.checkRC(Shell32.INSTANCE.SetCurrentProcessExplicitAppUserModelID(WString(appId)))
        }.onFailure { AppLogger.warning("WindowsAppIdentity", "Unable to set Windows process identity", it) }
    }

    fun register(displayName: String) {
        if (!OsUtil.isWindows) return
        runCatching {
            val resources = System.getProperty("compose.application.resources.dir")?.let(::File) ?: return@runCatching
            val icon = resolveWindowsIdentityIcon(resources) ?: error("Packaged Windows identity icon is missing")
            val key = "Software\\Classes\\AppUserModelId\\$appId"
            Advapi32Util.registryCreateKey(WinReg.HKEY_CURRENT_USER, key)
            Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, key, "DisplayName", displayName)
            Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, key, "IconUri", icon.absolutePath)
        }.onFailure { AppLogger.warning("WindowsAppIdentity", "Unable to register Windows app identity", it) }
        runCatching { WindowsShortcutIdentity.apply(appId) }
            .onFailure { AppLogger.warning("WindowsAppIdentity", "Unable to identify the Windows shortcuts", it) }
        runCatching {
            // Native images have no jpackage launcher property; their own executable is the launcher.
            val launcher =
                System.getProperty("jpackage.app-path") ?: ProcessHandle
                    .current()
                    .info()
                    .command()
                    .orElse(null)
            registerWindowsUriHandler(launcher?.let(::File), displayName) { key, name, value ->
                Advapi32Util.registryCreateKey(WinReg.HKEY_CURRENT_USER, key)
                Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, key, name, value)
            }
        }.onFailure { AppLogger.warning("WindowsAppIdentity", "Unable to register Windows URI handler", it) }
    }
}

internal fun resolveWindowsIdentityIcon(resources: File): File? =
    sequenceOf(File(resources, "windows/logo.png"), File(resources, "logo.png")).firstOrNull(File::isFile)

internal fun registerWindowsUriHandler(
    launcher: File?,
    displayName: String,
    scheme: String = "metrolist",
    writeString: (key: String, name: String, value: String) -> Unit,
): Boolean {
    if (launcher == null || !launcher.isAbsolute || !launcher.isFile || !launcher.extension.equals("exe", ignoreCase = true) ||
        launcher.name.lowercase() in setOf("java.exe", "javaw.exe")
    ) {
        return false
    }
    val key = "Software\\Classes\\$scheme"
    writeString(key, "", displayName)
    writeString(key, "URL Protocol", "")
    writeString("$key\\DefaultIcon", "", "\"${launcher.absolutePath}\",0")
    writeString("$key\\shell\\open\\command", "", "\"${launcher.absolutePath}\" \"%1\"")
    return true
}
