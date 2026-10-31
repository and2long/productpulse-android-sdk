package tech.and2long.productpulse.sdk

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.util.UUID
import kotlin.concurrent.thread

/** Create and use on the main thread, preferably from Application.onCreate. */
class ProductPulse(context: Context, sourceKey: String) {
    private val handler = Handler(Looper.getMainLooper())
    private val client = CollectorClient(sourceKey)
    val distinctId: String

    init {
        requireMainThread()
        val preferences = context.applicationContext.getSharedPreferences(
            "productpulse",
            Context.MODE_PRIVATE
        )
        val key = "activeReporter.distinctID"
        distinctId = preferences.getString(key, null)?.takeIf { it.isNotEmpty() }
            ?: UUID.randomUUID().toString().also { preferences.edit().putString(key, it).apply() }
        reportActive()
    }

    fun reportActive(completion: (Result<Unit>) -> Unit = {}) {
        requireMainThread()
        submit("active", { mapOf("distinct_id" to distinctId) }, completion)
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
