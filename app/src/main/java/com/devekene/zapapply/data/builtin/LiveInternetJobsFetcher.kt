package com.devekene.zapapply.data.builtin

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.devekene.zapapply.domain.model.DirectJobRole
import com.devekene.zapapply.domain.model.JobSearchResult
import com.devekene.zapapply.domain.model.RecruitmentAgency
import com.devekene.zapapply.domain.model.ResumeData
import com.devekene.zapapply.domain.model.VerifiedExperience
import com.devekene.zapapply.domain.model.WorkMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Fetches live job listings directly over HTTPS from public job board APIs
 * (Remotive & Arbeitnow) using standard HttpURLConnection.
 * Requires an active internet connection.
 */
class LiveInternetJobsFetcher(
    private val appContext: Context?,
    private val connectivityOverride: (() -> Boolean)? = null
) {
    internal data class RawPublicJob(
        val id: String,
        val title: String,
        val company: String,
        val location: String,
        val isRemote: Boolean,
        val salary: String,
        val tags: List<String>,
        val description: String,
        val url: String
    )

    fun hasActiveInternetConnection(): Boolean {
        connectivityOverride?.let { return it() }
        val context = appContext ?: return true
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(network) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
        } else {
            @Suppress("DEPRECATION")
            cm.activeNetworkInfo?.isConnected == true
        }
    }

    suspend fun searchJobs(
        roleQuery: String,
        locationQuery: String,
        resume: ResumeData?,
        verifiedExperience: VerifiedExperience
    ): Result<JobSearchResult> = withContext(Dispatchers.IO) {
        if (!hasActiveInternetConnection()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Internet connection required to search live jobs. Please connect to Wi-Fi or mobile data and try again."
                )
            )
        }

        val normalizedRole = roleQuery.trim().ifBlank {
            resume?.experience?.firstOrNull()?.role?.trim().orEmpty()
        }
        val normalizedLocation = locationQuery.trim().ifBlank {
            resume?.contact?.location?.trim().orEmpty()
        }

        val fetchedJobs = coroutineScope {
            val remotiveDeferred = async { fetchFromRemotive(normalizedRole) }
            val arbeitnowDeferred = async { fetchFromArbeitnow() }
            val combined = mutableListOf<RawPublicJob>()
            combined.addAll(remotiveDeferred.await())
            combined.addAll(arbeitnowDeferred.await())
            combined
        }

        if (fetchedJobs.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Unable to load live job listings right now. Check your internet connection and tap Search again."
                )
            )
        }

        val candidateSkills = resume?.skills?.allSkills.orEmpty()
        val deduped = fetchedJobs.distinctBy {
            "${it.title.lowercase(Locale.US)}|${it.company.lowercase(Locale.US)}"
        }

        val ranked = rankAndConvertJobs(
            rawJobs = deduped,
            roleQuery = normalizedRole,
            locationQuery = normalizedLocation,
            candidateSkills = candidateSkills,
            verifiedExperience = verifiedExperience
        )

        val agencies = selectMatchedAgencies(
            roleQuery = normalizedRole,
            locationQuery = normalizedLocation,
            candidateSkills = candidateSkills
        )

        Result.success(
            JobSearchResult(
                jobs = ranked.take(10),
                recruitmentAgencies = agencies
            )
        )
    }

    private fun fetchFromRemotive(roleQuery: String): List<RawPublicJob> {
        val primaryUrl = if (roleQuery.isNotBlank()) {
            val encoded = URLEncoder.encode(roleQuery.split(" ").take(3).joinToString(" "), "UTF-8")
            "https://remotive.com/api/remote-jobs?search=$encoded&limit=24"
        } else {
            "https://remotive.com/api/remote-jobs?limit=24"
        }

        val primary = parseRemotiveResponse(httpGet(primaryUrl))
        if (primary.size >= 4 || roleQuery.isBlank()) {
            return primary
        }
        val broader = parseRemotiveResponse(httpGet("https://remotive.com/api/remote-jobs?limit=24"))
        return (primary + broader).distinctBy { it.id }
    }

    internal fun parseRemotiveResponse(jsonString: String?): List<RawPublicJob> {
        if (jsonString.isNullOrBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(jsonString)
            val jobsArray = root.optJSONArray("jobs") ?: JSONArray()
            buildList {
                for (i in 0 until jobsArray.length()) {
                    val obj = jobsArray.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    val company = obj.optString("company_name").trim()
                    if (title.isBlank() || company.isBlank()) continue
                    val tagsArray = obj.optJSONArray("tags")
                    val tags = buildList {
                        if (tagsArray != null) {
                            for (t in 0 until tagsArray.length()) {
                                val tag = tagsArray.optString(t).trim()
                                if (tag.isNotBlank()) add(tag)
                            }
                        }
                        val category = obj.optString("category").trim()
                        if (category.isNotBlank()) add(category)
                    }.distinct()

                    val location = obj.optString("candidate_required_location").trim()
                        .ifBlank { "Remote (Worldwide)" }
                    add(
                        RawPublicJob(
                            id = "remotive_${obj.optString("id", i.toString())}",
                            title = title,
                            company = company,
                            location = location,
                            isRemote = true,
                            salary = obj.optString("salary").trim(),
                            tags = tags,
                            description = stripHtml(obj.optString("description")).take(750),
                            url = obj.optString("url").trim()
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchFromArbeitnow(): List<RawPublicJob> {
        val body = httpGet("https://www.arbeitnow.com/api/job-board-api")
        return parseArbeitnowResponse(body)
    }

    internal fun parseArbeitnowResponse(jsonString: String?): List<RawPublicJob> {
        if (jsonString.isNullOrBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(jsonString)
            val dataArray = root.optJSONArray("data") ?: JSONArray()
            buildList {
                for (i in 0 until minOf(dataArray.length(), 40)) {
                    val obj = dataArray.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    val company = obj.optString("company_name").trim()
                    if (title.isBlank() || company.isBlank()) continue
                    val tagsArray = obj.optJSONArray("tags")
                    val tags = buildList {
                        if (tagsArray != null) {
                            for (t in 0 until tagsArray.length()) {
                                val tag = tagsArray.optString(t).trim()
                                if (tag.isNotBlank()) add(tag)
                            }
                        }
                    }.distinct()
                    add(
                        RawPublicJob(
                            id = "arbeitnow_${obj.optString("slug", i.toString())}",
                            title = title,
                            company = company,
                            location = obj.optString("location").trim().ifBlank { "Europe / Remote" },
                            isRemote = obj.optBoolean("remote", false),
                            salary = "",
                            tags = tags,
                            description = stripHtml(obj.optString("description")).take(750),
                            url = obj.optString("url").trim()
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun httpGet(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "ZapApplyAndroid/1.0")
            }
            val status = connection.responseCode
            if (status in 200..299) {
                BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun rankAndConvertJobs(
        rawJobs: List<RawPublicJob>,
        roleQuery: String,
        locationQuery: String,
        candidateSkills: List<String>,
        verifiedExperience: VerifiedExperience
    ): List<DirectJobRole> {
        val roleTokens = tokenizeQuery(roleQuery)
        val locationTokens = tokenizeQuery(locationQuery)
        val lowerSkills = candidateSkills.map { it.lowercase(Locale.US) }

        val scored = rawJobs.map { raw ->
            val searchableTitle = raw.title.lowercase(Locale.US)
            val searchableBody = "${raw.title} ${raw.company} ${raw.tags.joinToString(" ")} ${raw.description}".lowercase(Locale.US)
            val searchableLoc = raw.location.lowercase(Locale.US)

            val roleHits = roleTokens.count { token ->
                searchableTitle.contains(token) || searchableBody.contains(token)
            }
            val titleHits = roleTokens.count { searchableTitle.contains(it) }
            val locationHits = locationTokens.count { token ->
                searchableLoc.contains(token) ||
                    (token in setOf("remote", "anywhere", "worldwide") && raw.isRemote)
            }

            val matchedSkills = candidateSkills.filter { skill ->
                val lc = skill.lowercase(Locale.US)
                searchableBody.contains(lc) || raw.tags.any { it.equals(skill, ignoreCase = true) }
            }.ifEmpty {
                raw.tags.take(4)
            }.distinct().take(6)

            val skillOverlapRatio = if (lowerSkills.isEmpty()) {
                0.55
            } else {
                (matchedSkills.size.toDouble() / minOf(lowerSkills.size, 6).coerceAtLeast(1)).coerceIn(0.0, 1.0)
            }

            val roleRatio = if (roleTokens.isEmpty()) {
                0.65
            } else {
                ((titleHits * 1.4 + roleHits * 0.6) / (roleTokens.size * 2.0)).coerceIn(0.0, 1.0)
            }

            val locBonus = if (locationHits > 0) 8 else 0
            val matchScore = (54 + (roleRatio * 24) + (skillOverlapRatio * 14) + locBonus)
                .toInt()
                .coerceIn(56, 97)

            val relevanceRank = (titleHits * 35) + (roleHits * 16) + (locationHits * 12) + (matchedSkills.size * 6) + matchScore

            val workMode = when {
                raw.isRemote && searchableLoc.contains("hybrid") -> WorkMode.HYBRID
                raw.isRemote || searchableLoc.contains("remote") -> WorkMode.REMOTE
                searchableLoc.contains("hybrid") -> WorkMode.HYBRID
                else -> WorkMode.ONSITE
            }

            val encodedTitle = URLEncoder.encode(raw.title, "UTF-8")
            val encodedCompany = URLEncoder.encode(raw.company, "UTF-8")
            val encodedLoc = URLEncoder.encode(locationQuery.ifBlank { raw.location }, "UTF-8")

            val expReq = inferExperienceRequired(raw.title, raw.description, verifiedExperience)
            val salaryLabel = raw.salary.ifBlank { "Competitive package" }
            val cleanDesc = raw.description.ifBlank {
                "Direct opening for ${raw.title} at ${raw.company} (${raw.location})."
            }

            relevanceRank to DirectJobRole(
                id = raw.id,
                title = raw.title,
                company = raw.company,
                location = raw.location,
                workMode = workMode,
                matchScore = matchScore,
                experienceRequired = expReq,
                salaryRange = salaryLabel,
                matchedSkills = matchedSkills,
                description = cleanDesc,
                companyCareersUrl = raw.url.ifBlank {
                    "https://www.google.com/search?q=$encodedTitle+$encodedCompany+careers"
                },
                linkedInUrl = "https://www.linkedin.com/jobs/search/?keywords=$encodedTitle+$encodedCompany",
                indeedUrl = "https://www.indeed.com/jobs?q=$encodedTitle+$encodedCompany&l=$encodedLoc",
                reedUrl = "https://www.reed.co.uk/jobs?keywords=$encodedTitle",
                googleJobsUrl = "https://www.google.com/search?q=$encodedTitle+$encodedCompany+jobs&ibp=htl;jobs"
            )
        }

        return scored.sortedByDescending { it.first }.map { it.second }
    }

    private fun tokenizeQuery(query: String): List<String> =
        query.lowercase(Locale.US)
            .split(Regex("""[^a-z0-9+#]+"""))
            .filter { it.length >= 2 }
            .distinct()

    private fun inferExperienceRequired(
        title: String,
        description: String,
        verifiedExperience: VerifiedExperience
    ): String {
        Regex("""(\d+\+?\s*(?:-\s*\d+\s*)?years?)""", RegexOption.IGNORE_CASE).find(description)?.let {
            return it.groupValues[1].trim()
        }
        val lowerTitle = title.lowercase(Locale.US)
        return when {
            lowerTitle.contains("staff") || lowerTitle.contains("principal") || lowerTitle.contains("director") -> "7+ years"
            lowerTitle.contains("senior") || lowerTitle.contains("lead") || lowerTitle.contains("head") -> "5+ years"
            lowerTitle.contains("junior") || lowerTitle.contains("graduate") || lowerTitle.contains("intern") -> "0–2 years"
            verifiedExperience.yearsPart >= 3 -> "${verifiedExperience.yearsPart}+ years"
            else -> "3+ years"
        }
    }

    private fun stripHtml(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""</p>|</div>|</li>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""<[^>]+>"""), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("""[ \t]{2,}"""), " ")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    private fun selectMatchedAgencies(
        roleQuery: String,
        locationQuery: String,
        candidateSkills: List<String>
    ): List<RecruitmentAgency> {
        val domainText = "$roleQuery ${candidateSkills.joinToString(" ")}".lowercase(Locale.US)
        val loc = locationQuery.ifBlank { "London, UK & Europe" }

        val techAgencies = listOf(
            RecruitmentAgency(
                id = "agency_oliver_bernard",
                name = "Oliver Bernard",
                specialization = "Software Engineering, Mobile, Cloud & Platform Tech",
                location = "London, UK & Remote Europe",
                typicalRoles = listOf("Senior Android Engineer", "Staff Software Engineer", "Cloud Architect", "Engineering Manager"),
                outreachTip = "Attach your tailored CV and mention notice period, target compensation, and recent architecture wins.",
                email = "hello@oliverbernard.co.uk",
                phone = "+44 20 7112 8850",
                websiteUrl = "https://www.oliverbernard.com/"
            ),
            RecruitmentAgency(
                id = "agency_la_fosse",
                name = "La Fosse",
                specialization = "Technology, Product, Data & Digital Transformation",
                location = "London, Manchester & Remote",
                typicalRoles = listOf("Product Manager", "Lead Mobile Developer", "Data Engineer", "UX Lead"),
                outreachTip = "Highlight measurable KPI outcomes from your last two roles in the first 3 lines of your message.",
                email = "info@lafosse.com",
                phone = "+44 20 7932 1630",
                websiteUrl = "https://www.lafosse.com/"
            )
        )

        val broadAgencies = listOf(
            RecruitmentAgency(
                id = "agency_hays",
                name = "Hays Specialist Recruitment",
                specialization = "Technology, Finance, Operations, Construction & Healthcare",
                location = loc,
                typicalRoles = listOf("Project Manager", "Business Analyst", "Software Engineer", "Finance Manager"),
                outreachTip = "Ask to be connected with the desk specialist covering your exact job title and preferred hybrid/remote setup.",
                email = "customerservice@hays.com",
                phone = "+44 20 7259 8770",
                websiteUrl = "https://www.hays.co.uk/"
            ),
            RecruitmentAgency(
                id = "agency_robert_walters",
                name = "Robert Walters",
                specialization = "Executive, Technology, Finance, Legal & Operations",
                location = "Global / London, UK",
                typicalRoles = listOf("Senior Analyst", "Tech Lead", "Operations Director", "Commercial Manager"),
                outreachTip = "Share 2–3 target companies and your tailored summary so recruiters can pitch you to unlisted roles.",
                email = "contact@robertwalters.com",
                phone = "+44 20 7379 3333",
                websiteUrl = "https://www.robertwalters.co.uk/"
            ),
            RecruitmentAgency(
                id = "agency_michael_page",
                name = "Michael Page",
                specialization = "Digital, Marketing, Finance, Sales & Engineering",
                location = loc,
                typicalRoles = listOf("Marketing Manager", "Account Executive", "Financial Controller", "Product Owner"),
                outreachTip = "Include your location flexibility and 3 core skills matched to your target role.",
                email = "enquiries@michaelpage.co.uk",
                phone = "+44 20 7831 2000",
                websiteUrl = "https://www.michaelpage.co.uk/"
            )
        )

        val isTechDomain = listOf("android", "ios", "software", "engineer", "developer", "kotlin", "python", "react", "cloud", "data", "devops", "mobile")
            .any { domainText.contains(it) }

        return if (isTechDomain) {
            (techAgencies + broadAgencies.take(2))
        } else {
            (broadAgencies + techAgencies.take(1))
        }
    }
}
