package com.irl.app.platform

internal const val MILLIS_PER_MINUTE = 60_000L
internal val NOTIFICATION_DURATIONS = listOf(5, 15, 30)

internal fun isNotificationDuration(minutes: Int) = minutes in NOTIFICATION_DURATIONS

internal fun normalizeReply(input: CharSequence?): String? {
    if (input == null) return null
    val normalized = input.take(500).map { character ->
        when {
            character.isWhitespace() -> ' '
            character.isISOControl() || Character.getType(character) == Character.FORMAT.toInt() -> null
            else -> character
        }
    }.filterNotNull().joinToString("").trim().replace(Regex(" +"), " ")
    val count = normalized.codePointCount(0, normalized.length)
    return normalized.takeUnless(String::isBlank)?.let {
        it.substring(0, it.offsetByCodePoints(0, count.coerceAtMost(120)))
    }
}

internal fun rotateMessage(options: List<String>, index: Int): String =
    options[Math.floorMod(index, options.size)]
