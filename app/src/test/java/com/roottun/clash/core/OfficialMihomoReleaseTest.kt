package com.roottun.clash.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficialMihomoReleaseTest {

    private val hashArm = "a".repeat(64)
    private val hashX86 = "b".repeat(64)
    private val armName = "mihomo-android-arm64-v8-v1.19.35.gz"
    private val x86Name = "mihomo-android-amd64-v1.19.35.gz"

    private fun apiJson(assets: String) = JSONObject(
        """
        {
          "tag_name": "v1.19.35",
          "draft": false,
          "prerelease": false,
          "assets": [$assets]
        }
        """.trimIndent(),
    )

    private fun assetJson(name: String, url: String, state: String = "uploaded", digest: String? = null, size: Long = 1234) = buildString {
        append("""{"name":"$name","browser_download_url":"$url","state":"$state","size":$size""")
        if (digest != null) append(""","digest":"$digest"""")
        append("}")
    }

    @Test
    fun apiReleaseSelectsAssetsByAbi() {
        val base = "https://github.com/MetaCubeX/mihomo/releases/download/v1.19.35"
        val json = apiJson(
            listOf(
                assetJson(armName, "$base/$armName", digest = "sha256:$hashArm", size = 20_800_000),
                assetJson(x86Name, "$base/$x86Name", digest = "sha256:$hashX86", size = 21_000_000),
                // 未上传完成与缺少摘要的条目都应被忽略
                assetJson("mihomo-android-arm64-v8-v1.19.35.gz.sig", "$base/x", state = "starting", digest = "sha256:$hashArm"),
                assetJson("source.zip", "$base/source.zip"),
            ).joinToString(","),
        )
        val release = OfficialMihomoRelease.parseApiRelease(json)
        assertEquals("v1.19.35", release.tag)
        assertTrue(release.fromApi)
        val arm = OfficialMihomoRelease.select(release, "arm64-v8a")
        assertEquals("$base/$armName", arm.url)
        assertEquals(hashArm, arm.hash)
        assertEquals(20_800_000L, arm.size)
        val x86 = OfficialMihomoRelease.select(release, "x86_64")
        assertEquals("$base/$x86Name", x86.url)
        assertEquals(hashX86, x86.hash)
    }

    @Test
    fun apiReleaseRejectsDraftOrMalformedTag() {
        val draft = apiJson(assetJson(armName, "https://github.com/x/$armName", digest = "sha256:$hashArm")).apply {
            put("draft", true)
        }
        assertTrue(runCatching { OfficialMihomoRelease.parseApiRelease(draft) }.isFailure)
        val badTag = apiJson(assetJson(armName, "https://github.com/x/$armName", digest = "sha256:$hashArm")).apply {
            put("tag_name", "v1.19.35-beta.1")
        }
        assertTrue(runCatching { OfficialMihomoRelease.parseApiRelease(badTag) }.isFailure)
    }

    @Test
    fun selectRejectsForeignAssetHost() {
        val json = apiJson(
            assetJson(armName, "https://evil.example.com/$armName", digest = "sha256:$hashArm"),
        )
        val release = OfficialMihomoRelease.parseApiRelease(json)
        assertTrue(runCatching { OfficialMihomoRelease.select(release, "arm64-v8a") }.isFailure)
    }

    @Test
    fun webAssetsPageIsParsedWithoutApiSize() {
        val html = """
            <li data-view-component="true" class="Box-row">
              <span><a href="/MetaCubeX/mihomo/releases/download/v1.19.35/$armName" rel="nofollow">
                <span class="text-bold">$armName</span></a></span>
              <span class="Truncate-text">sha256:$hashArm</span>
              <span>20.8 MB</span>
            </li>
            <li data-view-component="true" class="Box-row">
              <span><a href="/MetaCubeX/mihomo/releases/download/v1.19.35/$x86Name" rel="nofollow">
                <span class="text-bold">$x86Name</span></a></span>
              <span class="Truncate-text">sha256:$hashX86</span>
              <span>21.0 MB</span>
            </li>
            <li><a href="/MetaCubeX/mihomo/archive/refs/tags/v1.19.35.zip">Source code</a></li>
        """.trimIndent()
        val assets = OfficialMihomoRelease.parseWebAssets("v1.19.35", html)
        assertEquals(listOf(armName, x86Name), assets.map { it.name })
        assertEquals("https://github.com/MetaCubeX/mihomo/releases/download/v1.19.35/$armName", assets[0].url)
        assertEquals(hashArm, assets[0].hash)
        assertEquals(-1L, assets[0].size)
        // 网页回退路径下 select 依然可用
        val release = OfficialMihomoRelease.Release("v1.19.35", assets, fromApi = false)
        val asset = OfficialMihomoRelease.select(release, "arm64-v8a")
        assertEquals(hashArm, asset.hash)
        assertEquals(-1L, asset.size)
    }

    @Test
    fun webAssetWithoutDigestIsIgnored() {
        val html = """<li><a href="/MetaCubeX/mihomo/releases/download/v1.19.35/$armName">$armName</a></li>"""
        val assets = OfficialMihomoRelease.parseWebAssets("v1.19.35", html)
        assertTrue(assets.isEmpty())
    }

    @Test
    fun latestRedirectParsesTagAndRejectsOtherHosts() {
        assertEquals(
            "v1.19.35",
            OfficialMihomoRelease.tagFromLatestRedirect("https://github.com/MetaCubeX/mihomo/releases/tag/v1.19.35"),
        )
        assertEquals(
            "v1.19.35",
            OfficialMihomoRelease.tagFromLatestRedirect("/MetaCubeX/mihomo/releases/tag/v1.19.35"),
        )
        for (bad in listOf(
            null,
            "https://evil.example.com/MetaCubeX/mihomo/releases/tag/v1.19.35",
            "https://github.com/other/repo/releases/tag/v1.19.35",
            "https://github.com/MetaCubeX/mihomo/releases/tag/not-a-version",
        )) {
            assertTrue("should reject: $bad", runCatching { OfficialMihomoRelease.tagFromLatestRedirect(bad) }.isFailure)
        }
    }
}
