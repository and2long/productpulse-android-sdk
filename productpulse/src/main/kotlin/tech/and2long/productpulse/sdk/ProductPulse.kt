package tech.and2long.productpulse.sdk

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Handler
import android.os.Looper
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID
import kotlin.concurrent.thread

/** Create and use on the main thread, preferably from Application.onCreate. */
class ProductPulse(context: Context, private val sourceKey: String) {
    companion object {
        private var automaticReporter: ProductPulse? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private val client = CollectorClient(sourceKey, DeviceContext.commonFields(context.applicationContext))
    private val preferences = context.applicationContext.getSharedPreferences(
        "productpulse",
        Context.MODE_PRIVATE
    )
    private val lastReportKey = "productpulse.lastActiveReport"
    private var isAutomaticallyReporting = false
    val distinctId: String

    init {
        requireMainThread()
        val current = automaticReporter
        require(current == null || current.sourceKey == sourceKey) {
            "ProductPulse already uses another source key"
        }
        val key = "activeReporter.distinctID"
        distinctId = preferences.getString(key, null)?.takeIf { it.isNotEmpty() }
            ?: UUID.randomUUID().toString().also { preferences.edit().putString(key, it).apply() }
        if (current == null) {
            ApplicationActivityObserver(context.applicationContext as Application) {
                reportActiveIfNeeded()
            }
            automaticReporter = this
        }
        if (context is Activity && context.hasWindowFocus()) {
            automaticReporter?.reportActiveIfNeeded()
        }
    }

    fun reportActive(completion: (Result<Unit>) -> Unit = {}) {
        requireMainThread()
        val reportTime = System.currentTimeMillis()
        submit("active", { mapOf("distinct_id" to distinctId) }) { result ->
            if (result.isSuccess) preferences.edit().putLong(lastReportKey, reportTime).apply()
            completion(result)
        }
    }

    private fun reportActiveIfNeeded() {
        if (isAutomaticallyReporting) return
        if (preferences.contains(lastReportKey)) {
            val timeZone = TimeZone.getTimeZone("Asia/Shanghai")
            val lastReport = Calendar.getInstance(timeZone).apply {
                timeInMillis = preferences.getLong(lastReportKey, 0)
            }
            val today = Calendar.getInstance(timeZone)
            if (lastReport[Calendar.ERA] == today[Calendar.ERA] &&
                lastReport[Calendar.YEAR] == today[Calendar.YEAR] &&
                lastReport[Calendar.DAY_OF_YEAR] == today[Calendar.DAY_OF_YEAR]
            ) {
                return
            }
        }
        isAutomaticallyReporting = true
        reportActive { isAutomaticallyReporting = false }
    }

    fun submitFeedback(
        content: String,
        metadata: Map<String, String> = emptyMap(),
        completion: (Result<Unit>) -> Unit
    ) {
        requireMainThread()
        val feedbackMetadata = metadata.toMap()
        submit("feedback", {
            mapOf("content" to feedbackContent(content, feedbackMetadata))
        }, completion)
    }

    private fun submit(
        endpoint: String,
        fields: () -> Map<String, String>,
        completion: (Result<Unit>) -> Unit
    ) {
        thread(name = "ProductPulse") {
            val result = try {
                client.post(endpoint, fields())
                Result.success(Unit)
            } catch (error: Exception) {
                Result.failure(error)
            }
            handler.post { completion(result) }
        }
    }

    private fun requireMainThread() {
        check(Looper.myLooper() == Looper.getMainLooper()) { "Use ProductPulse on the main thread" }
    }
}
