package app.hearth.home

import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build

// Hearth runs on Android 12 and newer. Android 13 added a second form of these PackageManager calls and deprecated the
// first; these pick the form the device has, so the rest of Hearth needs no version checks for them.

/** The package's info. Throws when the package is not installed, like PackageManager.getPackageInfo. */
fun PackageManager.packageInfoOf(pkg: String): PackageInfo =
    if (Build.VERSION.SDK_INT >= 33) {
        getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        getPackageInfo(pkg, 0)
    }

/** Every activity that can handle [intent]. */
fun PackageManager.activitiesFor(intent: Intent, flags: Int = 0): List<ResolveInfo> =
    if (Build.VERSION.SDK_INT >= 33) {
        queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
    } else {
        @Suppress("DEPRECATION")
        queryIntentActivities(intent, flags)
    }

/** The activity Android would pick for [intent], or null. */
fun PackageManager.activityFor(intent: Intent, flags: Int = 0): ResolveInfo? =
    if (Build.VERSION.SDK_INT >= 33) {
        resolveActivity(intent, PackageManager.ResolveInfoFlags.of(flags.toLong()))
    } else {
        @Suppress("DEPRECATION")
        resolveActivity(intent, flags)
    }
