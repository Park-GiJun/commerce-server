package com.gijun.commerce.client.core.gateway

class JsonFormatException(
    message: String,
) : RuntimeException(message)

class JsonReader private constructor(
    private val text: String,
) {
    private var at = 0

    private fun fail(what: String): Nothing = throw JsonFormatException("$what (위치 $at)")

    private fun skipBlank() {
        while (at < text.length && text[at] in BLANK) at++
    }

    private fun expect(char: Char) {
        if (at >= text.length || text[at] != char) fail("'$char' 가 와야 한다")
        at++
    }

    private fun value(): Any? {
        skipBlank()
        if (at >= text.length) fail("값이 없다")
        return when (text[at]) {
            '{' -> obj()
            '[' -> array()
            '"' -> string()
            't' -> literal("true", true)
            'f' -> literal("false", false)
            'n' -> literal("null", null)
            else -> number()
        }
    }

    private fun literal(
        word: String,
        result: Any?,
    ): Any? {
        if (!text.startsWith(word, at)) fail("모르는 값")
        at += word.length
        return result
    }

    private fun obj(): Map<String, Any?> {
        expect('{')
        val result = LinkedHashMap<String, Any?>()
        skipBlank()
        if (at < text.length && text[at] == '}') {
            at++
            return result
        }
        while (true) {
            skipBlank()
            val key = string()
            skipBlank()
            expect(':')
            result[key] = value()
            skipBlank()
            if (at < text.length && text[at] == ',') {
                at++
                continue
            }
            expect('}')
            return result
        }
    }

    private fun array(): List<Any?> {
        expect('[')
        val result = ArrayList<Any?>()
        skipBlank()
        if (at < text.length && text[at] == ']') {
            at++
            return result
        }
        while (true) {
            result += value()
            skipBlank()
            if (at < text.length && text[at] == ',') {
                at++
                continue
            }
            expect(']')
            return result
        }
    }

    private fun string(): String {
        expect('"')
        val result = StringBuilder()
        while (true) {
            if (at >= text.length) fail("문자열이 닫히지 않았다")
            val char = text[at++]
            when (char) {
                '"' -> return result.toString()
                '\\' -> result.append(escaped())
                else -> result.append(char)
            }
        }
    }

    private fun escaped(): Char {
        if (at >= text.length) fail("이스케이프가 끊겼다")
        return when (val char = text[at++]) {
            '"', '\\', '/' -> char
            'b' -> '\b'
            'f' -> '\u000C'
            'n' -> '\n'
            'r' -> '\r'
            't' -> '\t'
            'u' -> {
                if (at + UNICODE_DIGITS > text.length) fail("유니코드 이스케이프가 끊겼다")
                val code = text.substring(at, at + UNICODE_DIGITS).toIntOrNull(RADIX_HEX) ?: fail("유니코드 이스케이프가 틀렸다")
                at += UNICODE_DIGITS
                code.toChar()
            }
            else -> fail("모르는 이스케이프")
        }
    }

    private fun number(): Any {
        val start = at
        while (at < text.length && text[at] in NUMBER_CHARS) at++
        val raw = text.substring(start, at)
        return raw.toLongOrNull() ?: raw.toDoubleOrNull() ?: fail("모르는 값")
    }

    companion object {
        private const val BLANK = " \t\r\n"
        private const val NUMBER_CHARS = "+-0123456789.eE"
        private const val UNICODE_DIGITS = 4
        private const val RADIX_HEX = 16

        fun parse(text: String): Any? {
            val reader = JsonReader(text)
            val result = reader.value()
            reader.skipBlank()
            if (reader.at != text.length) reader.fail("값 뒤에 글자가 남았다")
            return result
        }
    }
}
