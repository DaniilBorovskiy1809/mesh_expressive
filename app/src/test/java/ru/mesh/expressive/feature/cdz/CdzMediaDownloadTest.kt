package ru.mesh.expressive.feature.cdz

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CdzMediaDownloadTest {

    @Test
    fun `direct video file url is used before metadata`() {
        val block = JSONObject()
            .put("file_url", "/storage/video/lesson.mp4")

        assertEquals(
            "https://uchebnik.mos.ru/storage/video/lesson.mp4",
            cdzDirectVideoUrl(block)
        )
    }

    @Test
    fun `relative video url is detected only by video extension`() {
        val video = JSONObject().put("relative_url", "media/lesson.webm?token=1")
        val page = JSONObject().put("relative_url", "/cms/materials/lesson/view")

        assertEquals(
            "https://uchebnik.mos.ru/media/lesson.webm?token=1",
            cdzDirectVideoUrl(video)
        )
        assertEquals("", cdzDirectVideoUrl(page))
    }

    @Test
    fun `material ids include atomic id and uuid from links without duplicates`() {
        val uuid = "0f1e2d3c-4b5a-6978-8796-a5b4c3d2e1f0"
        val block = JSONObject()
            .put("atomic_id", uuid)
            .put("relative_url", "/cms/materials/$uuid/view")

        assertEquals(listOf(uuid), cdzMediaIdCandidates(block))
    }

    @Test
    fun `metadata resolves direct video url from custom meta`() {
        val metadata = JSONObject()
            .put("custom_meta", JSONObject()
                .put("file_url", "/storage/video/lesson.mp4")
                .put("content_type", "video/mp4"))

        assertEquals(
            "https://uchebnik.mos.ru/storage/video/lesson.mp4",
            cdzVideoUrlFromMetadata(metadata)
        )
    }

    @Test
    fun `metadata image is not treated as video`() {
        val metadata = JSONObject()
            .put("custom_meta", JSONObject()
                .put("file_url", "/storage/image/cover.png")
                .put("content_type", "image/png"))

        assertNull(cdzVideoUrlFromMetadata(metadata))
    }

    @Test
    fun `download name keeps extension and removes unsafe characters`() {
        val block = JSONObject().put("description", "Урок: дроби/тест")

        assertEquals(
            "Урок_ дроби_тест.webm",
            cdzVideoDownloadName(block, "https://uchebnik.mos.ru/storage/lesson.webm")
        )
    }
}
