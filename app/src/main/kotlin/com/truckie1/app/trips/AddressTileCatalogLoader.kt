package com.truckie1.app.trips

import java.io.File
import java.net.HttpURLConnection
import java.net.URI

/**
 * Local-first tile catalog. Downloads [TiledAddressPackCatalog.MANIFEST_URL]
 * when the cache is missing. Failure returns null so callers can keep state packs.
 */
object AddressTileCatalogLoader {
    const val CACHE_FILE: String = "tile-manifest.json"

    fun cacheFile(cacheDir: File): File = File(cacheDir, CACHE_FILE)

    fun loadCached(cacheDir: File): AddressTileCatalog? {
        val file = cacheFile(cacheDir)
        if (!file.isFile || file.length() == 0L) return null
        return runCatching { AddressTileCatalogJson.parse(file.readText()) }.getOrNull()
    }

    fun loadOrDownload(
        cacheDir: File,
        manifestUrl: String = TiledAddressPackCatalog.MANIFEST_URL,
        fetchText: (String) -> String? = ::httpGet,
    ): AddressTileCatalog? {
        val text = fetchText(manifestUrl)
        if (text != null) {
            val catalog = runCatching { AddressTileCatalogJson.parse(text) }.getOrNull()
            if (catalog != null) {
                if (!cacheDir.exists()) cacheDir.mkdirs()
                runCatching { cacheFile(cacheDir).writeText(text) }
                return catalog
            }
        }
        return loadCached(cacheDir)
    }

    fun httpGet(url: String): String? = runCatching {
        val connection = URI.create(url).toURL().openConnection() as HttpURLConnection
        connection.connectTimeout = AddressPackDownloadPolicy.CONNECT_TIMEOUT_MS
        connection.readTimeout = AddressPackDownloadPolicy.READ_TIMEOUT_MS
        connection.instanceFollowRedirects = true
        connection.requestMethod = "GET"
        connection.inputStream.bufferedReader().use { it.readText() }
    }.getOrNull()
}
