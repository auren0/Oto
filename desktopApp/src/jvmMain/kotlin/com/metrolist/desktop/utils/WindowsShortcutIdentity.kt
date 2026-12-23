package com.metrolist.desktop.utils

import com.sun.jna.Function
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.WString
import com.sun.jna.platform.win32.COM.COMUtils
import com.sun.jna.platform.win32.Guid
import com.sun.jna.platform.win32.KnownFolders
import com.sun.jna.platform.win32.Ole32
import com.sun.jna.platform.win32.Shell32Util
import com.sun.jna.platform.win32.W32Errors
import com.sun.jna.platform.win32.WinNT.HRESULT
import com.sun.jna.ptr.PointerByReference
import java.io.File

/**
 * jpackage creates shortcuts without an AppUserModelID, so a pin made from one does not group with the running
 * window, which declares its own ID. This writes the ID into the installed shortcuts that start this executable.
 */
internal object WindowsShortcutIdentity {
    private const val DEFAULT = 0
    private const val READ_WRITE = 2
    private const val GET_VALUE = 5
    private const val SET_VALUE = 6
    private const val COMMIT = 7
    private const val RELEASE = 2
    private const val VT_LPWSTR: Short = 31
    private const val PROPVARIANT_SIZE = 24L
    private const val PROPERTY_STORE = "{886D8EEB-8CF2-4446-8D02-CDBA1DBDCF99}"
    private const val APP_ID_FORMAT = "{9F4C2855-9F79-4B39-A8D0-E1D42DE1D5F3}"
    private const val APP_ID_PROPERTY = 5
    private const val LINK_FORMAT = "{B9B4B3FC-2B51-4A42-B5D8-324146AFCF25}"
    private const val LINK_TARGET_PROPERTY = 2
    private const val SHORTCUT = "Oto.lnk"

    fun apply(appId: String) {
        // Only an installed or unpacked build has a launcher of its own.
        val launcher = System.getProperty("jpackage.app-path")?.let(::File) ?: return
        val shortcuts =
            listOfNotNull(
                runCatching { File(Shell32Util.getKnownFolderPath(KnownFolders.FOLDERID_Programs), "Oto/$SHORTCUT") }.getOrNull(),
                runCatching { File(Shell32Util.getKnownFolderPath(KnownFolders.FOLDERID_Desktop), SHORTCUT) }.getOrNull(),
            ).filter(File::isFile)
        if (shortcuts.isEmpty()) return
        val initialized = Ole32.INSTANCE.CoInitializeEx(Pointer.NULL, Ole32.COINIT_APARTMENTTHREADED)
        try {
            shortcuts.forEach { shortcut ->
                runCatching { ensure(shortcut, launcher, appId) }
                    .onFailure { AppLogger.warning("WindowsShortcutIdentity", "Unable to update ${shortcut.name}", it) }
            }
        } finally {
            if (W32Errors.SUCCEEDED(initialized)) Ole32.INSTANCE.CoUninitialize()
        }
    }

    /** True when [shortcut] starts [launcher] and now carries [appId]. */
    fun ensure(
        shortcut: File,
        launcher: File,
        appId: String,
    ): Boolean {
        val idKey = key(APP_ID_FORMAT, APP_ID_PROPERTY)
        // The computed target is only in the default store; the writable one holds what the file itself stores.
        val (target, current) =
            withStore(shortcut, DEFAULT) { it.read(key(LINK_FORMAT, LINK_TARGET_PROPERTY)) to it.read(idKey) }
        if (target == null || !File(target).absolutePath.equals(launcher.absolutePath, ignoreCase = true)) return false
        if (current == appId) return true
        val text = Memory((appId.length + 1L) * Native.WCHAR_SIZE).apply { setWideString(0, appId) }
        val value =
            Memory(PROPVARIANT_SIZE).apply {
                clear()
                setShort(0, VT_LPWSTR)
                setPointer(8, text)
            }
        withStore(shortcut, READ_WRITE) { store ->
            requireSuccess(store.call(SET_VALUE, idKey, value))
            requireSuccess(store.call(COMMIT))
        }
        return true
    }

    private fun <T> withStore(
        shortcut: File,
        flags: Int,
        block: (Pointer) -> T,
    ): T {
        val result = PointerByReference()
        requireSuccess(
            function("shell32", "SHGetPropertyStoreFromParsingName")
                .invokeInt(arrayOf(WString(shortcut.absolutePath), Pointer.NULL, flags, Guid.GUID.fromString(PROPERTY_STORE), result)),
        )
        return try {
            block(result.value)
        } finally {
            result.value.call(RELEASE)
        }
    }

    private fun Pointer.read(key: Memory): String? {
        val value = Memory(PROPVARIANT_SIZE).apply { clear() }
        requireSuccess(call(GET_VALUE, key, value))
        return try {
            if (value.getShort(0) == VT_LPWSTR) value.getPointer(8).getWideString(0) else null
        } finally {
            function("ole32", "PropVariantClear").invokeInt(arrayOf(value))
        }
    }

    private fun key(
        format: String,
        property: Int,
    ): Memory {
        val guid = Guid.GUID.fromString(format).apply { write() }
        return Memory(20).apply {
            write(0, guid.pointer.getByteArray(0, 16), 0, 16)
            setInt(16, property)
        }
    }

    private fun Pointer.call(
        method: Int,
        vararg arguments: Any,
    ): Int =
        Function
            .getFunction(getPointer(0).getPointer(method.toLong() * Native.POINTER_SIZE), Function.ALT_CONVENTION)
            .invokeInt(arrayOf<Any>(this, *arguments))

    private fun function(
        library: String,
        name: String,
    ): Function = Function.getFunction(library, name, Function.ALT_CONVENTION)

    private fun requireSuccess(result: Int) {
        COMUtils.checkRC(HRESULT(result))
    }
}
