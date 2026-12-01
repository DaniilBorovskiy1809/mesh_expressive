package ru.mesh.expressive.data.repository

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LrsMaterialResultsParserTest {

    @Test
    fun `parseLrsResultsMap picks best attempt and maps status`() {
        val json = """
            {
              "content": [
                {
                  "context": { "material_id": "mat-1" },
                  "status": 2,
                  "recommended_mark": 2,
                  "recommended_mark_scale": 4
                },
                {
                  "context": { "material_id": "mat-1" },
                  "status": 2,
                  "recommended_mark": 4,
                  "recommended_mark_scale": 4
                },
                {
                  "context": { "material_id": "mat-2" },
                  "status": 1,
                  "recommended_mark": null,
                  "recommended_mark_scale": null
                }
              ],
              "last": true
            }
        """.trimIndent()

        val parsed = parseLrsResultsMap(JsonParser.parseString(json))
        assertEquals(2, parsed.size)

        val mat1 = parsed["mat-1"]!!
        assertTrue(mat1.isDone)
        assertFalse(mat1.needsReview)
        assertEquals("4/4", mat1.scoreText)

        val mat2 = parsed["mat-2"]!!
        assertFalse(mat2.isDone)
        assertTrue(mat2.needsReview)
        assertEquals(null, mat2.scoreText)
    }

    @Test
    fun `parseLrsResultsMap keeps a native result URL from a saved attempt`() {
        val json = """
            {
              "content": [
                {
                  "context": { "material_id": "mat-1" },
                  "status": 2,
                  "recommended_mark": 2,
                  "recommended_mark_scale": 4,
                  "url_details": "https://uchebnik.mos.ru/exam/challenge/10/attempt/20"
                },
                {
                  "context": { "material_id": "mat-1" },
                  "status": 2,
                  "recommended_mark": 4,
                  "recommended_mark_scale": 4
                },
                {
                  "context": { "material_id": "mat-2" },
                  "status": 2,
                  "recommended_mark": 4,
                  "recommended_mark_scale": 4,
                  "url_details": "https://evil.example/exam/challenge/1/attempt/2"
                }
              ]
            }
        """.trimIndent()

        val parsed = parseLrsResultsMap(JsonParser.parseString(json))

        assertEquals(
            "https://uchebnik.mos.ru/exam/challenge/10/attempt/20",
            parsed["mat-1"]?.resultUrl
        )
        assertEquals(null, parsed["mat-2"]?.resultUrl)
    }
}
