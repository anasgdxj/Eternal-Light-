package com.example.domain.engine

/**
 * Utilities for Quranic Arabic search normalization, Juz (part) lookup,
 * and Arabic-Indic numeral formatting without altering the displayed Uthmani text.
 */
object QuranSearchHelper {

    private val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    /**
     * Normalizes Arabic text for search queries by stripping Tashkeel/diacritics,
     * Tatweel, and unifying Alef/Hamza/Ya/Ta-Marbuta forms.
     *
     * When [expandSuperscriptAlef] is true, Uthmani Alif Khanjariyya (ٰ) is expanded
     * into a regular Alef ('ا') when appropriate (and 'وٰ' -> 'ا' as in ٱلصَّلَوٰةَ)
     * so standard modern queries like "العالمين" or "الكتاب" match Uthmani script.
     */
    fun normalizeArabicForSearch(
        input: String,
        expandSuperscriptAlef: Boolean = false
    ): String {
        if (input.isBlank()) return ""
        val sb = StringBuilder(input.length)
        var lastBaseChar: Char? = null
        for (ch in input) {
            val code = ch.code
            if (code == 0x0670) { // Superscript Alef (Alif Khanjariyya)
                if (expandSuperscriptAlef) {
                    if (lastBaseChar == 'و' && sb.isNotEmpty()) {
                        sb.setCharAt(sb.length - 1, 'ا')
                        lastBaseChar = 'ا'
                    } else if (lastBaseChar != 'ى' && lastBaseChar != 'ا') {
                        sb.append('ا')
                        lastBaseChar = 'ا'
                    }
                }
                continue
            }
            val isDiacriticOrOrnament =
                code in 0x0610..0x061A ||
                    code in 0x064B..0x065F ||
                    code in 0x06D6..0x06ED ||
                    code == 0x0640 // Tatweel
            if (isDiacriticOrOrnament) continue

            val mapped = when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ى' -> 'ي'
                'ة' -> 'ه'
                'ؤ' -> 'و'
                'ئ' -> 'ي'
                else -> ch
            }
            sb.append(mapped)
            lastBaseChar = if (ch == 'ى') 'ى' else mapped
        }
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }

    fun matchesArabicQuery(candidateText: String, normalizedQuery: String): Boolean {
        if (normalizedQuery.isBlank()) return true
        val plain = normalizeArabicForSearch(candidateText, expandSuperscriptAlef = false)
        if (plain.contains(normalizedQuery)) return true
        if (candidateText.indexOf('\u0670') < 0) return false

        val expanded = normalizeArabicForSearch(candidateText, expandSuperscriptAlef = true)
        if (expanded.contains(normalizedQuery)) return true

        val queryWords = normalizedQuery.split(' ').filter { it.isNotEmpty() }
        if (queryWords.size <= 1) return false

        val plainWords = plain.split(' ').filter { it.isNotEmpty() }
        val expandedWords = expanded.split(' ').filter { it.isNotEmpty() }
        if (plainWords.size != expandedWords.size || plainWords.size < queryWords.size) return false

        for (start in 0..(plainWords.size - queryWords.size)) {
            var allMatch = true
            for (offset in queryWords.indices) {
                val qw = queryWords[offset]
                val pw = plainWords[start + offset]
                val ew = expandedWords[start + offset]
                val wordMatched = when (offset) {
                    0 -> pw.endsWith(qw) || ew.endsWith(qw)
                    queryWords.lastIndex -> pw.startsWith(qw) || ew.startsWith(qw)
                    else -> pw == qw || ew == qw
                }
                if (!wordMatched) {
                    allMatch = false
                    break
                }
            }
            if (allMatch) return true
        }
        return false
    }

    fun toArabicIndicDigits(number: Int): String {
        val raw = number.toString()
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch in '0'..'9') {
                sb.append(arabicIndicDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private data class JuzStart(val juz: Int, val surahId: Int, val ayahNumber: Int)

    private val juzStarts = listOf(
        JuzStart(1, 1, 1),
        JuzStart(2, 2, 142),
        JuzStart(3, 2, 253),
        JuzStart(4, 3, 93),
        JuzStart(5, 4, 24),
        JuzStart(6, 4, 148),
        JuzStart(7, 5, 82),
        JuzStart(8, 6, 111),
        JuzStart(9, 7, 88),
        JuzStart(10, 8, 41),
        JuzStart(11, 9, 93),
        JuzStart(12, 11, 6),
        JuzStart(13, 12, 53),
        JuzStart(14, 15, 1),
        JuzStart(15, 17, 1),
        JuzStart(16, 18, 75),
        JuzStart(17, 21, 1),
        JuzStart(18, 23, 1),
        JuzStart(19, 25, 21),
        JuzStart(20, 27, 56),
        JuzStart(21, 29, 46),
        JuzStart(22, 33, 31),
        JuzStart(23, 36, 28),
        JuzStart(24, 39, 32),
        JuzStart(25, 41, 47),
        JuzStart(26, 46, 1),
        JuzStart(27, 51, 31),
        JuzStart(28, 58, 1),
        JuzStart(29, 67, 1),
        JuzStart(30, 78, 1)
    )

    fun lookupJuzForAyah(surahId: Int, ayahNumber: Int): Int {
        var resolvedJuz = 1
        for (entry in juzStarts) {
            if (surahId > entry.surahId || (surahId == entry.surahId && ayahNumber >= entry.ayahNumber)) {
                resolvedJuz = entry.juz
            } else {
                break
            }
        }
        return resolvedJuz
    }

    fun juzStartLocation(juz: Int): Pair<Int, Int> {
        val entry = juzStarts[(juz.coerceIn(1, 30)) - 1]
        return entry.surahId to entry.ayahNumber
    }

    fun surahRangeForJuz(juz: Int): IntRange {
        val clamped = juz.coerceIn(1, 30)
        val startSurah = juzStarts[clamped - 1].surahId
        val endSurah = if (clamped < 30) juzStarts[clamped].surahId else 114
        return startSurah..endSurah
    }

    val virtueSurahIds: Set<Int> = setOf(1, 18, 32, 36, 55, 56, 67, 112, 113, 114)
}
