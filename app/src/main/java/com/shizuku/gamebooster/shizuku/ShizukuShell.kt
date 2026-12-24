package com.shizuku.gamebooster.shizuku

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

object ShizukuShell {

    fun isShizukuAvailable(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            false
        }
    }

    fun hasPermission(): Boolean {
        return if (isShizukuAvailable()) {
            if (Shizuku.isPreV11()) false
            else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } else {
            false
        }
    }

    fun requestPermission(requestCode: Int = 1001) {
        if (isShizukuAvailable() && !hasPermission()) {
            Shizuku.requestPermission(requestCode)
        }
    }

    fun runCommand(command: String): String {
        if (!hasPermission()) return "Error: Izin Shizuku belum diberikan."
        val output = StringBuilder()
        try {
            val process = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                output.append(line).append("\n")
            }
            process.waitFor()
        } catch (e: Exception) {
            return "Error: ${e.message}"
        }
        return output.toString().trim()
    }

    // Perintah Optimasi Nyata
    fun setGameModePerformance(packageName: String): String =
        runCommand("cmd game mode performance $packageName")

    fun setRefreshRate(hz: Int): String {
        val rate = "${hz}.0"
        return runCommand("settings put system peak_refresh_rate $rate && settings put system min_refresh_rate $rate")
    }

    fun disableAnimations(): String =
        runCommand("settings put global window_animation_scale 0 && settings put global transition_animation_scale 0 && settings put global animator_duration_scale 0")

    fun resetAnimations(): String =
        runCommand("settings put global window_animation_scale 1 && settings put global transition_animation_scale 1 && settings put global animator_duration_scale 1")

    fun setResolution(width: Int, height: Int): String =
        runCommand("wm size ${width}x${height}")

    fun resetResolution(): String =
        runCommand("wm size reset")

    fun forceStopApp(packageName: String): String =
        runCommand("am force-stop $packageName")
}
