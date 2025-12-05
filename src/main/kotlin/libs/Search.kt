package com.edupilot.libs

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URLEncoder

data class ImageSearchResponse(
    val items: List<ImageSearchItem>? = null
)

data class ImageSearchItem(
    val link: String
)

class Search {
    private val client = OkHttpClient()

    /**
     * Search for images using DuckDuckGo
     * @param query The search query
     * @param key Not used (for API compatibility)
     * @param cx Not used (for API compatibility)
     * @return ImageSearchResponse containing image links
     */
    fun searchImages(query: String, key: String = "", cx: String = ""): ImageSearchResponse {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val url = "https://www.bing.com/images/search?q=$encodedQuery&qs=HS&form=QBILPG&sp=1&lq=0&sc=10-0&cvid=89CB7217520A4E95A5ABFA43E0F887E4&first=1"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .get()
            .build()


        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("Failed to search images: ${response.code} ${response.message}")
            }

            val responseBody = response.body?.string()
                ?: throw Exception("Empty response body")



            // Extract image URLs from the HTML response
            val imageLinks = extractImageLinks(responseBody)
            val items = imageLinks.map { ImageSearchItem(link = it) }

            return ImageSearchResponse(items = items.ifEmpty { null })
        }
    }

    private fun extractImageLinks(html: String): List<String> {
        // Extract murl values from Bing's JSON-like data structure
        // murl is the direct link to the image in Bing's response
        val murlPattern = Regex("""&quot;murl&quot;:&quot;(https?://[^&]+?\.(?:jpg|jpeg|png|gif|webp|bmp)[^&]*)&quot;""", RegexOption.IGNORE_CASE)
        val murlMatches = murlPattern.findAll(html)
            .map { it.groupValues[1].replace("\\/", "/") }
            .toList()

        // Fallback to general image URL pattern if no murl found
        if (murlMatches.isNotEmpty()) {
            return murlMatches.distinct()
        }

        val imageUrlPattern = Regex("""https?://[^\s"'<>&]+?\.(jpg|jpeg|png|gif|webp|bmp)(?:\?[^\s"'<>&]*)?""", RegexOption.IGNORE_CASE)
        return imageUrlPattern.findAll(html)
            .map { it.value }
            .distinct()
            .toList()
    }
}