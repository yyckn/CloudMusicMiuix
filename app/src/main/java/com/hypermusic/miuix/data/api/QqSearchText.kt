package com.hypermusic.miuix.data.api

internal data class QqSearchText(val text: String, val matches: List<IntRange> = emptyList()) {
    companion object {
        private val emphasisTag = Regex("</?em>", RegexOption.IGNORE_CASE)

        fun parse(raw: String): QqSearchText {
            val tags = emphasisTag.findAll(raw).iterator()
            if (!tags.hasNext()) return QqSearchText(raw)

            val text = StringBuilder(raw.length)
            val matches = mutableListOf<IntRange>()
            var previousEnd = 0
            var depth = 0
            var highlightStart = 0
            for (tag in tags) {
                text.append(raw, previousEnd, tag.range.first)
                previousEnd = tag.range.last + 1
                if (tag.value[1] != '/') {
                    if (depth == 0) highlightStart = text.length
                    depth++
                } else if (depth > 0) {
                    depth--
                    if (depth == 0 && highlightStart < text.length) {
                        matches += highlightStart until text.length
                    }
                }
            }
            text.append(raw, previousEnd, raw.length)
            return QqSearchText(text.toString(), matches)
        }
    }
}
