package com.lexnicholls.finhelper.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

class ColombianCurrencyVisualTransformation : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        if (original.isEmpty()) {
            return TransformedText(AnnotatedString(""), emptyMapping)
        }

        val digits = original.filter { it.isDigit() }
        if (digits.isEmpty()) {
            return TransformedText(AnnotatedString(""), emptyMapping)
        }

        val formatted = formatColombianCurrencyString(digits)
        val offsetMapping = createOffsetMapping(digits, formatted)

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }

    companion object {
        private val emptyMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = 0
            override fun transformedToOriginal(offset: Int): Int = 0
        }

        fun formatColombianCurrencyString(digits: String): String {
            if (digits.isEmpty()) return ""
            val len = digits.length
            val sb = StringBuilder()

            for (i in 0 until len) {
                sb.append(digits[i])
                val remainingFromRight = len - 1 - i
                if (remainingFromRight > 0 && remainingFromRight % 3 == 0) {
                    val groupsOfThree = remainingFromRight / 3
                    if (groupsOfThree % 2 == 1) {
                        sb.append('.')
                    } else {
                        sb.append('\'')
                    }
                }
            }

            return sb.toString()
        }

        fun createOffsetMapping(original: String, transformed: String): OffsetMapping {
            val origLen = original.length
            val transLen = transformed.length

            val origToTrans = IntArray(origLen + 1)
            val transToOrig = IntArray(transLen + 1)

            var transIdx = 0
            for (origIdx in 0 until origLen) {
                origToTrans[origIdx] = transIdx
                transToOrig[transIdx] = origIdx

                transIdx++

                if (transIdx < transLen && (transformed[transIdx] == '.' || transformed[transIdx] == '\'')) {
                    transToOrig[transIdx] = origIdx + 1
                    transIdx++
                }
            }

            origToTrans[origLen] = transLen
            transToOrig[transLen] = origLen

            return object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int {
                    val clamped = offset.coerceIn(0, origLen)
                    return origToTrans[clamped].coerceIn(0, transLen)
                }

                override fun transformedToOriginal(offset: Int): Int {
                    val clamped = offset.coerceIn(0, transLen)
                    return transToOrig[clamped].coerceIn(0, origLen)
                }
            }
        }
    }
}
