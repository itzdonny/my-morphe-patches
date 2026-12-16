package app.template.patches.timelimit

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch

// Starts our code when the app opens, without touching YouTube's own code.
private val manifestPatch = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { doc ->
            val provider = doc.createElement("provider")
            provider.setAttribute("android:name", "app.template.extension.TimeLimit")
            provider.setAttribute("android:authorities", "daniel.youtube.timelimit")
            provider.setAttribute("android:exported", "false")
            doc.getElementsByTagName("application").item(0).appendChild(provider)
        }
    }
}

@Suppress("unused")
val timeLimitPatch = bytecodePatch(
    name = "Daily time limit",
    description = "Stops playback after a daily amount of watching.",
    default = true
) {
    compatibleWith(
        Compatibility(
            name = "YouTube",
            packageName = "com.google.android.youtube",
            apkFileType = ApkFileType.APK,
            appIconColor = 0xFF0033,
            targets = listOf(AppTarget(version = null, isExperimental = true))
        )
    )
    dependsOn(manifestPatch)
    extendWith("extensions/extension.mpe")
}
