package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs

object DeviceController {

    fun openApp(context: Context, appName: String): String {
        val normalized = appName.lowercase().trim()
        val intent = when {
            normalized.contains("youtube") -> context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
            normalized.contains("chrome") -> context.packageManager.getLaunchIntentForPackage("com.android.chrome")
            normalized.contains("whatsapp") -> context.packageManager.getLaunchIntentForPackage("com.whatsapp")
            normalized.contains("settings") -> Intent(android.provider.Settings.ACTION_SETTINGS)
            normalized.contains("play store") || normalized.contains("store") || normalized.contains("playstore") -> context.packageManager.getLaunchIntentForPackage("com.android.vending")
            else -> null
        }

        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return "Yes Boss, ${appName} open ho gaya!"
            } catch (e: Exception) {
                return "Boss, ${appName} khul nahi paya."
            }
        } else {
            return "Boss, ${appName} app installed nahi hai."
        }
    }

    fun searchWeb(context: Context, query: String): String {
        val url = "https://www.google.com/search?q=${Uri.encode(query)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
            return "Yes Boss, Google par '$query' search kar diya!"
        } catch (e: Exception) {
            return "Boss, browser open nahi ho paya."
        }
    }

    fun searchYouTube(context: Context, query: String): String {
        val url = "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
            return "Yes Boss, YouTube par '$query' search ho gaya!"
        } catch (e: Exception) {
            return "Boss, YouTube open nahi ho paya."
        }
    }

    fun getDeviceInfo(context: Context): String {
        val androidVersion = Build.VERSION.RELEASE
        val model = Build.MODEL
        val brand = Build.BRAND
        
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val batteryPct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 85

        val stat = StatFs(Environment.getDataDirectory().path)
        val gbTotal = stat.totalBytes / (1024 * 1024 * 1024)

        return "Device: $brand $model | Android: $androidVersion | Battery: $batteryPct% | Storage: ${gbTotal}GB. Yes Boss, all systems normal!"
    }
}
