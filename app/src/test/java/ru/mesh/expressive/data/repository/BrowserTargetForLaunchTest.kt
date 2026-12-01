package ru.mesh.expressive.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowserTargetForLaunchTest {

    @Test
    fun `keeps a direct URL unchanged`() {
        val url = "https://uchebnik.mos.ru/cms/materials/abc/launch"

        assertEquals(url, browserTargetForLaunch(url))
    }

    @Test
    fun `unwraps school launcher activity_url for the browser`() {
        val target = "https://uchebnik.mos.ru/cms/materials/abc/launch"
        val launcher = "https://school.mos.ru/api/launcher/v1/launch?activity_url=" +
            java.net.URLEncoder.encode(target, "UTF-8")

        assertEquals(target, browserTargetForLaunch(launcher))
    }

    @Test
    fun `decodes an activity_url containing its own query parameters`() {
        val target = "https://uchebnik.mos.ru/cms/materials/abc/launch?registration=1&from=diary"
        val launcher = "https://school.mos.ru/api/launcher/v1/launch?activity_url=" +
            java.net.URLEncoder.encode(target, "UTF-8")

        assertEquals(target, browserTargetForLaunch(launcher))
    }

    @Test
    fun `falls back to the launcher when activity_url is not an absolute web URL`() {
        val launcher = "https://school.mos.ru/api/launcher/v1/launch?activity_url=%2Fcms%2Fmaterials%2Fabc%2Flaunch"

        assertEquals(launcher, browserTargetForLaunch(launcher))
    }

    @Test
    fun `falls back to the launcher when activity_url is malformed`() {
        val launcher = "https://school.mos.ru/api/launcher/v1/launch?activity_url=%E0%A4%A"

        assertEquals(launcher, browserTargetForLaunch(launcher))
    }
}