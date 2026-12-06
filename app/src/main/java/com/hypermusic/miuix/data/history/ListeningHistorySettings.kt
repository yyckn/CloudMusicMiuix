package com.hypermusic.miuix.data.history

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Period
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicLong

internal enum class ListeningTimeMode(val label: String) {
    Combined("智能合并计算"), Cloud("仅云端记录"), Device("仅当前设备记录"),
}

internal enum class ListeningRetention(val label: String, private val age: Period?) {
    OneDay("1天", Period.ofDays(1)), TwoDays("2天", Period.ofDays(2)), ThreeDays("3天", Period.ofDays(3)),
    Week("1周", Period.ofWeeks(1)), Month("1个月", Period.ofMonths(1)), ThreeMonths("3个月", Period.ofMonths(3)),
    SixMonths("6个月", Period.ofMonths(6)), Year("1年", Period.ofYears(1)), Never("从不", null);

    fun cutoff(now: ZonedDateTime = ZonedDateTime.now()): Long? = age?.let { now.minus(it).toInstant().toEpochMilli() }
}

internal data class ListeningHistoryConfig(
    val recording: Boolean = true,
    val upload: Boolean = true,
    val mode: ListeningTimeMode = ListeningTimeMode.Combined,
    val retention: ListeningRetention = ListeningRetention.Week,
)

internal object ListeningHistorySettings {
    private lateinit var prefs: SharedPreferences
    private val mutable = MutableStateFlow(ListeningHistoryConfig())
    val state = mutable.asStateFlow()
    private val recordingEpoch = AtomicLong()
    val epoch: Long get() = recordingEpoch.get()

    fun init(context: Context) {
        prefs = context.getSharedPreferences("listening_history_settings", Context.MODE_PRIVATE)
        val defaults = ListeningHistoryConfig()
        mutable.value = ListeningHistoryConfig(
            recording = prefs.getBoolean("recording", defaults.recording),
            upload = prefs.getBoolean("upload", defaults.upload),
            mode = ListeningTimeMode.entries.firstOrNull { it.name == prefs.getString("mode", null) } ?: defaults.mode,
            retention = ListeningRetention.entries.firstOrNull { it.name == prefs.getString("retention", null) } ?: defaults.retention,
        )
    }

    fun update(transform: (ListeningHistoryConfig) -> ListeningHistoryConfig) {
        val previous = mutable.value
        val next = transform(previous)
        mutable.value = next
        if (previous.recording && !next.recording) {
            resetActiveRecording()
            ListeningHistory.finishOpenRecords()
        }
        prefs.edit().putBoolean("recording", next.recording).putBoolean("upload", next.upload)
            .putString("mode", next.mode.name).putString("retention", next.retention.name).apply()
        if (previous.retention != next.retention) ListeningHistory.pruneExpired()
        if ((!previous.upload || !previous.recording) && next.upload && next.recording) ListeningHistory.retryAtLaunch()
    }

    fun resetActiveRecording() { recordingEpoch.incrementAndGet() }
}
