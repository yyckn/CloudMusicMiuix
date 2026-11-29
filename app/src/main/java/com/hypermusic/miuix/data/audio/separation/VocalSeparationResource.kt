package com.hypermusic.miuix.data.audio.separation

interface VocalSeparationResource {
    val id: String
    val fileName: String
    val url: String
    val sizeBytes: Long
    val sha256: String
    val archiveEntries: Set<String> get() = emptySet()
    val installedSize: Long get() = sizeBytes
    val installedSha256: String get() = sha256
}

enum class VocalSeparationRuntime(
    override val id: String,
    val label: String,
    override val fileName: String,
    override val sizeBytes: Long,
    override val sha256: String,
    override val archiveEntries: Set<String>,
) : VocalSeparationResource {
    ONNX(
        "ort_1_31_0", "ONNX Runtime 推理引擎",
        "onnxruntime-1.31.0-android-arm64-v8a.zip", 12_899_192L,
        "8def0e4d5542b8d096dff72f422f44bee86fdde04781c6cdfdc23d75c92ced5b",
        setOf("libonnxruntime.so", "libonnxruntime4j_jni.so"),
    ),
    QNN(
        "qnn_2_51_0", "Qualcomm QNN NPU 运行库",
        "qnn-runtime-2.51.0-sd8elite-arm64-v8a.zip", 55_673_652L,
        "ed0561cd11e5c074f417ae957c07e3c36abe0f9afb6828be059ba2aea2b9646f",
        setOf(
            "libonnxruntime_providers_qnn.so", "libQnnHtp.so", "libQnnHtpPrepare.so",
            "libQnnSystem.so", "libQnnHtpV79Stub.so", "libQnnHtpV79Skel.so",
            "libQnnHtpV81Stub.so", "libQnnHtpV81Skel.so", "libQnnGpu.so",
        ),
    );

    override val url get() = "https://coldp.github.io/hyperchanger-updateinfo/runtime/$fileName"
}
