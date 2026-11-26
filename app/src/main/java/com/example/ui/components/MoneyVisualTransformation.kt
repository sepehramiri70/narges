package com.example.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.domain.JalaliCalendar

/**
 * Normalizes Persian/Arabic numerals to ASCII digits and strips any non-digit characters.
 */
fun sanitizeMoneyDigits(input: String, maxDigits: Int = 11): String {
    return JalaliCalendar.toEnglishDigits(input)
        .filter { it.isDigit() }
        .take(maxDigits)
}

/**
 * Formats numeric money inputs with 3-digit thousand separators (e.g. 15000000 -> ۱۵,۰۰۰,۰۰۰)
 * while maintaining exact, crash-safe cursor offset mapping for editing, backspace, and paste.
 */
class ThousandSeparatorVisualTransformation(
    private val usePersianDigits: Boolean = true,
    private val separator: Char = ','
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val origLen = raw.length
        val out = StringBuilder(origLen + origLen / 3)
        val origToTrans = IntArray(origLen + 1)
        val transToOrigList = ArrayList<Int>(origLen + origLen / 3 + 1)

        for (i in 0 until origLen) {
            if (i > 0 && (origLen - i) % 3 == 0) {
                origToTrans[i] = out.length
                out.append(separator)
                transToOrigList.add(i)
            } else {
                origToTrans[i] = out.length
            }

            val ch = raw[i]
            val displayChar = if (usePersianDigits) toPersianDigitChar(ch) else ch
            out.append(displayChar)
            transToOrigList.add(i)
        }

        origToTrans[origLen] = out.length
        transToOrigList.add(origLen)

        val transLen = out.length
        val transToOrig = transToOrigList.toIntArray()

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, origLen)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, transLen)]
            }
        }

        return TransformedText(AnnotatedString(out.toString()), mapping)
    }

    private fun toPersianDigitChar(ch: Char): Char = when (ch) {
        '0' -> '۰'
        '1' -> '۱'
        '2' -> '۲'
        '3' -> '۳'
        '4' -> '۴'
        '5' -> '۵'
        '6' -> '۶'
        '7' -> '۷'
        '8' -> '۸'
        '9' -> '۹'
        else -> ch
    }
}
