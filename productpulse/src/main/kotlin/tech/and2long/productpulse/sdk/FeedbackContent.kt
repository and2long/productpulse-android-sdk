package tech.and2long.productpulse.sdk

internal fun feedbackContent(content: String, metadata: Map<String, String>): String {
    var text = content.trim()
    require(text.isNotEmpty()) { "Feedback must not be empty" }
    if (metadata.isNotEmpty()) {
        text +=
            "\n\n" + metadata.toSortedMap().entries.joinToString("\n") { "${it.key}: ${it.value}" }
    }
    require(text.codePointCount(0, text.length) <= 2000) {
        "Feedback including metadata must not exceed 2000 characters"
    }
    return text
}
