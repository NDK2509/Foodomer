package com.example.foodomer.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.util.Locale

/**
 * Formats an integer using dot thousand separators (e.g., `12500` -> `"12.500"`).
 */
fun Int.thousandGroupByDot(): String {
    return String.format(Locale.US, "%,d", this).replace(",", ".")
}

/**
 * [VisualTransformation] that groups digit sequences into thousands separated by `.`
 * (e.g., `"55000"` -> `"55.000"`) while keeping underlying raw digits intact.
 */
object ThousandDotVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty() || !raw.all { it.isDigit() }) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val n = raw.length
        val out = StringBuilder(n + n / 3)
        val origToTrans = IntArray(n + 1)
        val maxDots = (n - 1) / 3
        val transToOrig = IntArray(n + maxDots + 1)

        for (i in 0 until n) {
            origToTrans[i] = out.length
            transToOrig[out.length] = i
            out.append(raw[i])
            val remaining = n - 1 - i
            if (i < n - 1 && remaining % 3 == 0) {
                transToOrig[out.length] = i + 1
                out.append('.')
            }
        }
        origToTrans[n] = out.length
        transToOrig[out.length] = n

        val outLen = out.length
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, n)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, outLen)]
            }
        }
        return TransformedText(AnnotatedString(out.toString()), mapping)
    }
}
