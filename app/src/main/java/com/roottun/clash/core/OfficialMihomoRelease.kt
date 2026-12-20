package com.roottun.clash.core

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.URL
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import javax.net.ssl.HttpsURLConnection

/**
 * mihomo 官方稳定版的检查与下载。
 *
 * GitHub API 对未认证请求按 IP 限流（60 次/小时），代理出口 IP 常被多人共享，很容易收到
 * HTTP 403。因此先走 API，失败时退回到不受 API 限流影响的 releases 网页端点：
 * - `/releases/latest` 的重定向解析出最新稳定版 tag；
 * - `/releases/expanded_assets/<tag>` 解析资产列表、下载地址与 SHA-256 摘要。
 * 两种来源都会校验 tag、资产地址与 SHA-256；网页端点不提供精确字节数，只校验内容哈希。
 */
internal object OfficialMihomoRelease {
    private const val API = "https://api.github.com/repos/MetaCubeX/mihomo/releases/latest"
    private const val RELEASES_LATEST = "https://github.com/MetaCubeX/mihomo/releases/latest"
    private const val RELEASES = "https://github.com/MetaCubeX/mihomo/releases"
    private const val GITHUB = "github.com"
    private const val USER_AGENT = "RootTunClash-MihomoUpdater"
    private val assetHosts = setOf("release-assets.githubusercontent.com", "objects.githubusercontent.com")
    private const val MAX_JSON = 2L * 1024 * 1024
    private const val MAX_HTML = 4L * 1024 * 1024

    /** 待下载的官方资产；[size] 为 -1 表示来源没有提供精确字节数，此时只校验 SHA-256。 */
    data class Asset(val url: String, val hash: String, val size: Long)

    /** 网页 / API 返回的资产条目。 */
    data class NamedAsset(val name: String, val url: String, val hash: String, val size: Long)

    /** 最新稳定版信息；[fromApi] 为 false 表示来自 releases 网页回退路径。 */
    data class Release(val tag: String, val assets: List<NamedAsset>, val fromApi: Boolean)

    private class HttpStatusException(val status: Int) : Exception("GitHub 响应 HTTP $status")

    fun latest(): Release {
        return try {
            fetch(API, accept = "application/vnd.github+json", assetRedirect = false) { input ->
                val bytes = ByteArrayOutputStream()
                MihomoRelease.copyLimited(input, bytes, MAX_JSON)
                parseApiRelease(JSONObject(bytes.toString("UTF-8")))
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            LogBus.warn(
                "MIHOMO",
                "GitHub API 获取最新版本失败（${e.message ?: e.javaClass.simpleName}），改用 releases 网页端点",
            )
            try {
                val tag = latestTagFromWeb()
                Release(tag, webAssets(tag), fromApi = false)
            } catch (fallback: kotlinx.coroutines.CancellationException) {
                throw fallback
            } catch (fallback: Exception) {
                error(
                    "GitHub API 失败（${e.message ?: e.javaClass.simpleName}）；" +
                        "releases 网页端点也失败（${fallback.message ?: fallback.javaClass.simpleName}）",
                )
            }
        }
    }

    /** 从 JSON 解析最新稳定版（纯函数，便于单测）。 */
    fun parseApiRelease(json: JSONObject): Release {
        require(!json.optBoolean("draft") && !json.optBoolean("prerelease")) { "官方接口没有返回正式稳定版" }
        val tag = json.optString("tag_name")
        require(MihomoRelease.validTag(tag)) { "官方接口没有返回正式稳定版" }
        val assets = json.optJSONArray("assets") ?: JSONArray()
        val list = ArrayList<NamedAsset>(assets.length())
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            // 只接受已完成上传的资产，避免选到还在处理的文件。
            if (asset.optString("state") != "uploaded") continue
            val hash = runCatching { MihomoRelease.releaseDigest(asset.optString("digest")) }.getOrNull() ?: continue
            list += NamedAsset(
                name = asset.optString("name"),
                url = asset.optString("browser_download_url"),
                hash = hash,
                size = asset.optLong("size", -1),
            )
        }
        return Release(tag, list, fromApi = true)
    }

    /**
     * 解析 releases 网页（`expanded_assets` 片段）中的资产名、下载地址与 SHA-256。
     *
     * 资产行形如：`<li ...><a href="/MetaCubeX/mihomo/releases/download/<tag>/<name>">…</a>`
     * 随后同一行内是 `sha256:<64hex>` 摘要；没有摘要的条目（例如源码包）会被忽略。
     */
    fun parseWebAssets(tag: String, html: String): List<NamedAsset> {
        require(MihomoRelease.validTag(tag)) { "不是稳定版本号" }
        val prefix = "/MetaCubeX/mihomo/releases/download/$tag/"
        val href = Regex("href=\"${Regex.escape(prefix)}([A-Za-z0-9][A-Za-z0-9._-]*)\"")
        val digest = Regex("sha256:([0-9a-fA-F]{64})")
        val result = mutableListOf<NamedAsset>()
        href.findAll(html).forEach { match ->
            val name = match.groupValues[1]
            val after = html.substring(match.range.last + 1, minOf(html.length, match.range.last + 1 + 4096))
            val end = after.indexOf("</li>").let { if (it < 0) after.length else it }
            val hash = digest.find(after.substring(0, end))?.groupValues?.get(1)?.lowercase() ?: return@forEach
            result += NamedAsset(name, "https://$GITHUB$prefix$name", hash, -1)
        }
        return result
    }

    /** 从 `releases/latest` 的重定向地址解析稳定版 tag。 */
    fun tagFromLatestRedirect(location: String?): String {
        val target = URL(URL("https://$GITHUB/"), location ?: error("缺少重定向地址"))
        require(target.protocol == "https" && target.host == GITHUB && target.userInfo == null) {
            "已拒绝非官方发布页重定向"
        }
        val marker = "/MetaCubeX/mihomo/releases/tag/"
        require(target.path.startsWith(marker)) { "已拒绝非官方发布页重定向" }
        val tag = target.path.removePrefix(marker).trim('/')
        require(MihomoRelease.validTag(tag)) { "官方发布页没有返回正式稳定版" }
        return tag
    }

    fun select(release: Release, abi: String): Asset {
        val name = MihomoRelease.assetName(release.tag, abi)
        val asset = release.assets.filter { it.name == name }.singleOrNull() ?: error("官方发布缺少唯一的 $name")
        val expected = "$RELEASES/download/${release.tag}/$name"
        require(asset.url == expected) { "官方资产地址或状态异常" }
        require(MihomoRelease.hashPattern.matches(asset.hash)) { "官方资产缺少有效的 SHA-256，拒绝更新" }
        require(asset.size == -1L || asset.size in 1..MihomoRelease.MAX_ARCHIVE) { "官方资产大小不在允许范围内" }
        return Asset(asset.url, asset.hash, asset.size)
    }

    fun download(asset: Asset, tag: String, abi: String, directory: File): Pair<File, KernelRef> {
        // 固定临时文件名：进程被杀后再次更新会复用清理，不会累积半成品。仅单个下载任务进入这里。
        val archive = File(directory, "download.gz.part")
        val candidate = File(directory, "candidate.part")
        var complete = false
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            fetch(asset.url, accept = "application/octet-stream", assetRedirect = true) { input ->
                archive.outputStream().use { output ->
                    val limit = if (asset.size > 0) asset.size else MihomoRelease.MAX_ARCHIVE
                    val total = MihomoRelease.copyLimited(input, output, limit, digest)
                    if (asset.size > 0) require(total == asset.size) { "下载不完整" }
                    require(total > 0) { "下载内容为空" }
                }
            }
            require(MihomoRelease.hex(digest.digest()) == asset.hash) { "压缩包 SHA-256 与官方发布不符" }
            val raw = MessageDigest.getInstance("SHA-256")
            MihomoKernelStore.writeSynced(candidate) { output ->
                archive.inputStream().buffered().use { file -> GZIPInputStream(file).use {
                    MihomoRelease.copyLimited(it, output, MihomoRelease.MAX_ELF, raw)
                } }
            }
            require(MihomoRelease.elfAbi(candidate) == abi) { "候选 ELF 与安装 ABI 不符" }
            val ref = KernelRef(tag, MihomoRelease.hex(raw.digest()))
            complete = true
            return candidate to ref
        } finally {
            archive.delete()
            if (!complete) candidate.delete()
        }
    }

    internal fun latestTagFromWeb(): String {
        var url = URL(RELEASES_LATEST)
        repeat(5) {
            val connection = url.openConnection() as HttpsURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.connectTimeout = 12_000
                connection.readTimeout = 20_000
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("Accept", "text/html")
                connection.setRequestProperty("Accept-Encoding", "identity")
                when (val status = connection.responseCode) {
                    301, 302, 303, 307, 308 -> {
                        val next = URL(url, connection.getHeaderField("Location") ?: error("缺少重定向地址"))
                        require(next.protocol == "https" && next.host == GITHUB && next.userInfo == null) {
                            "已拒绝非官方发布页重定向"
                        }
                        if (next.path.startsWith("/MetaCubeX/mihomo/releases/tag/")) {
                            return tagFromLatestRedirect(next.toString())
                        }
                        url = next
                    }
                    else -> throw HttpStatusException(status)
                }
            } finally { connection.disconnect() }
        }
        error("GitHub 发布页重定向次数过多")
    }

    internal fun webAssets(tag: String): List<NamedAsset> {
        require(MihomoRelease.validTag(tag)) { "不是稳定版本号" }
        val page = "$RELEASES/expanded_assets/$tag"
        return fetch(page, accept = "text/html", assetRedirect = false) { input ->
            val bytes = ByteArrayOutputStream()
            MihomoRelease.copyLimited(input, bytes, MAX_HTML)
            parseWebAssets(tag, bytes.toString("UTF-8"))
        }
    }

    private fun <T> fetch(
        address: String,
        accept: String,
        assetRedirect: Boolean,
        read: (InputStream) -> T,
    ): T {
        var url = URL(address)
        repeat(5) {
            val connection = url.openConnection() as HttpsURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.connectTimeout = 12_000
                connection.readTimeout = 20_000
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("Accept-Encoding", "identity")
                connection.setRequestProperty("Accept", accept)
                when (val status = connection.responseCode) {
                    200 -> return connection.inputStream.use(read)
                    301, 302, 303, 307, 308 -> {
                        val next = URL(url, connection.getHeaderField("Location") ?: error("缺少重定向地址"))
                        if (assetRedirect) {
                            require(
                                next.protocol == "https" && next.host in assetHosts &&
                                    next.port in setOf(-1, 443) && next.userInfo == null,
                            ) { "已拒绝非官方发布资产重定向" }
                        } else {
                            require(
                                next.protocol == "https" && next.host == url.host && next.userInfo == null,
                            ) { "已拒绝非官方接口重定向" }
                        }
                        url = next
                    }
                    else -> throw HttpStatusException(status)
                }
            } finally { connection.disconnect() }
        }
        error("GitHub 资产重定向次数过多")
    }
}
