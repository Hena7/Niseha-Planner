package com.example.nisehaplanner.util

/**
 * Normalizes Amharic text by collapsing homophone families (ሀ/ሐ/ኀ, ሰ/ሠ, አ/ዐ, ጸ/ፀ),
 * normalizing punctuation separators, and trimming/collapsing whitespace so search queries
 * match regardless of Ethiopic spelling variations.
 */
object AmharicNormalizer {

    private val whitespaceRegex = Regex("\\s+")

    fun normalizeAmharic(input: String): String {
        if (input.isBlank()) return ""

        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                // ሀ / ሐ / ኀ series (1st & 4th orders share "ha" sound)
                'ሀ', 'ሐ', 'ኀ', 'ሃ', 'ሓ', 'ኃ' -> sb.append('ሀ')
                'ሁ', 'ሑ', 'ኁ' -> sb.append('ሁ')
                'ሂ', 'ሒ', 'ኂ' -> sb.append('ሂ')
                'ሄ', 'ሔ', 'ኄ' -> sb.append('ሄ')
                'ህ', 'ሕ', 'ኅ' -> sb.append('ህ')
                'ሆ', 'ሖ', 'ኆ' -> sb.append('ሆ')
                'ኋ', 'ሗ' -> sb.append('ኋ')

                // ሰ / ሠ series
                'ሰ', 'ሠ' -> sb.append('ሰ')
                'ሱ', 'ሡ' -> sb.append('ሱ')
                'ሲ', 'ሢ' -> sb.append('ሲ')
                'ሳ', 'ሣ' -> sb.append('ሳ')
                'ሴ', 'ሤ' -> sb.append('ሴ')
                'ስ', 'ሥ' -> sb.append('ስ')
                'ሶ', 'ሦ' -> sb.append('ሶ')
                'ሷ', 'ሧ' -> sb.append('ሷ')

                // አ / ዐ series (1st & 4th orders share "a" sound)
                'አ', 'ኣ', 'ዐ', 'ዓ' -> sb.append('አ')
                'ኡ', 'ዑ' -> sb.append('ኡ')
                'ኢ', 'ዒ' -> sb.append('ኢ')
                'ኤ', 'ዔ' -> sb.append('ኤ')
                'እ', 'ዕ' -> sb.append('እ')
                'ኦ', 'ዖ' -> sb.append('ኦ')

                // ጸ / ፀ series
                'ጸ', 'ፀ' -> sb.append('ጸ')
                'ጹ', 'ፁ' -> sb.append('ጹ')
                'ጺ', 'ፂ' -> sb.append('ጺ')
                'ጻ', 'ፃ' -> sb.append('ጻ')
                'ጼ', 'ፄ' -> sb.append('ጼ')
                'ጽ', 'ፅ' -> sb.append('ጽ')
                'ጾ', 'ፆ' -> sb.append('ጾ')

                // Punctuation & separators -> space
                '።', '፣', '፡', '፤', '፥', '፦', '፧', '«', '»', '/', '-', ',', '.', '?', '!' -> sb.append(' ')

                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString().trim().replace(whitespaceRegex, " ")
    }
}
