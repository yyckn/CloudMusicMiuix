package com.hypermusic.miuix.data.audio.separation

import android.content.Context
import org.json.JSONObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 通过 ONNX Runtime 执行的 MDX-Net 和 HTDemucs 模型。 */
enum class VocalSeparationModel(
    override val id: String,
    val label: String,
    val summary: String,
    val shortLabel: String,
    override val fileName: String,
    override val url: String,
    override val sizeBytes: Long,
    override val sha256: String,
    val mdx: MdxConfig? = null,
    override val archiveEntries: Set<String> = emptySet(),
    override val installedSize: Long = sizeBytes,
    override val installedSha256: String = sha256,
) : VocalSeparationResource {
    KUIELAB_B_VOCALS(
        id = "kuielab_b_vocals",
        label = "KUILab B Vocals (快速)",
        summary = "约28MB，分离最快，适合日常实时切换人声或伴奏",
        shortLabel = "快速",
        mdx = MdxConfig(nFft = 6144, dimF = 2048, compensate = 1.035f, vocalsIsPrimary = true),
        fileName = "kuielab_b_vocals.onnx",
        url = "https://coldp.github.io/hyperchanger-updateinfo/models/kuielab_b_vocals.onnx",
        sizeBytes = 29_703_204L,
        sha256 = "9b7dcb9d878acb0f3e64ff3fd27750faae96577013f6d50f5996875bf4250713",
    ),
    KIM_VOCAL_2(
        id = "kim_vocal_2",
        label = "Kim Vocal 2 (均衡)",
        summary = "约64MB，人声还原更加干净细腻，但慢于上一模型",
        shortLabel = "均衡",
        mdx = MdxConfig(nFft = 7680, dimF = 3072, compensate = 1.009f, vocalsIsPrimary = true),
        fileName = "Kim_Vocal_2.onnx",
        url = "https://coldp.github.io/hyperchanger-updateinfo/models/Kim_Vocal_2.onnx",
        sizeBytes = 66_759_214L,
        sha256 = "ce74ef3b6a6024ce44211a07be9cf8bc6d87728cc852a68ab34eb8e58cde9c8b",
    ),
    UVR_MDX_INST_HQ_4(
        id = "uvr_mdx_inst_hq_4",
        label = "UVR Inst HQ 4 (质量)",
        summary = "约56MB，优先保证人声和伴奏纯净度，但分离速度较慢",
        shortLabel = "质量",
        mdx = MdxConfig(nFft = 5120, dimF = 2560, compensate = 1.019f, vocalsIsPrimary = false),
        fileName = "UVR-MDX-NET-Inst_HQ_4.onnx",
        url = "https://coldp.github.io/hyperchanger-updateinfo/models/UVR-MDX-NET-Inst_HQ_4.onnx",
        sizeBytes = 59_074_342L,
        sha256 = "3c4b5b9b05090fdf238f38ba5046813982d50e2a652e9cb3324ea79720c3c9c8",
    ),
    HTDEMUCS_INT8(
        id = "htdemucs_int8",
        label = "HTDemucs INT8 (低内存)",
        summary = "约94 MB，量化四轨模型，适合复杂编曲，分离耗时较长",
        shortLabel = "HTDemucs INT8",
        fileName = "htdemucs-dft-int8-fp16-chunked.onnx",
        url = "https://coldp.github.io/hyperchanger-updateinfo/models/htdemucs-dft-int8-fp16-chunked.onnx",
        sizeBytes = 98_511_195L,
        sha256 = "4a5fb5eb9a80250cf5b943c49e7b934631729abdc91915b02200f732dcb372e9",
    ),
    HTDEMUCS_FP16(
        id = "htdemucs_fp16",
        label = "HTDemucs FP16 (高精)",
        summary = "下载约78 MB，解压后约124 MB，半精度四轨模型，分离耗时较长",
        shortLabel = "HTDemucs FP16",
        fileName = "htdemucs-dft-fp16-transparent.onnx",
        url = "https://coldp.github.io/hyperchanger-updateinfo/models/htdemucs-dft-fp16-transparent.zip",
        sizeBytes = 81_691_224L,
        sha256 = "b708bc7da8ec740890a9aa80a5ab9e7a8d89c586d1569d9a63be1c28bc3a8c8a",
        archiveEntries = setOf("htdemucs-dft-fp16-transparent.onnx"),
        installedSize = 129_981_572L,
        installedSha256 = "10d0d51c78f5ed1bc8e2c7b47f816169e810d78e4ebd510369c4a6a2b362221e",
    );

    data class MdxConfig(
        val nFft: Int,
        val dimF: Int,
        val compensate: Float,
        val vocalsIsPrimary: Boolean,
        val hopLength: Int = 1024,
        val dimT: Int = 256,
    )

    companion object {
        val DEFAULT: VocalSeparationModel = KUIELAB_B_VOCALS
        fun byId(id: String?): VocalSeparationModel = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

data class VocalSeparationMix(val position: Int) {
    init {
        require(position in 0..MAX_POSITION)
    }

    val instrumentalGain: Float get() = (MAX_POSITION - position).coerceAtMost(10) / 10f
    val vocalGain: Float get() = position.coerceAtMost(10) / 10f

    companion object {
        const val MAX_POSITION = 20
        val ORIGINAL = VocalSeparationMix(10)
    }
}

data class VocalSeparationConfig(
    val enabled: Boolean = false,
    val model: VocalSeparationModel = VocalSeparationModel.DEFAULT,
    val hardwareAcceleration: Boolean = true,
)

object VocalSeparationConfigCodec {
    fun encode(config: VocalSeparationConfig): String = JSONObject().apply {
        put("enabled", config.enabled)
        put("model", config.model.id)
        put("hardwareAcceleration", config.hardwareAcceleration)
    }.toString()

    fun decode(raw: String?): VocalSeparationConfig {
        if (raw.isNullOrBlank()) return VocalSeparationConfig()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return VocalSeparationConfig()
        return VocalSeparationConfig(
            enabled = obj.optBoolean("enabled", false),
            model = VocalSeparationModel.byId(obj.optString("model")),
            hardwareAcceleration = obj.optBoolean("hardwareAcceleration", true),
        )
    }
}

/** 人声分离开关、模型和硬件加速的持久化。 */
object VocalSeparationSettings {
    private const val PREFS = "vocal_separation"
    private const val KEY_CONFIG = "config"
    private var context: Context? = null
    private val mutable = MutableStateFlow(VocalSeparationConfig())
    val state = mutable.asStateFlow()

    val value: VocalSeparationConfig get() = mutable.value

    fun init(context: Context) {
        if (this.context != null) return
        synchronized(this) {
            if (this.context != null) return
            val appContext = context.applicationContext
            this.context = appContext
            val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            mutable.value = VocalSeparationConfigCodec.decode(prefs.getString(KEY_CONFIG, null))
        }
    }

    fun setEnabled(enabled: Boolean) = update { it.copy(enabled = enabled) }
    fun setModel(model: VocalSeparationModel) = update { it.copy(model = model) }
    fun setHardwareAcceleration(enabled: Boolean) = update { it.copy(hardwareAcceleration = enabled) }

    @Synchronized
    private fun update(block: (VocalSeparationConfig) -> VocalSeparationConfig) {
        val next = block(mutable.value)
        if (next == mutable.value) return
        mutable.value = next
        context?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()
            ?.putString(KEY_CONFIG, VocalSeparationConfigCodec.encode(next))?.apply()
    }
}
