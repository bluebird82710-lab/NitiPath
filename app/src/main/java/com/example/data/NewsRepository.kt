package com.example.data

import android.text.Html
import android.util.Log
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.concurrent.TimeUnit

private const val TAG = "NewsRepository"

class NewsRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val feedSources = listOf(
        Triple(
            NewsSource.PIB,
            "https://pib.gov.in/RssMain.aspx?ModId=6&Lang=1&Regid=3",
            "Government Policy"
        ),
        Triple(
            NewsSource.THE_HINDU,
            "https://www.thehindu.com/news/national/feeder/default.rss",
            "National"
        ),
        Triple(
            NewsSource.INDIAN_EXPRESS,
            "https://indianexpress.com/section/explained/feed/",
            "Explained"
        ),
        Triple(
            NewsSource.INDIAN_EXPRESS,
            "https://indianexpress.com/section/india/feed/",
            "India"
        )
    )

    suspend fun fetchCurrentAffairs(): Pair<List<NewsArticle>, Boolean> = withContext(Dispatchers.IO) {
        val fetched = mutableListOf<NewsArticle>()
        for ((source, url, defaultCategory) in feedSources) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) NitiPath/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        if (body.isNotBlank()) {
                            fetched += parseRss(body, source, defaultCategory, limit = 6)
                        }
                    } else {
                        Log.w(TAG, "RSS ${source.displayName} returned HTTP ${response.code}")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "RSS fetch skipped for ${source.displayName}: ${e.message}")
            }
        }

        if (fetched.isNotEmpty()) {
            // Interleave sources so PIB, The Hindu, and Indian Express are balanced at the top
            val grouped = fetched.groupBy { it.source }.values.toList()
            val interleaved = mutableListOf<NewsArticle>()
            val maxLen = grouped.maxOfOrNull { it.size } ?: 0
            for (i in 0 until maxLen) {
                for (list in grouped) {
                    if (i < list.size) interleaved.add(list[i])
                }
            }
            val combined = (interleaved + curatedImportantArticles.filter { curated ->
                interleaved.none { it.source == curated.source }
            })
            Pair(combined, true)
        } else {
            Pair(curatedImportantArticles, false)
        }
    }

    private fun parseRss(
        xmlText: String,
        source: NewsSource,
        defaultCategory: String,
        limit: Int
    ): List<NewsArticle> {
        val results = mutableListOf<NewsArticle>()
        try {
            val parser = Xml.newPullParser()
            parser.setInput(StringReader(xmlText))
            var eventType = parser.eventType
            var insideItem = false
            var title = ""
            var description = ""
            var link = ""
            var pubDate = ""

            while (eventType != XmlPullParser.END_DOCUMENT && results.size < limit) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name.lowercase()) {
                            "item" -> {
                                insideItem = true
                                title = ""
                                description = ""
                                link = ""
                                pubDate = ""
                            }
                            "title" -> if (insideItem) title = readText(parser)
                            "description" -> if (insideItem) description = readText(parser)
                            "link" -> if (insideItem) link = readText(parser)
                            "pubdate" -> if (insideItem) pubDate = readText(parser)
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("item", ignoreCase = true) && insideItem) {
                            insideItem = false
                            val cleanTitle = stripHtml(title).trim()
                            val cleanDesc = stripHtml(description).trim()
                            val cleanLink = link.trim()
                            if (
                                cleanTitle.length > 12 &&
                                cleanDesc.length >= 25 &&
                                isUpscRelevant(cleanTitle, cleanDesc, cleanLink)
                            ) {
                                val gsPaper = inferGsPaper("$cleanTitle $cleanDesc")
                                val idHash = (source.name + cleanTitle).hashCode().toUInt().toString(16)
                                results.add(
                                    NewsArticle(
                                        id = "news_${source.shortTag.lowercase()}_$idHash",
                                        source = source,
                                        title = cleanTitle.take(260),
                                        summary = cleanDesc.take(1200),
                                        publishedLabel = formatPubDate(pubDate),
                                        gsPaper = gsPaper,
                                        category = defaultCategory,
                                        articleUrl = cleanLink.ifBlank { defaultHomeUrl(source) },
                                        important = isHighYield("$cleanTitle $cleanDesc"),
                                        liveFeed = true
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            Log.w(TAG, "XML parse failed for ${source.displayName}: ${e.message}")
        }
        return results
    }

    private fun readText(parser: XmlPullParser): String {
        return try {
            parser.nextText().orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun stripHtml(raw: String): String {
        if (raw.isBlank()) return ""
        val withoutTags = raw.replace(Regex("<[^>]*>"), " ")
        var decoded = Html.fromHtml(withoutTags, Html.FROM_HTML_MODE_LEGACY).toString()
        if (decoded.contains('&') && decoded.contains(';')) {
            decoded = Html.fromHtml(decoded, Html.FROM_HTML_MODE_LEGACY).toString()
        }
        return decoded
            .replace('\u00A0', ' ')
            .replace('\uFFFC', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun isUpscRelevant(title: String, desc: String, link: String): Boolean {
        val lowerLink = link.lowercase()
        val blockedPaths = listOf(
            "/entertainment/", "/lifestyle/", "/sports/", "/bollywood/",
            "/movies/", "/celebrity/", "/horoscope/", "/food/", "/fashion/",
            "/trending/", "/photos/", "/videos/", "/web-stories/"
        )
        if (blockedPaths.any { it in lowerLink }) return false

        val combined = "$title $desc".lowercase()
        val blockedTerms = listOf(
            "imdb", "box office", "box-office", "movie poster", "'s poster", "trailer",
            "bollywood", "hollywood", "oscars", "netflix", "prime video", "web series",
            "celebrity", "horoscope", "zodiac", "recipe", "fashion week", "red carpet",
            "ipl ", "cricket score", "bigg boss", "big boss", "film review", "song launch"
        )
        return blockedTerms.none { it in combined }
    }

    private fun formatPubDate(raw: String): String {
        val parts = raw.trim().split(" ")
        return if (parts.size >= 4) "${parts[1]} ${parts[2]} ${parts[3]}" else "Recent"
    }

    private fun defaultHomeUrl(source: NewsSource): String = when (source) {
        NewsSource.PIB -> "https://pib.gov.in"
        NewsSource.THE_HINDU -> "https://www.thehindu.com/news/national/"
        NewsSource.INDIAN_EXPRESS -> "https://indianexpress.com/section/explained/"
    }

    private fun inferGsPaper(text: String): String {
        val lower = text.lowercase()
        return when {
            listOf("court", "parliament", "constitution", "bill", "governor", "election", "treaty", "un ", "bilateral", "diplomacy", "cabinet", "ministry", "scheme").any { it in lower } -> "GS II"
            listOf("rbi", "gdp", "inflation", "budget", "climate", "hydrogen", "space", "isro", "ai ", "cyber", "defense", "agriculture", "wildlife", "tiger", "emission", "energy").any { it in lower } -> "GS III"
            listOf("heritage", "culture", "temple", "monument", "history", "cyclone", "monsoon", "earthquake", "society", "women", "census").any { it in lower } -> "GS I"
            listOf("ethics", "integrity", "lokpal", "vigilance", "accountability").any { it in lower } -> "GS IV"
            else -> "Prelims"
        }
    }

    private fun isHighYield(text: String): Boolean {
        val lower = text.lowercase()
        return listOf(
            "supreme court", "rbi", "parliament", "constitution", "cabinet", "isro",
            "climate", "mission", "amendment", "policy", "report", "index", "summit",
            "treaty", "budget", "economy", "biodiversity", "scheme", "yojana", "act"
        ).any { it in lower }
    }

    companion object {
        val curatedImportantArticles: List<NewsArticle> = listOf(
            NewsArticle(
                id = "curated_pib_01",
                source = NewsSource.PIB,
                title = "Cabinet approves expansion of Digital Agriculture Mission & AgriStack registries",
                summary = "The Union Cabinet cleared interoperable Farmer IDs, digital crop surveys, and soil-profile mapping to improve targeted credit, crop insurance, and climate-resilient advisory delivery across states.",
                publishedLabel = "PIB Brief",
                gsPaper = "GS III",
                category = "Agriculture & Tech",
                articleUrl = "https://pib.gov.in",
                important = true,
                liveFeed = false
            ),
            NewsArticle(
                id = "curated_th_01",
                source = NewsSource.THE_HINDU,
                title = "Federalism in focus: Supreme Court examines Governor's timelines under Article 200",
                summary = "Editorial analysis reviewing Sarkaria and Punchhi Commission recommendations on assent to State Bills, constitutional conventions, and the scope of judicial review over gubernatorial delay.",
                publishedLabel = "Editorial",
                gsPaper = "GS II",
                category = "Polity",
                articleUrl = "https://www.thehindu.com/opinion/editorial/",
                important = true,
                liveFeed = false
            ),
            NewsArticle(
                id = "curated_ie_01",
                source = NewsSource.INDIAN_EXPRESS,
                title = "Explained: India's Green Hydrogen export hubs and electrolyser manufacturing push",
                summary = "How SIGHT incentives, dedicated renewable energy corridors, and port-based bunkering infrastructure aim to lower green hydrogen production costs under the National Green Hydrogen Mission.",
                publishedLabel = "Explained",
                gsPaper = "GS III",
                category = "Environment & Energy",
                articleUrl = "https://indianexpress.com/section/explained/",
                important = true,
                liveFeed = false
            ),
            NewsArticle(
                id = "curated_pib_02",
                source = NewsSource.PIB,
                title = "National Quantum Mission advances cryogenic & secure quantum communication labs",
                summary = "Four thematic hubs hosted at premier research institutes are coordinating work across quantum computing, sensing, materials, and satellite-assisted quantum key distribution.",
                publishedLabel = "PIB Brief",
                gsPaper = "GS III",
                category = "Science & Tech",
                articleUrl = "https://pib.gov.in",
                important = true,
                liveFeed = false
            ),
            NewsArticle(
                id = "curated_th_02",
                source = NewsSource.THE_HINDU,
                title = "Sixteenth Finance Commission terms: balancing horizontal equity and fiscal discipline",
                summary = "Debate around tax devolution formula weights — demographic performance, forest ecology, tax effort, and income distance — for states facing diverging growth and ageing profiles.",
                publishedLabel = "Economy",
                gsPaper = "GS II",
                category = "Fiscal Federalism",
                articleUrl = "https://www.thehindu.com/business/Economy/",
                important = true,
                liveFeed = false
            ),
            NewsArticle(
                id = "curated_ie_02",
                source = NewsSource.INDIAN_EXPRESS,
                title = "Explained: Why Ramsar Wetland conservation matters for urban flood resilience",
                summary = "Overview of India's expanding Ramsar network, the Montreux Record, and how restoring peri-urban lakes buffers monsoon extremes while preserving migratory bird flyways.",
                publishedLabel = "Explained",
                gsPaper = "GS I",
                category = "Geography & Ecology",
                articleUrl = "https://indianexpress.com/section/explained/",
                important = true,
                liveFeed = false
            )
        )
    }
}
