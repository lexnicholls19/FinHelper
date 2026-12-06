package com.lexnicholls.finhelper.util

import androidx.compose.ui.text.AnnotatedString
import kotlin.test.Test
import kotlin.test.assertEquals

class ColombianCurrencyVisualTransformationTest {

    @Test
    fun testColombianCurrencyFormatting() {
        val format = { digits: String ->
            ColombianCurrencyVisualTransformation.formatColombianCurrencyString(digits)
        }

        assertEquals("", format(""))
        assertEquals("500", format("500"))
        assertEquals("1.000", format("1000"))
        assertEquals("100.000", format("100000"))
        assertEquals("1'600.000", format("1600000"))
        assertEquals("12'500.000", format("12500000"))
        assertEquals("1.000'000.000", format("1000000000"))
    }

    @Test
    fun testOffsetMappingCorrectnessAndBoundarySafety() {
        val transformation = ColombianCurrencyVisualTransformation()

        val testCases = listOf("", "500", "1000", "100000", "1600000", "12500000")

        for (digits in testCases) {
            val transformedText = transformation.filter(AnnotatedString(digits))
            val mapping = transformedText.offsetMapping
            val formatted = transformedText.text.text

            val origLen = digits.length
            val transLen = formatted.length

            // Verify bounds for originalToTransformed
            for (offset in -2..(origLen + 5)) {
                val transOffset = mapping.originalToTransformed(offset)
                assertTrue(
                    transOffset in 0..transLen,
                    "originalToTransformed($offset) for '$digits' returned $transOffset outside 0..$transLen"
                )
            }

            // Verify bounds for transformedToOriginal
            for (offset in -2..(transLen + 5)) {
                val origOffset = mapping.transformedToOriginal(offset)
                assertTrue(
                    origOffset in 0..origLen,
                    "transformedToOriginal($offset) for '$formatted' returned $origOffset outside 0..$origLen"
                )
            }

            // Verify endpoints
            assertEquals(0, mapping.originalToTransformed(0))
            assertEquals(transLen, mapping.originalToTransformed(origLen))
            assertEquals(0, mapping.transformedToOriginal(0))
            assertEquals(origLen, mapping.transformedToOriginal(transLen))
        }
    }

    private fun assertTrue(condition: Boolean, message: String) {
        kotlin.test.assertTrue(condition, message)
    }
}
