package com.example.data.backup

import com.example.data.local.JournalEntryEntity
import com.example.data.local.UserPreferencesState
import com.example.domain.model.ReflectionMood

data class BackupJournalRecord(
    val title: String,
    val body: String,
    val moodKey: String,
    val hijriDate: String,
    val createdAtMillis: Long
)

data class NoorBackupPayload(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val lastReadSurahId: Int,
    val lastReadAyahNumber: Int,
    val quranFontSizeSp: Float,
    val quranContinuousMushafMode: Boolean,
    val quranSepiaMode: Boolean,
    val bookmarkedAyahKeys: Set<String>,
    val favoriteSurahIds: Set<Int>,
    val favoriteAsmaIds: Set<Int>,
    val selectedDhikrId: String,
    val dhikrLifetimeCount: Int,
    val khatmahTargetDays: Int,
    val completedKhatmahJuz: Set<Int>,
    val journalEntries: List<BackupJournalRecord>
)

data class BackupRestoreSummary(
    val restoredJournalEntries: Int,
    val mergedBookmarkedAyahs: Int,
    val mergedCompletedJuz: Int
)

object NoorBackupManager {
    const val CURRENT_SCHEMA_VERSION = 1
    private const val MAX_BACKUP_CHARS = 12 * 1024 * 1024
    private const val MAX_JOURNAL_ENTRIES = 5_000
    private const val MAX_JOURNAL_BODY_CHARS = 20_000
    private const val MAX_JSON_DEPTH = 64
    private const val MAX_OBJECT_FIELDS = 128
    private const val MAX_ARRAY_ITEMS = 7_000
    private const val MAX_JSON_STRING_CHARS = 200_000

    private val allowedRootFields = setOf(
        "app", "schemaVersion", "exportedAtMillis", "lastReadSurahId",
        "lastReadAyahNumber", "quranFontSizeSp", "quranContinuousMushafMode",
        "quranSepiaMode", "selectedDhikrId", "dhikrLifetimeCount",
        "khatmahTargetDays", "bookmarkedAyahKeys", "favoriteSurahIds",
        "favoriteAsmaIds", "completedKhatmahJuz", "journalEntries"
    )

    fun encodeToJson(
        prefs: UserPreferencesState,
        journalEntries: List<JournalEntryEntity>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        require(journalEntries.size <= MAX_JOURNAL_ENTRIES) {
            "تحتوي النسخة الاحتياطية على عدد كبير من الخواطر."
        }
        require(journalEntries.all {
            it.title.length <= 256 &&
                it.body.length <= MAX_JOURNAL_BODY_CHARS &&
                it.hijriDate.length <= 80
        }) {
            "تحتوي النسخة الاحتياطية على نص أطول من الحد المسموح."
        }
        return buildString {
            appendLine("{")
            appendField("app", jsonString("NoorAlAbad"), trailingComma = true)
            appendField("schemaVersion", CURRENT_SCHEMA_VERSION.toString(), trailingComma = true)
            appendField("exportedAtMillis", exportedAtMillis.toString(), trailingComma = true)
            appendField("lastReadSurahId", prefs.lastReadSurahId.toString(), trailingComma = true)
            appendField("lastReadAyahNumber", prefs.lastReadAyahNumber.toString(), trailingComma = true)
            appendField("quranFontSizeSp", prefs.quranFontSizeSp.toDouble().toString(), trailingComma = true)
            appendField("quranContinuousMushafMode", prefs.quranContinuousMushafMode.toString(), trailingComma = true)
            appendField("quranSepiaMode", prefs.quranSepiaMode.toString(), trailingComma = true)
            appendField("selectedDhikrId", jsonString(prefs.selectedDhikrId), trailingComma = true)
            appendField("dhikrLifetimeCount", prefs.dhikrLifetimeCount.toString(), trailingComma = true)
            appendField("khatmahTargetDays", prefs.khatmahTargetDays.toString(), trailingComma = true)
            appendField(
                "bookmarkedAyahKeys",
                jsonStringArray(prefs.bookmarkedAyahKeys.sorted()),
                trailingComma = true
            )
            appendField(
                "favoriteSurahIds",
                jsonIntArray(prefs.favoriteSurahIds.sorted()),
                trailingComma = true
            )
            appendField(
                "favoriteAsmaIds",
                jsonIntArray(prefs.favoriteAsmaIds.sorted()),
                trailingComma = true
            )
            appendField(
                "completedKhatmahJuz",
                jsonIntArray(prefs.completedKhatmahJuz.sorted()),
                trailingComma = true
            )
            append("  \"journalEntries\": ")
            if (journalEntries.isEmpty()) {
                appendLine("[]")
            } else {
                appendLine("[")
                journalEntries.forEachIndexed { idx, entry ->
                    appendLine("    {")
                    appendLine("      \"title\": ${jsonString(entry.title)},")
                    appendLine("      \"body\": ${jsonString(entry.body)},")
                    appendLine("      \"moodKey\": ${jsonString(entry.moodKey)},")
                    appendLine("      \"hijriDate\": ${jsonString(entry.hijriDate)},")
                    appendLine("      \"createdAtMillis\": ${entry.createdAtMillis}")
                    if (idx < journalEntries.lastIndex) {
                        appendLine("    },")
                    } else {
                        appendLine("    }")
                    }
                }
                appendLine("  ]")
            }
            append("}")
        }.also { encoded ->
            require(encoded.length <= MAX_BACKUP_CHARS) {
                "حجم النسخة الاحتياطية أكبر من الحد المسموح."
            }
        }
    }

    fun decodeFromJson(rawJson: String): Result<NoorBackupPayload> = runCatching {
        require(rawJson.length <= MAX_BACKUP_CHARS) {
            "حجم ملف النسخة الاحتياطية أكبر من الحد المسموح."
        }
        val root = BackupJsonParser(rawJson).parseObject()
        require(root.keys.all { it in allowedRootFields }) {
            "تحتوي النسخة الاحتياطية على حقول غير معروفة."
        }
        val appId = (root["app"] as? BackupJsonValue.Str)?.value
        require(appId == "NoorAlAbad") {
            "الملف المختار ليس نسخة احتياطية صالحة من نُور الأَبَد."
        }

        val schemaVersion = root.intValue("schemaVersion", CURRENT_SCHEMA_VERSION)
        require(schemaVersion == CURRENT_SCHEMA_VERSION) {
            "إصدار النسخة الاحتياطية غير مدعوم."
        }

        val now = System.currentTimeMillis()
        val latestAllowedTimestamp = now + 86_400_000L
        val exportedAtMillis = root.longValue("exportedAtMillis", now)
        require(exportedAtMillis in 0L..latestAllowedTimestamp) {
            "تاريخ إنشاء النسخة الاحتياطية غير صالح."
        }

        val bookmarkedArray = root["bookmarkedAyahKeys"] as? BackupJsonValue.Arr
        require((bookmarkedArray?.items?.size ?: 0) <= 6_236) {
            "تحتوي النسخة الاحتياطية على عدد غير صالح من العلامات."
        }
        val bookmarkedAyahKeys = buildSet {
            val arr = bookmarkedArray?.items.orEmpty()
            arr.forEach { item ->
                val raw = (item as? BackupJsonValue.Str)?.value?.trim().orEmpty()
                val parts = raw.split(":")
                val surahId = parts.getOrNull(0)?.toIntOrNull()
                val ayahNum = parts.getOrNull(1)?.toIntOrNull()
                if (parts.size == 2 &&
                    surahId != null && surahId in 1..114 &&
                    ayahNum != null && ayahNum in 1..286
                ) {
                    add("$surahId:$ayahNum")
                }
            }
        }

        val favoriteSurahIds = parseIntSet(root["favoriteSurahIds"] as? BackupJsonValue.Arr, 1..114)
        val favoriteAsmaIds = parseIntSet(root["favoriteAsmaIds"] as? BackupJsonValue.Arr, 1..99)
        val completedJuz = parseIntSet(root["completedKhatmahJuz"] as? BackupJsonValue.Arr, 1..30)

        val journalArray = root["journalEntries"] as? BackupJsonValue.Arr
        require((journalArray?.items?.size ?: 0) <= MAX_JOURNAL_ENTRIES) {
            "تحتوي النسخة الاحتياطية على عدد كبير من الخواطر."
        }
        val entries = buildList {
            val arr = journalArray?.items.orEmpty()
            arr.forEach { item ->
                val obj = (item as? BackupJsonValue.Obj)?.fields ?: return@forEach
                val body = obj.stringValue("body").trim()
                if (body.isEmpty()) return@forEach
                require(body.length <= MAX_JOURNAL_BODY_CHARS) {
                    "إحدى الخواطر في النسخة الاحتياطية أطول من الحد المسموح."
                }
                val title = obj.stringValue("title").trim().ifEmpty { "خاطرة مستعادة" }
                require(title.length <= 256) {
                    "عنوان إحدى الخواطر أطول من الحد المسموح."
                }
                val rawMood = obj.stringValue("moodKey")
                val safeMood = ReflectionMood.entries.firstOrNull { it.name == rawMood }?.name
                    ?: ReflectionMood.CONTEMPLATION.name
                val hijri = obj.stringValue("hijriDate").trim()
                require(hijri.length <= 80) {
                    "تاريخ إحدى الخواطر أطول من الحد المسموح."
                }
                val createdAt = obj.longValue("createdAtMillis", now)
                    .coerceIn(0L, latestAllowedTimestamp)
                add(
                    BackupJournalRecord(
                        title = title,
                        body = body,
                        moodKey = safeMood,
                        hijriDate = hijri,
                        createdAtMillis = createdAt
                    )
                )
            }
        }

        NoorBackupPayload(
            schemaVersion = schemaVersion,
            exportedAtMillis = exportedAtMillis,
            lastReadSurahId = root.intValue("lastReadSurahId", 1).coerceIn(1, 114),
            lastReadAyahNumber = root.intValue("lastReadAyahNumber", 1).coerceIn(1, 286),
            quranFontSizeSp = root.doubleValue("quranFontSizeSp", 24.0).toFloat().coerceIn(18f, 36f),
            quranContinuousMushafMode = root.boolValue("quranContinuousMushafMode", true),
            quranSepiaMode = root.boolValue("quranSepiaMode", false),
            bookmarkedAyahKeys = bookmarkedAyahKeys,
            favoriteSurahIds = favoriteSurahIds,
            favoriteAsmaIds = favoriteAsmaIds,
            selectedDhikrId = root.stringValue("selectedDhikrId")
                .takeIf { it.matches(Regex("^[A-Za-z0-9_-]{1,80}$")) } ?: "subhanallah",
            dhikrLifetimeCount = root.intValue("dhikrLifetimeCount", 0).coerceIn(0, 1_000_000_000),
            khatmahTargetDays = root.intValue("khatmahTargetDays", 30).coerceIn(7, 90),
            completedKhatmahJuz = completedJuz,
            journalEntries = entries
        )
    }

    private fun parseIntSet(array: BackupJsonValue.Arr?, validRange: IntRange): Set<Int> {
        if (array == null) return emptySet()
        return buildSet {
            array.items.forEach { element ->
                val raw = (element as? BackupJsonValue.Num)?.value ?: return@forEach
                if (raw.isFinite() &&
                    raw % 1.0 == 0.0 &&
                    raw >= validRange.first.toDouble() &&
                    raw <= validRange.last.toDouble()
                ) {
                    add(raw.toInt())
                }
            }
        }
    }

    private fun StringBuilder.appendField(key: String, rawJsonValue: String, trailingComma: Boolean) {
        append("  ")
        append(jsonString(key))
        append(": ")
        append(rawJsonValue)
        if (trailingComma) appendLine(",") else appendLine()
    }

    private fun jsonStringArray(values: List<String>): String =
        values.joinToString(prefix = "[", postfix = "]") { jsonString(it) }

    private fun jsonIntArray(values: List<Int>): String =
        values.joinToString(prefix = "[", postfix = "]") { it.toString() }

    private fun jsonString(value: String): String = buildString(value.length + 2) {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u%04x".format(ch.code))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }
}

private sealed interface BackupJsonValue {
    data class Str(val value: String) : BackupJsonValue
    data class Num(val value: Double) : BackupJsonValue
    data class Bool(val value: Boolean) : BackupJsonValue
    data class Obj(val fields: Map<String, BackupJsonValue>) : BackupJsonValue
    data class Arr(val items: List<BackupJsonValue>) : BackupJsonValue
    data object Null : BackupJsonValue
}

private fun Map<String, BackupJsonValue>.stringValue(key: String): String =
    (this[key] as? BackupJsonValue.Str)?.value ?: ""

private fun Map<String, BackupJsonValue>.intValue(key: String, default: Int): Int {
    val value = (this[key] as? BackupJsonValue.Num)?.value ?: return default
    return if (value.isFinite() &&
        value % 1.0 == 0.0 &&
        value in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()
    ) value.toInt() else default
}

private fun Map<String, BackupJsonValue>.longValue(key: String, default: Long): Long {
    val value = (this[key] as? BackupJsonValue.Num)?.value ?: return default
    return if (value.isFinite() &&
        value % 1.0 == 0.0 &&
        value >= Long.MIN_VALUE.toDouble() &&
        value <= Long.MAX_VALUE.toDouble()
    ) value.toLong() else default
}

private fun Map<String, BackupJsonValue>.doubleValue(key: String, default: Double): Double =
    (this[key] as? BackupJsonValue.Num)?.value?.takeIf { it.isFinite() } ?: default

private fun Map<String, BackupJsonValue>.boolValue(key: String, default: Boolean): Boolean =
    (this[key] as? BackupJsonValue.Bool)?.value ?: default

private class BackupJsonParser(private val src: String) {
    private var pos = 0

    init {
        require(src.length <= 12 * 1024 * 1024) {
            "Backup JSON exceeds the maximum allowed size."
        }
    }

    fun parseObject(): Map<String, BackupJsonValue> {
        skipWhitespace()
        val obj = readObject(0)
        skipWhitespace()
        require(pos == src.length) { "Unexpected trailing content in backup JSON" }
        return obj.fields
    }

    private fun readValue(depth: Int): BackupJsonValue {
        require(depth <= 64) { "Backup JSON nesting is too deep." }
        skipWhitespace()
        if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (val ch = src[pos]) {
            '{' -> readObject(depth)
            '[' -> readArray(depth)
            '"' -> BackupJsonValue.Str(readString())
            't', 'f' -> readBoolean()
            'n' -> {
                require(src.startsWith("null", pos)) { "Invalid token at $pos" }
                pos += 4
                BackupJsonValue.Null
            }
            '-', in '0'..'9' -> readNumber()
            else -> throw IllegalArgumentException("Unexpected character '$ch' at $pos")
        }
    }

    private fun readObject(depth: Int): BackupJsonValue.Obj {
        require(depth <= 64) { "Backup JSON nesting is too deep." }
        requireChar('{')
        val fields = LinkedHashMap<String, BackupJsonValue>()
        skipWhitespace()
        if (pos < src.length && src[pos] == '}') {
            pos++
            return BackupJsonValue.Obj(fields)
        }
        while (true) {
            skipWhitespace()
            val key = readString()
            require(fields.size < 128) { "Too many fields in backup JSON object." }
            require(!fields.containsKey(key)) { "Duplicate key in backup JSON object." }
            skipWhitespace()
            requireChar(':')
            val value = readValue(depth + 1)
            fields[key] = value
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unterminated object")
            when (src[pos]) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return BackupJsonValue.Obj(fields)
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
            }
        }
    }

    private fun readArray(depth: Int): BackupJsonValue.Arr {
        require(depth <= 64) { "Backup JSON nesting is too deep." }
        requireChar('[')
        val items = ArrayList<BackupJsonValue>()
        skipWhitespace()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return BackupJsonValue.Arr(items)
        }
        while (true) {
            require(items.size < 7_000) { "Too many values in backup JSON array." }
            items.add(readValue(depth + 1))
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unterminated array")
            when (src[pos]) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return BackupJsonValue.Arr(items)
                }
                else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
            }
        }
    }

    private fun readString(): String {
        requireChar('"')
        val out = StringBuilder()
        while (pos < src.length) {
            val ch = src[pos++]
            when (ch) {
                '"' -> return out.toString()
                '\\' -> {
                    if (pos >= src.length) throw IllegalArgumentException("Unterminated string escape")
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> out.append(esc)
                        'b' -> out.append('\\b')
                        'f' -> out.append('\\u000C')
                        'n' -> out.append('\\n')
                        'r' -> out.append('\\r')
                        't' -> out.append('\\t')
                        'u' -> {
                            require(pos + 4 <= src.length) { "Invalid unicode escape" }
                            val codeUnit = src.substring(pos, pos + 4).toIntOrNull(16)
                                ?: throw IllegalArgumentException("Invalid unicode escape")
                            out.append(codeUnit.toChar())
                            pos += 4
                        }
                        else -> throw IllegalArgumentException("Invalid escape sequence.")
                    }
                }
                else -> {
                    require(ch.code >= 0x20) { "Unescaped control character in JSON string." }
                    out.append(ch)
                }
            }
            require(out.length <= 200_000) { "A backup JSON string is too long." }
        }
        throw IllegalArgumentException("Unterminated string literal")
    }

    private fun readBoolean(): BackupJsonValue.Bool {
        return when {
            src.startsWith("true", pos) -> {
                pos += 4
                BackupJsonValue.Bool(true)
            }
            src.startsWith("false", pos) -> {
                pos += 5
                BackupJsonValue.Bool(false)
            }
            else -> throw IllegalArgumentException("Invalid boolean at $pos")
        }
    }

    private fun readNumber(): BackupJsonValue.Num {
        val start = pos
        while (pos < src.length && src[pos] in "-+0123456789.eE") pos++
        val raw = src.substring(start, pos)
        require(raw.matches(Regex("^-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?$"))) {
            "Invalid JSON number at index $start."
        }
        val parsed = raw.toDoubleOrNull()
            ?: throw IllegalArgumentException("Invalid JSON number at index $start.")
        require(parsed.isFinite()) { "Non-finite JSON number is not allowed." }
        return BackupJsonValue.Num(parsed)
    }

    private fun skipWhitespace() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }

    private fun requireChar(expected: Char) {
        if (pos >= src.length || src[pos] != expected) {
            throw IllegalArgumentException("Expected '$expected' at $pos")
        }
        pos++
    }
}
