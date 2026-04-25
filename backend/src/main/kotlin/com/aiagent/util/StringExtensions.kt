package com.aiagent.util

/**
 * Возвращает строку, обрезанную до [maxLength] символов с добавлением [suffix],
 * если она длиннее. Иначе возвращает строку без изменений.
 */
fun String.ellipsize(maxLength: Int, suffix: String = "..."): String =
    if (length > maxLength) take(maxLength) + suffix else this
