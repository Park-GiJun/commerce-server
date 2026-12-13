package com.gijun.commerce.display.domain.display.service

import com.gijun.commerce.display.domain.display.vo.AdminDisplayCursor
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Base64

object AdminDisplayCursorCodec {
    private const val SEPARATOR = "|"
    private const val PARTS = 3

    fun encode(cursor: AdminDisplayCursor): String {
        val plain = listOf(cursor.kind.name, cursor.createdAt.toString(), cursor.id).joinToString(SEPARATOR)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(plain.toByteArray(Charsets.UTF_8))
    }

    fun decode(
        raw: String,
        kind: AdminDisplayCursor.Kind,
    ): AdminDisplayCursor {
        val parts =
            try {
                String(Base64.getUrlDecoder().decode(raw), Charsets.UTF_8).split(SEPARATOR)
            } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException("풀 수 없는 커서다", e)
            }
        require(parts.size == PARTS) { "풀 수 없는 커서다" }
        val (cursorKind, createdAt, id) = parts
        require(cursorKind == kind.name) { "다른 목록의 커서다: $cursorKind" }
        return AdminDisplayCursor(kind, instantOf(createdAt), id)
    }

    private fun instantOf(key: String): Instant =
        try {
            Instant.parse(key)
        } catch (e: DateTimeParseException) {
            throw IllegalArgumentException("풀 수 없는 커서다", e)
        }
}
