package tech.and2long.productpulse.sdk

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

internal object DeviceContext {
    fun commonFields(context: Context): Map<String, String> = buildMap {
        putNonBlank("manufacturer", Build.MANUFACTURER)
        putNonBlank("brand", Build.BRAND)
        putNonBlank("model", Build.MODEL)
        putNonBlank("os_version", Build.VERSION.RELEASE)
        putNonBlank("app_version", appVersion(context.applicationContext))
    }

    private fun appVersion(context: Context): String? = runCatching {
        val packageManager = context.packageManager
        val packageName = context.packageName
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
        packageInfo.versionName
    }.getOrNull()

    private fun MutableMap<String, String>.putNonBlank(key: String, value: String?) {
        val trimmed = value?.trim()
        if (!trimmed.isNullOrEmpty()) {
            put(key, trimmed)
        }
    }
}
