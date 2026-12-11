package com.uzairansar.hermesgo.ui.settings

object HermesGoAppLinks {
    const val PRIVACY_POLICY_URL = "https://www.uzairansar.com/hermes-go/privacy"
    const val SUPPORT_URL = "https://www.uzairansar.com/hermes-go"
}

data class AndroidAppInfo(
    val version: String,
    val build: String,
)

fun displayAppVersion(versionName: String?): String =
    versionName?.trim()?.takeIf { it.isNotBlank() } ?: "Unknown"

fun displayAppBuild(versionCode: Long?): String =
    versionCode?.takeIf { it >= 0 }?.toString() ?: "Unknown"
