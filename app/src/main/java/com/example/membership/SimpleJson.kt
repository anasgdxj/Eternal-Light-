package com.example.membership

internal sealed interface SimpleJsonValue {
    data class Str(val value: String) : SimpleJsonValue
    data class Num(val value: Double) : SimpleJsonValue
    data class Bool(val value: Boolean) : SimpleJsonValue
    data class Obj(val fields: Map<String, SimpleJsonValue>) : SimpleJsonValue
    data class Arr(val items: List<SimpleJsonValue>) : SimpleJsonValue
    data object Null : SimpleJsonValue
}

internal typealias SimpleJsonObj = Map<String, SimpleJsonValue>

internal fun SimpleJsonObj.optObj(key: String): SimpleJsonObj? =
    (this[key] as? SimpleJsonValue.Obj)?.fields

internal fun SimpleJsonObj.optArr(key: String): List<SimpleJsonValue> =
    (this[key] as? SimpleJsonValue.Arr)?.items ?: emptyList()

internal fun SimpleJsonObj.optString(key: String, default: String = ""): String =
    (this[key] as? SimpleJsonValue.Str)?.value ?: default

internal fun SimpleJsonObj.optStringOrNull(key: String): String? =
    (this[key] as? SimpleJsonValue.Str)?.value?.takeIf { it.isNotBlank() }

internal fun SimpleJsonObj.optIntOrNull(key: String): Int? =
    (this[key] as? SimpleJsonValue.Num)?.value?.toInt()

internal fun SimpleJsonObj.optInt(key: String, default: Int = 0): Int =
    optIntOrNull(key) ?: default

internal fun SimpleJsonObj.optBool(key: String, default: Boolean = false): Boolean =
    (this[key] as? SimpleJsonValue.Bool)?.value ?: default

internal object SimpleJson {
    fun parseObject(src: String): SimpleJsonObj {
        if (src.isBlank()) return emptyMap()
        return SimpleJsonParser(src).parseObject()
    }

    fun quote(value: String): String = buildString {
        append('"')
        for (ch in value) {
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

    fun intArray(values: List<Int>): String =
        values.joinToString(prefix = "[", postfix = "]", separator = ",") { it.toString() }

    fun stringArray(values: List<String>): String =
        values.joinToString(prefix = "[", postfix = "]", separator = ",") { quote(it) }
}

private class SimpleJsonParser(private val src: String) {
    private var pos = 0

    fun parseObject(): SimpleJsonObj {
        skipWhitespace()
        val obj = readObject()
        skipWhitespace()
        require(pos == src.length) { "Unexpected trailing content in JSON" }
        return obj.fields
    }

    private fun readValue(): SimpleJsonValue {
        skipWhitespace()
        if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (val ch = src[pos]) {
            '{' -> readObject()
            '[' -> readArray()
            '"' -> SimpleJsonValue.Str(readString())
            't', 'f' -> readBoolean()
            'n' -> {
                require(src.startsWith("null", pos)) { "Invalid token at $pos" }
                pos += 4
                SimpleJsonValue.Null
            }
            '-', in '0'..'9' -> readNumber()
            else -> throw IllegalArgumentException("Unexpected character '$ch' at $pos")
        }
    }

    private fun readObject(): SimpleJsonValue.Obj {
        requireChar('{')
        val fields = LinkedHashMap<String, SimpleJsonValue>()
        skipWhitespace()
        if (pos < src.length && src[pos] == '}') {
            pos++
            return SimpleJsonValue.Obj(fields)
        }
        while (true) {
            skipWhitespace()
            val key = readString()
            skipWhitespace()
            requireChar(':')
            fields[key] = readValue()
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unterminated object")
            when (src[pos]) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return SimpleJsonValue.Obj(fields)
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
            }
        }
    }

    private fun readArray(): SimpleJsonValue.Arr {
        requireChar('[')
        val items = ArrayList<SimpleJsonValue>()
        skipWhitespace()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return SimpleJsonValue.Arr(items)
        }
        while (true) {
            items.add(readValue())
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unterminated array")
            when (src[pos]) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return SimpleJsonValue.Arr(items)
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
                    if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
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

    private fun readBoolean(): SimpleJsonValue.Bool = when {
        src.startsWith("true", pos) -> {
            pos += 4
            SimpleJsonValue.Bool(true)
        }
        src.startsWith("false", pos) -> {
            pos += 5
            SimpleJsonValue.Bool(false)
        }
        else -> throw IllegalArgumentException("Invalid boolean at $pos")
    }

    private fun readNumber(): SimpleJsonValue.Num {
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
        return SimpleJsonValue.Num(parsed)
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
