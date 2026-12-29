package com.truckie1.profiles

/** Combines previously separate model details into the single Model value. */
object VehicleModel {
    private val whitespace = Regex("[\\s\\p{Z}]+")
    private const val CONNECTORS = ".-_/"

    fun combine(
        model: String,
        legacyCode: String?,
    ): String {
        val code = legacyCode?.trim().orEmpty()
        if (code.isEmpty()) return model
        if (model.isBlank()) return code
        if (containsPhrase(model, code)) return model

        val modelTokens = tokens(model)
        val codeTokens = tokens(code)
        val overlap = (minOf(modelTokens.size, codeTokens.size) downTo 1).firstOrNull { count ->
            modelTokens.takeLast(count).map { it.value.lowercase() } ==
                codeTokens.take(count).map { it.value.lowercase() }
        } ?: 0

        if (overlap == modelTokens.size) return code
        if (overlap > 0) {
            val remaining = code.substring(codeTokens[overlap].range.first)
            return "${model.trimEnd()} $remaining"
        }
        return "${model.trimEnd()} $code"
    }

    private fun tokens(value: String): List<MatchResult> = Regex("[^\\s\\p{Z}]+").findAll(value).toList()

    private fun containsPhrase(
        text: String,
        phrase: String,
    ): Boolean {
        val body = phrase.split(whitespace).joinToString("[\\s\\p{Z}]+") { Regex.escape(it) }
        val regex = Regex(body, RegexOption.IGNORE_CASE)
        var start = 0
        while (start <= text.length) {
            val match = regex.find(text, start) ?: return false
            val first = match.range.first
            val last = match.range.last
            if (!connected(text, first - 1, first) && !connected(text, last, last + 1)) return true
            start = first + 1
        }
        return false
    }

    /** Adjacent identifier characters, including connectors such as MY24.5, form one code. */
    private fun connected(
        text: String,
        left: Int,
        right: Int,
    ): Boolean {
        if (left < 0 || right >= text.length) return false
        val a = text[left]
        val b = text[right]
        if (a.isLetterOrDigit() && b.isLetterOrDigit()) return true
        val leftConnector = a in CONNECTORS && b.isLetterOrDigit() &&
            left > 0 && text[left - 1].isLetterOrDigit()
        val rightConnector = b in CONNECTORS && a.isLetterOrDigit() &&
            right + 1 < text.length && text[right + 1].isLetterOrDigit()
        return leftConnector || rightConnector
    }
}
