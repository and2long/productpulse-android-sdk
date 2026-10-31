package sample

import android.content.Context
import tech.and2long.productpulse.sdk.ProductPulse

/** Initialize once from the host Application.onCreate after obtaining consent as needed. */
class AppAnalytics(context: Context, sourceKey: String) {
    private val pulse = ProductPulse(context = context, sourceKey = sourceKey)

    fun submitFeedback(
        content: String,
        appVersion: String,
        isMember: Boolean,
        completion: (Result<Unit>) -> Unit
    ) {
        pulse.submitFeedback(
            content,
            mapOf("App 版本" to appVersion, "会员" to if (isMember) "是" else "否"),
            completion
        )
    }
}
