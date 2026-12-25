package com.queuezero.app.data.remote

import android.os.Build

/**
 * Backend address on the development PC.
 * The emulator reaches the PC at 10.0.2.2. A real phone uses its own localhost, which the command
 * "adb reverse tcp:8081 tcp:8081" forwards to the PC through the USB cable.
 */
object ApiConfig {
    val BASE_URL: String = baseUrl(Build.HARDWARE)

    /** "ranchu" and "goldfish" are the names of the Android emulator's virtual hardware. */
    internal fun baseUrl(hardware: String?): String =
        if (hardware == "ranchu" || hardware == "goldfish") {
            "http://10.0.2.2:8081/"
        } else {
            "http://localhost:8081/"
        }
}
