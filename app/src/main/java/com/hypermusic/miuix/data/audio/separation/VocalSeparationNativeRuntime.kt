package com.hypermusic.miuix.data.audio.separation

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtHardwareDevice
import ai.onnxruntime.OrtSession
import android.content.Context
import android.os.Build
import android.system.Os
import android.util.Log
import java.io.File

internal object VocalSeparationNativeRuntime {
    private const val TAG = "VocalSeparationRuntime"
    private const val QNN_PROVIDER = "QNNExecutionProvider"
    private var onnxLoaded = false
    private var qnnRegistered = false

    val supportsQnn: Boolean
        get() = VocalSeparationDevice.support == VocalSeparationSupport.Recommended ||
            VocalSeparationDevice.modelNumber(Build.SOC_MODEL) in setOf("SM8735", "SM8845")

    @Synchronized
    fun loadOnnx(context: Context) {
        if (onnxLoaded) return
        val runtime = VocalSeparationRuntime.ONNX
        check(VocalSeparationModelStore.isReady(runtime, context)) { "请先下载 ONNX Runtime 推理引擎" }
        val directory = VocalSeparationModelStore.runtimeDirectory(runtime, context)

        // ORT 1.31.0's Android loader unconditionally uses System.loadLibrary.
        // Initialize its JNI state from the verified, app-private files before using OrtEnvironment.
        val type = Class.forName("ai.onnxruntime.OnnxRuntime")
        val loaded = type.getDeclaredField("loaded").apply { isAccessible = true }
        if (!loaded.getBoolean(null)) {
            System.load(File(directory, "libonnxruntime.so").absolutePath)
            System.load(File(directory, "libonnxruntime4j_jni.so").absolutePath)

            val intType = Int::class.javaPrimitiveType!!
            val longType = Long::class.javaPrimitiveType!!
            fun method(name: String, vararg parameters: Class<*>) =
                type.getDeclaredMethod(name, *parameters).apply { isAccessible = true }
            fun set(name: String, value: Any?) {
                type.getDeclaredField(name).apply { isAccessible = true }.set(null, value)
            }

            val api = method("initialiseAPIBase", intType).invoke(null, 31) as Long
            check(api != 0L) { "无法初始化 ONNX Runtime 1.31.0" }
            val training = method("initialiseTrainingAPIBase", longType, intType).invoke(null, api, 23) as Long
            set("ortApiHandle", api)
            set("ortTrainingApiHandle", training)
            set("ortCompileApiHandle", method("initialiseCompileAPIBase", longType).invoke(null, api))
            set("trainingEnabled", training != 0L)
            set("providers", method("initialiseProviders", longType).invoke(null, api))
            set("version", method("initialiseVersion").invoke(null))
            loaded.setBoolean(null, true)
        }
        onnxLoaded = true
    }

    @Synchronized
    fun hasQnnNpu(context: Context): Boolean {
        val runtime = VocalSeparationRuntime.QNN
        if (!supportsQnn || !VocalSeparationModelStore.isReady(runtime, context)) return false
        val directory = VocalSeparationModelStore.runtimeDirectory(runtime, context)
        return runCatching {
            val env = OrtEnvironment.getEnvironment()
            if (!qnnRegistered) {
                val dspPath = "${directory.absolutePath};/vendor/lib/rfsa/adsp;/system/lib/rfsa/adsp;/dsp"
                Os.setenv("ADSP_LIBRARY_PATH", dspPath, true)
                val libraryPath = listOfNotNull(directory.absolutePath, Os.getenv("LD_LIBRARY_PATH"))
                    .joinToString(":")
                Os.setenv("LD_LIBRARY_PATH", libraryPath, true)
                System.load(File(directory, "libQnnSystem.so").absolutePath)
                env.registerExecutionProviderLibrary(
                    QNN_PROVIDER,
                    File(directory, "libonnxruntime_providers_qnn.so").absolutePath,
                )
                qnnRegistered = true
            }
            qnnNpuDevices(env).isNotEmpty()
        }.onFailure { Log.w(TAG, "无法使用 QNN NPU，继续使用其他推理后端", it) }.getOrDefault(false)
    }

    fun configureQnn(context: Context, env: OrtEnvironment, options: OrtSession.SessionOptions) {
        val directory = VocalSeparationModelStore.runtimeDirectory(VocalSeparationRuntime.QNN, context)
        // MDX exports contain nodes that HTP cannot execute. ORT assigns those to CPU.
        options.addExecutionProvider(
            qnnNpuDevices(env),
            mapOf(
                "backend_path" to File(directory, "libQnnHtp.so").absolutePath,
                "htp_performance_mode" to "burst",
                "htp_graph_finalization_optimization_mode" to "1",
                "enable_htp_fp16_precision" to "1",
            ),
        )
    }

    private fun qnnNpuDevices(env: OrtEnvironment) = env.epDevices.filter {
        it.epName == QNN_PROVIDER && it.device.type == OrtHardwareDevice.OrtHardwareDeviceType.NPU
    }
}
