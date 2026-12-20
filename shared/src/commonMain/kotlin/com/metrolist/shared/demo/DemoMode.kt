package com.metrolist.shared.demo

/**
 * Switch for the design preview of other streaming services. Off unless the host app turns it on at startup:
 * Android does so for debuggable builds, desktop only when launched through the Gradle `run` task.
 */
object DemoMode {
    @Volatile
    var enabled: Boolean = false
}

/** True only in preview builds, so every demo-only branch is skipped in release. */
val DEMO_SERVICES: Boolean get() = DemoMode.enabled
