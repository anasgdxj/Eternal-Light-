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

    fun encodeToJson(
        prefs: UserPreferencesState,
        journalEntries: List<JournalEntryEntity>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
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
        }
    }

    fun decodeFromJson(rawJson: String): Result<NoorBackupPayload> = runCatching {
        val root = BackupJsonParser(rawJson).parseObject()
        val appId = (root["app"] as? BackupJsonValue.Str)?.value
        require(appId == "NoorAlAbad") {
            "الملف المختار ليس نسخة احتياطية صالحة من نُور الأَبَد."
        }

        val schemaVersion = root.intValue("schemaVersion", 1).coerceAtLeast(1)

        val bookmarkedAyahKeys = buildSet {
            val arr = (root["bookmarkedAyahKeys"] as? BackupJsonValue.Arr)?.items.orEmpty()
            arr.forEach { item ->
                val raw = (item as? BackupJsonValue.Str)?.value?.trim().orEmpty()
                val parts = raw.split(":")
                val surahId = parts.getOrNull(0)?.toIntOrNull()
                val ayahNum = parts.getOrNull(1)?.toIntOrNull()
                if (surahId != null && surahId in 1..114 && ayahNum != null && ayahNum >= 1) {
                    add("$surahId:$ayahNum")
                }
            }
        }

        val favoriteSurahIds = parseIntSet(root["favoriteSurahIds"] as? BackupJsonValue.Arr, 1..114)
        val favoriteAsmaIds = parseIntSet(root["favoriteAsmaIds"] as? BackupJsonValue.Arr, 1..99)
        val completedJuz = parseIntSet(root["completedKhatmahJuz"] as? BackupJsonValue.Arr, 1..30)

        val entries = buildList {
            val arr = (root["journalEntries"] as? BackupJsonValue.Arr)?.items.orEmpty()
            arr.forEach { item ->
                val obj = (item as? BackupJsonValue.Obj)?.fields ?: return@forEach
                val body = obj.stringValue("body").trim()
                if (body.isEmpty()) return@forEach
                val title = obj.stringValue("title").trim().ifEmpty { "خاطرة مستعادة" }
                val rawMood = obj.stringValue("moodKey")
                val safeMood = ReflectionMood.entries.firstOrNull { it.name == rawMood }?.name
                    ?: ReflectionMood.CONTEMPLATION.name
                val hijri = obj.stringValue("hijriDate").trim()
                val createdAt = obj.longValue("createdAtMillis", System.currentTimeMillis())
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
            exportedAtMillis = root.longValue("exportedAtMillis", System.currentTimeMillis()),
            lastReadSurahId = root.intValue("lastReadSurahId", 1).coerceIn(1, 114),
            lastReadAyahNumber = root.intValue("lastReadAyahNumber", 1).coerceAtLeast(1),
            quranFontSizeSp = root.doubleValue("quranFontSizeSp", 24.0).toFloat().coerceIn(18f, 36f),
            quranContinuousMushafMode = root.boolValue("quranContinuousMushafMode", true),
            quranSepiaMode = root.boolValue("quranSepiaMode", false),
            bookmarkedAyahKeys = bookmarkedAyahKeys,
            favoriteSurahIds = favoriteSurahIds,
            favoriteAsmaIds = favoriteAsmaIds,
            selectedDhikrId = root.stringValue("selectedDhikrId").ifBlank { "subhanallah" },
            dhikrLifetimeCount = root.intValue("dhikrLifetimeCount", 0).coerceAtLeast(0),
            khatmahTargetDays = root.intValue("khatmahTargetDays", 30).coerceIn(7, 90),
            completedKhatmahJuz = completedJuz,
            journalEntries = entries
        )
    }

    private fun parseIntSet(array: BackupJsonValue.Arr?, validRange: IntRange): Set<Int> {
        if (array == null) return emptySet()
        return buildSet {
            array.items.forEach { element ->
                val number = (element as? BackupJsonValue.Num)?.value?.toInt()
                if (number != null && number in validRange) add(number)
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

private fun Map<String, BackupJsonValue>.intValue(key: String, default: Int): Int =
    (this[key] as? BackupJsonValue.Num)?.value?.toInt() ?: default

private fun Map<String, BackupJsonValue>.longValue(key: String, default: Long): Long =
    (this[key] as? BackupJsonValue.Num)?.value?.toLong() ?: default

private fun Map<String, BackupJsonValue>.doubleValue(key: String, default: Double): Double =
    (this[key] as? BackupJsonValue.Num)?.value ?: default

private fun Map<String, BackupJsonValue>.boolValue(key: String, default: Boolean): Boolean =
    (this[key] as? BackupJsonValue.Bool)?.value ?: default

private class BackupJsonParser(private val src: String) {
    private var pos = 0

    fun parseObject(): Map<String, BackupJsonValue> {
        skipWhitespace()
        val obj = readObject()
        skipWhitespace()
        require(pos == src.length) { "Unexpected trailing content in backup JSON" }
        return obj.fields
    }

    private fun readValue(): BackupJsonValue {
        skipWhitespace()
        if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (val ch = src[pos]) {
            '{' -> readObject()
            '[' -> readArray()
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

    private fun readObject(): BackupJsonValue.Obj {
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
            skipWhitespace()
            requireChar(':')
            val value = readValue()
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

    private fun readArray(): BackupJsonValue.Arr {
        requireChar('[')
        val items = ArrayList<BackupJsonValue>()
        skipWhitespace()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return BackupJsonValue.Arr(items)
        }
        while (true) {
            items.add(readValue())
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
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000C')
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        't' -> out.append('\t')
                        'u' -> {
                            require(pos + 4 <= src.length) { "Invalid unicode escape" }
                            out.append(src.substring(pos, pos + 4).toInt(16).toChar())
                            pos += 4
                        }
                        else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                    }
                }
                else -> out.append(ch)
            }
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
        if (src[pos] == '-') pos++
        while (pos < src.length && src[pos] in '0'..'9') pos++
        if (pos < src.length && src[pos] == '.') {
            pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
        }
        if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
            pos++
            if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
        }
        val raw = src.substring(start, pos)
        val parsed = raw.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number '$raw'")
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
