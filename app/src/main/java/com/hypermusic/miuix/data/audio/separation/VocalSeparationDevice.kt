package com.hypermusic.miuix.data.audio.separation

import android.os.Build

internal enum class VocalSeparationSupport {
    Unsupported,
    ConfirmationRequired,
    Recommended,
}

internal object VocalSeparationDevice {
    private val snapdragonModel = Regex("SM[0-9]{4}(?![0-9])", RegexOption.IGNORE_CASE)

    val support: VocalSeparationSupport by lazy { supportFor(Build.SOC_MODEL) }

    fun supportFor(socModel: String): VocalSeparationSupport = when (modelNumber(socModel)) {
        "SM8750", "SM8850", "SM8950", "SM8975" -> VocalSeparationSupport.Recommended
        "SM8475", "SM8550", "SM8650", "SM8845", "SM8635", "SM8735" ->
            VocalSeparationSupport.ConfirmationRequired
        else -> VocalSeparationSupport.Unsupported
    }

    fun modelNumber(socModel: String): String? =
        snapdragonModel.matchAt(socModel.trim(), 0)?.value?.uppercase()
}
