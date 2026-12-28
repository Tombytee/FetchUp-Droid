package com.tombytee.fetchup.domain

import android.os.Build
import com.tombytee.fetchup.domain.model.DeviceInfo

object DeviceInfoProvider {
    fun getDeviceInfo(): DeviceInfo {
        val abis = Build.SUPPORTED_ABIS?.toList()?.filter { it.isNotBlank() }.orEmpty()
        return DeviceInfo(
            model = Build.MODEL.orEmpty().ifBlank { "Android Device" },
            manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
            androidVersion = Build.VERSION.RELEASE.orEmpty().ifBlank { "Unknown" },
            sdkInt = Build.VERSION.SDK_INT,
            supportedAbis = abis.ifEmpty { listOf("arm64-v8a") }
        )
    }
}
