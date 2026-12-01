package com.stormspectrum.emulator.data

import android.content.Context
import android.os.Build
import com.stormspectrum.emulator.BuildConfig
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class RaUserProfile(
    val connected: Boolean = false,
    val username: String = "",
    val points: Int = 0,
    val softcorePoints: Int = 0,
    val rank: Int = 0,
    val motto: String = "",
    val avatarUrl: String = "",
    val unreadMessages: Int = 0,
    val error: String = "",
)

data class RaLoginResult(
    val success: Boolean,
    val profile: RaUserProfile = RaUserProfile(),
    val token: String = "",
    val error: String = "",
)

data class RaConnectionDiagnostics(
    val serverReachable: Boolean,
    val latencyMs: Long,
    val authenticated: Boolean,
    val username: String,
    val message: String,
)

data class RaAchievementBadge(
    val id: Int,
    val title: String,
    val description: String,
    val points: Int,
    val badgeName: String = "",
    val memAddr: String = "",
    val flags: Int = 3,
    val type: String = "",
    val isUnofficial: Boolean = flags != 3,
    val unlockedCasual: Boolean = false,
    val unlocked: Boolean = unlockedCasual,
    val unlockedHardcore: Boolean = false,
) {
    val badgeUrl: String
        get() = if (badgeName.isNotBlank()) {
            val suffix = if (unlocked || unlockedCasual || unlockedHardcore) "" else "_lock"
            "https://media.retroachievements.org/Badge/${badgeName}${suffix}.png"
        } else ""
}

typealias RaAchievement = RaAchievementBadge

data class RaLeaderboardEntry(
    val rank: Int,
    val user: String,
    val scoreFormatted: String,
)

data class RaLeaderboard(
    val id: Int,
    val title: String,
    val description: String,
    val mem: String = "",
    val format: String = "",
    val lowerIsBetter: Boolean = false,
    val hidden: Boolean = false,
    val entries: List<RaLeaderboardEntry> = emptyList(),
)

data class RaGameSession(
    val gameId: Int,
    val gameTitle: String,
    val gameIconUrl: String,
    val boxArtUrl: String = "",
    val richPresencePatch: String = "",
    val gameHash: String = "",
    val achievements: List<RaAchievementBadge> = emptyList(),
    val leaderboards: List<RaLeaderboard> = emptyList(),
) {
    val totalCount: Int get() = achievements.size
    val unlockedCount: Int get() = achievements.count { it.unlocked || it.unlockedCasual || it.unlockedHardcore }
    val hardcoreUnlockedCount: Int get() = achievements.count { it.unlockedHardcore }
    val casualOnlyCount: Int get() = achievements.count { (it.unlocked || it.unlockedCasual) && !it.unlockedHardcore }
    val softcoreOnlyCount: Int get() = casualOnlyCount
    val missableCount: Int get() = achievements.count { it.type.equals("missable", ignoreCase = true) }
    val totalPoints: Int get() = achievements.sumOf { it.points }
    val earnedPoints: Int get() = achievements.filter { it.unlocked || it.unlockedCasual || it.unlockedHardcore }.sumOf { it.points }
    val hardcoreEarnedPoints: Int get() = achievements.filter { it.unlockedHardcore }.sumOf { it.points }
    val completionPercent: Int get() = if (totalCount == 0) 0 else ((unlockedCount * 100) / totalCount)
    val hardcorePercent: Int get() = if (totalCount == 0) 0 else ((hardcoreUnlockedCount * 100) / totalCount)
    val webUrl: String get() = "https://retroachievements.org/game/$gameId"
}

object RetroAchievementsClient {
    private const val CONNECT_URL = "https://retroachievements.org/dorequest.php"

    @Volatile
    var currentCoreName: String? = "storm-spectrum"

    private val gameIdCache = ConcurrentHashMap<String, Int>()
    private val boxArtCache = ConcurrentHashMap<String, String>()
    private val queueLock = Any()

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .build()
    }

    fun buildUserAgent(activeCoreName: String? = currentCoreName): String {
        val cleanVersion = BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V")
        val coreSeg = activeCoreName?.takeIf { it.isNotBlank() } ?: "storm-spectrum"
        return "STORM-SPECTRUM/$cleanVersion (Android ${Build.VERSION.RELEASE}) $coreSeg/$cleanVersion"
    }

    fun isLoggedIn(): Boolean =
        SpectrumPrefs.isRaEnabled() && SpectrumPrefs.getRaUsername().isNotBlank() && SpectrumPrefs.getRaToken().isNotBlank()

    fun isHardcore(): Boolean = SpectrumPrefs.isRaHardcore()

    fun isLeaderboardPopupsEnabled(): Boolean = SpectrumPrefs.isLeaderboardPopupsEnabled()

    fun setLeaderboardPopupsEnabled(enabled: Boolean) {
        SpectrumPrefs.setLeaderboardPopupsEnabled(enabled)
    }

    private data class HttpPostOutcome(
        val reachable: Boolean,
        val httpCode: Int,
        val json: JSONObject?,
    )

    private fun executeFormPost(params: Map<String, String>, activeCoreName: String? = currentCoreName): HttpPostOutcome {
        val bodyBuilder = FormBody.Builder()
        params.forEach { (k, v) -> bodyBuilder.add(k, v) }
        val req = Request.Builder()
            .url(CONNECT_URL)
            .post(bodyBuilder.build())
            .header("User-Agent", buildUserAgent(activeCoreName))
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string() ?: "{}"
                val parsed = runCatching { JSONObject(text) }.getOrNull()
                HttpPostOutcome(resp.isSuccessful, resp.code, parsed)
            }
        }.getOrElse {
            HttpPostOutcome(false, 0, null)
        }
    }

    private fun enqueuePendingItem(
        kind: String,
        id: Int,
        hardcore: Boolean,
        score: Int,
        hash: String,
    ) {
        synchronized(queueLock) {
            val arr = runCatching { JSONArray(SpectrumPrefs.getRaPendingQueueJson()) }.getOrDefault(JSONArray())
            for (i in 0 until arr.length()) {
                val existing = arr.optJSONObject(i) ?: continue
                if (existing.optString("kind") == kind &&
                    existing.optInt("id") == id &&
                    existing.optBoolean("hardcore") == hardcore &&
                    existing.optInt("score") == score
                ) {
                    return
                }
            }
            arr.put(
                JSONObject().apply {
                    put("kind", kind)
                    put("id", id)
                    put("hardcore", hardcore)
                    put("score", score)
                    put("hash", hash)
                    put("timestamp", System.currentTimeMillis())
                },
            )
            SpectrumPrefs.saveRaPendingQueueJson(arr.toString())
        }
    }

    suspend fun verifyRomHasAchievements(raHash: String): Boolean = withContext(Dispatchers.IO) {
        val clean = raHash.trim().lowercase()
        if (clean.length != 32) return@withContext false
        val persisted = SpectrumPrefs.getCachedRaGameIds()
        persisted[clean]?.let { return@withContext it > 0 }
        val id = resolveGameId(clean)
        persisted[clean] = id
        SpectrumPrefs.saveCachedRaGameIds(persisted)
        id > 0
    }

    fun getCachedProfile(): RaUserProfile {
        val u = SpectrumPrefs.getRaUsername()
        val t = SpectrumPrefs.getRaToken()
        if (u.isBlank() || t.isBlank()) return RaUserProfile(connected = false)
        return RaUserProfile(
            connected = true,
            username = u,
            points = SpectrumPrefs.getRaPoints(),
            softcorePoints = SpectrumPrefs.getRaSoftcorePoints(),
            rank = SpectrumPrefs.getRaRank(),
            motto = SpectrumPrefs.getRaMotto(),
            avatarUrl = "https://media.retroachievements.org/UserPic/${URLEncoder.encode(u, "UTF-8")}.png",
        )
    }

    suspend fun login(username: String, password: String): RaLoginResult = withContext(Dispatchers.IO) {
        val cleanUser = username.trim()
        if (cleanUser.isBlank() || password.isBlank()) {
            return@withContext RaLoginResult(false, error = StormSpectrumApplication.appString(R.string.err_ra_creds_required))
        }
        val outcome = executeFormPost(mapOf("r" to "login2", "u" to cleanUser, "p" to password))
        val obj = outcome.json
        if (obj == null) {
            return@withContext RaLoginResult(
                false,
                error = if (outcome.httpCode > 0) {
                    StormSpectrumApplication.appString(R.string.err_http_fmt, outcome.httpCode)
                } else {
                    StormSpectrumApplication.appString(R.string.err_ra_network)
                },
            )
        }
        if (obj.optBoolean("Success", false)) {
            val user = obj.optString("User", cleanUser)
            val token = obj.optString("Token", "")
            val score = obj.optInt("Score", 0)
            val softScore = obj.optInt("SoftcoreScore", 0)
            val messages = obj.optInt("Messages", 0)
            SpectrumPrefs.setRaCredentials(user, token)
            SpectrumPrefs.setRaProfileStats(score, softScore, SpectrumPrefs.getRaRank(), SpectrumPrefs.getRaMotto())
            flushPendingQueue()
            val profile = RaUserProfile(
                connected = true,
                username = user,
                points = score,
                softcorePoints = softScore,
                rank = SpectrumPrefs.getRaRank(),
                motto = SpectrumPrefs.getRaMotto(),
                avatarUrl = "https://media.retroachievements.org/UserPic/${URLEncoder.encode(user, "UTF-8")}.png",
                unreadMessages = messages,
            )
            RaLoginResult(true, profile = profile, token = token)
        } else {
            val err = obj.optString("Error", "Invalid credentials")
            RaLoginResult(false, error = err)
        }
    }

    suspend fun refreshProfileWithToken(): RaUserProfile = withContext(Dispatchers.IO) {
        val user = SpectrumPrefs.getRaUsername()
        val token = SpectrumPrefs.getRaToken()
        if (user.isBlank() || token.isBlank()) return@withContext RaUserProfile(connected = false)

        val outcome = executeFormPost(mapOf("r" to "login2", "u" to user, "t" to token))
        val obj = outcome.json ?: return@withContext getCachedProfile().copy(
            error = StormSpectrumApplication.appString(R.string.err_ra_offline)
        )
        if (obj.optBoolean("Success", false)) {
            val realUser = obj.optString("User", user)
            val score = obj.optInt("Score", SpectrumPrefs.getRaPoints())
            val softScore = obj.optInt("SoftcoreScore", SpectrumPrefs.getRaSoftcorePoints())
            val messages = obj.optInt("Messages", 0)
            SpectrumPrefs.setRaProfileStats(score, softScore, SpectrumPrefs.getRaRank(), SpectrumPrefs.getRaMotto())
            RaUserProfile(
                connected = true,
                username = realUser,
                points = score,
                softcorePoints = softScore,
                rank = SpectrumPrefs.getRaRank(),
                motto = SpectrumPrefs.getRaMotto(),
                avatarUrl = "https://media.retroachievements.org/UserPic/${URLEncoder.encode(realUser, "UTF-8")}.png",
                unreadMessages = messages,
            )
        } else {
            getCachedProfile().copy(error = obj.optString("Error", "Session expired"))
        }
    }

    suspend fun testConnection(): RaConnectionDiagnostics = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val user = SpectrumPrefs.getRaUsername()
        val token = SpectrumPrefs.getRaToken()
        runCatching {
            val req = if (user.isNotBlank() && token.isNotBlank()) {
                val body = FormBody.Builder().add("r", "login2").add("u", user).add("t", token).build()
                Request.Builder().url(CONNECT_URL).post(body).header("User-Agent", buildUserAgent()).build()
            } else {
                Request.Builder().url("$CONNECT_URL?r=latestclient&e=0").header("User-Agent", buildUserAgent()).build()
            }
            client.newCall(req).execute().use { resp ->
                val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val bodyStr = resp.body?.string() ?: "{}"
                val obj = runCatching { JSONObject(bodyStr) }.getOrDefault(JSONObject())
                val ok = resp.isSuccessful
                val authed = user.isNotBlank() && token.isNotBlank() && obj.optBoolean("Success", false)
                val msg = when {
                    !ok -> StormSpectrumApplication.appString(R.string.err_http_fmt, resp.code)
                    authed -> StormSpectrumApplication.appString(R.string.err_ra_auth_ok_fmt, user, elapsed)
                    user.isNotBlank() -> obj.optString("Error", StormSpectrumApplication.appString(R.string.err_ra_conn_failed))
                    else -> StormSpectrumApplication.appString(R.string.err_ra_reachable_not_signed_fmt, elapsed)
                }
                RaConnectionDiagnostics(ok, elapsed, authed, user, msg)
            }
        }.getOrElse { ex ->
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            RaConnectionDiagnostics(
                false,
                elapsed,
                false,
                user,
                ex.message ?: StormSpectrumApplication.appString(R.string.err_ra_conn_failed),
            )
        }
    }

    suspend fun startSession(gameId: Int, gameHash: String, hardcore: Boolean): Boolean = withContext(Dispatchers.IO) {
        val user = SpectrumPrefs.getRaUsername()
        val token = SpectrumPrefs.getRaToken()
        if (user.isBlank() || token.isBlank() || gameId <= 0) return@withContext false
        val outcome = executeFormPost(
            mapOf(
                "r" to "startsession",
                "u" to user,
                "t" to token,
                "g" to gameId.toString(),
                "m" to gameHash,
                "h" to if (hardcore) "1" else "0",
            )
        )
        val ok = outcome.reachable && (outcome.json?.optBoolean("Success", false) == true)
        if (ok) flushPendingQueue()
        ok
    }

    suspend fun sendPing(
        gameId: Int,
        gameHash: String,
        richPresence: String,
        hardcore: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        val user = SpectrumPrefs.getRaUsername()
        val token = SpectrumPrefs.getRaToken()
        if (user.isBlank() || token.isBlank() || gameId <= 0) return@withContext false
        val outcome = executeFormPost(
            mapOf(
                "r" to "ping",
                "u" to user,
                "t" to token,
                "g" to gameId.toString(),
                "m" to richPresence,
                "h" to if (hardcore) "1" else "0",
                "x" to gameHash,
            )
        )
        val ok = outcome.reachable && (outcome.json?.optBoolean("Success", false) == true)
        if (ok) flushPendingQueue()
        ok
    }

    private fun pendingItemFingerprint(item: JSONObject): String =
        "${item.optString("kind", "achievement")}|${item.optInt("id", 0)}|${item.optBoolean("hardcore", false)}|${item.optInt("score", 0)}|${item.optString("hash", "")}|${item.optLong("timestamp", 0L)}"

    suspend fun awardAchievement(achId: Int, hardcore: Boolean, gameHash: String): Boolean =
        withContext(Dispatchers.IO) {
            val user = SpectrumPrefs.getRaUsername()
            val token = SpectrumPrefs.getRaToken()
            if (user.isBlank() || token.isBlank() || achId <= 0) return@withContext false

            val outcome = executeFormPost(
                mapOf(
                    "r" to "awardachievement",
                    "u" to user,
                    "t" to token,
                    "a" to achId.toString(),
                    "h" to if (hardcore) "1" else "0",
                    "m" to gameHash,
                )
            )
            val json = outcome.json
            if (outcome.reachable && json != null) {
                if (json.optBoolean("Success", false)) {
                    val newScore = json.optInt("Score", -1)
                    val newSoftScore = json.optInt("SoftcoreScore", -1)
                    if (newScore >= 0 || newSoftScore >= 0) {
                        SpectrumPrefs.setRaProfileStats(
                            if (newScore >= 0) newScore else SpectrumPrefs.getRaPoints(),
                            if (newSoftScore >= 0) newSoftScore else SpectrumPrefs.getRaSoftcorePoints(),
                            SpectrumPrefs.getRaRank(),
                            SpectrumPrefs.getRaMotto(),
                        )
                    }
                    return@withContext true
                }
                val errMsg = if (!json.isNull("Error")) json.optString("Error", "") else ""
                if (outcome.httpCode in 200..499 && outcome.httpCode != 429 && errMsg.isNotBlank()) {
                    return@withContext false
                }
            }
            enqueuePendingItem("achievement", achId, hardcore, 0, gameHash)
            false
        }

    suspend fun submitLeaderboard(
        lboardId: Int,
        score: Int,
        gameHash: String,
        hardcore: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!hardcore) return@withContext false
        val user = SpectrumPrefs.getRaUsername()
        val token = SpectrumPrefs.getRaToken()
        if (user.isBlank() || token.isBlank() || lboardId <= 0) return@withContext false

        val outcome = executeFormPost(
            mapOf(
                "r" to "submitlbentry",
                "u" to user,
                "t" to token,
                "i" to lboardId.toString(),
                "s" to score.toString(),
                "m" to gameHash,
            )
        )
        val json = outcome.json
        if (outcome.reachable && json != null) {
            if (json.optBoolean("Success", false)) return@withContext true
            val errMsg = if (!json.isNull("Error")) json.optString("Error", "") else ""
            if (outcome.httpCode in 200..499 && outcome.httpCode != 429 && errMsg.isNotBlank()) {
                return@withContext false
            }
        }
        enqueuePendingItem("leaderboard", lboardId, true, score, gameHash)
        false
    }

    suspend fun flushPendingQueue(): Int = withContext(Dispatchers.IO) {
        val user = SpectrumPrefs.getRaUsername()
        val token = SpectrumPrefs.getRaToken()
        if (user.isBlank() || token.isBlank()) return@withContext 0

        val snapshotItems: List<JSONObject> = synchronized(queueLock) {
            val arr = runCatching { JSONArray(SpectrumPrefs.getRaPendingQueueJson()) }.getOrDefault(JSONArray())
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
        }
        if (snapshotItems.isEmpty()) return@withContext 0

        val completedFingerprints = HashSet<String>()
        var flushed = 0
        for (item in snapshotItems) {
            val fp = pendingItemFingerprint(item)
            val kind = item.optString("kind", "achievement")
            val id = item.optInt("id", 0)
            val hardcore = item.optBoolean("hardcore", false)
            val score = item.optInt("score", 0)
            val hash = item.optString("hash", "")
            if (id <= 0 || (kind == "leaderboard" && !hardcore)) {
                completedFingerprints.add(fp)
                continue
            }

            val params = when (kind) {
                "leaderboard" -> mapOf("r" to "submitlbentry", "u" to user, "t" to token, "i" to id.toString(), "s" to score.toString(), "m" to hash)
                else -> mapOf("r" to "awardachievement", "u" to user, "t" to token, "a" to id.toString(), "h" to if (hardcore) "1" else "0", "m" to hash)
            }
            val outcome = executeFormPost(params)
            val json = outcome.json
            val isSuccess = outcome.reachable && json != null && json.optBoolean("Success", false)
            val errMsg = json?.takeIf { !it.isNull("Error") }?.optString("Error", "").orEmpty()
            val isAlreadyUnlocked = outcome.reachable && json != null &&
                errMsg.contains("already unlocked", ignoreCase = true)
            if (isSuccess || isAlreadyUnlocked) {
                completedFingerprints.add(fp)
                if (isSuccess) flushed++
            }
        }

        if (completedFingerprints.isNotEmpty()) {
            synchronized(queueLock) {
                val currentArr = runCatching { JSONArray(SpectrumPrefs.getRaPendingQueueJson()) }.getOrDefault(JSONArray())
                val remaining = JSONArray()
                for (i in 0 until currentArr.length()) {
                    val curItem = currentArr.optJSONObject(i) ?: continue
                    if (!completedFingerprints.contains(pendingItemFingerprint(curItem))) {
                        remaining.put(curItem)
                    }
                }
                SpectrumPrefs.saveRaPendingQueueJson(remaining.toString())
            }
        }
        flushed
    }

    suspend fun syncPendingSubmissions(): Int = flushPendingQueue()

    suspend fun resolveGameBoxArtUrl(@Suppress("UNUSED_PARAMETER") context: Context, raHash: String): String? =
        withContext(Dispatchers.IO) {
            if (raHash.isBlank()) return@withContext null
            boxArtCache[raHash]?.let { return@withContext it.ifBlank { null } }

            val user = SpectrumPrefs.getRaUsername()
            val token = SpectrumPrefs.getRaToken()
            val gameId = resolveGameId(raHash)
            if (gameId <= 0) {
                boxArtCache[raHash] = ""
                return@withContext null
            }

            if (user.isNotBlank() && token.isNotBlank()) {
                val body = FormBody.Builder()
                    .add("r", "patch")
                    .add("u", user)
                    .add("t", token)
                    .add("g", gameId.toString())
                    .build()
                val req = Request.Builder()
                    .url(CONNECT_URL)
                    .post(body)
                    .header("User-Agent", buildUserAgent())
                    .build()
                val url = runCatching {
                    client.newCall(req).execute().use { resp ->
                        val patch = JSONObject(resp.body?.string() ?: "{}").optJSONObject("PatchData")
                        patch?.optString("ImageBoxArtURL", "")?.ifBlank {
                            patch.optString("ImageIconURL", "")
                        }?.ifBlank {
                            val rel = patch.optString("ImageIcon", "")
                            if (rel.isNotBlank()) "https://media.retroachievements.org$rel" else ""
                        }
                    }
                }.getOrNull()
                if (!url.isNullOrBlank()) {
                    boxArtCache[raHash] = url
                    return@withContext url
                }
            }
            boxArtCache[raHash] = ""
            null
        }

    private fun resolveGameId(raHash: String): Int {
        gameIdCache[raHash]?.let { return it }
        val body = FormBody.Builder().add("r", "gameid").add("m", raHash).build()
        val req = Request.Builder().url(CONNECT_URL).post(body).header("User-Agent", buildUserAgent()).build()
        val id = runCatching {
            client.newCall(req).execute().use { resp ->
                JSONObject(resp.body?.string() ?: "{}").optInt("GameID", 0)
            }
        }.getOrDefault(0)
        if (id > 0) gameIdCache[raHash] = id
        return id
    }

    suspend fun lookupGameSession(raHash: String): RaGameSession? = withContext(Dispatchers.IO) {
        val user = SpectrumPrefs.getRaUsername()
        val token = SpectrumPrefs.getRaToken()
        if (user.isBlank() || token.isBlank() || raHash.isBlank()) return@withContext null

        val gameId = resolveGameId(raHash)
        if (gameId <= 0) return@withContext null

        val casualUnlocks = fetchUnlockIds(user, token, gameId, hardcore = false)
        val hardUnlocks = fetchUnlockIds(user, token, gameId, hardcore = true)

        val patchBody = FormBody.Builder()
            .add("r", "patch")
            .add("u", user)
            .add("t", token)
            .add("g", gameId.toString())
            .build()
        val patchReq = Request.Builder()
            .url(CONNECT_URL)
            .post(patchBody)
            .header("User-Agent", buildUserAgent())
            .build()

        runCatching {
            client.newCall(patchReq).execute().use { resp ->
                val root = JSONObject(resp.body?.string() ?: "{}")
                if (!root.optBoolean("Success", false)) return@use null
                val patchData = root.optJSONObject("PatchData") ?: return@use null
                val title = patchData.optString("Title", "RetroAchievements #$gameId")
                val iconUrl = patchData.optString("ImageIconURL", "").ifBlank {
                    val iconName = patchData.optString("ImageIcon", "")
                    if (iconName.isNotBlank()) "https://media.retroachievements.org$iconName" else ""
                }
                val boxArtUrl = patchData.optString("ImageBoxArtURL", "").ifBlank { iconUrl }
                val rp = patchData.optString("RichPresencePatch", "")
                val arr = patchData.optJSONArray("Achievements")
                val includeUnofficial = SpectrumPrefs.isRaUnofficial()
                val list = mutableListOf<RaAchievementBadge>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val a = arr.optJSONObject(i) ?: continue
                        val flags = a.optInt("Flags", 3)
                        val unofficial = flags != 3
                        if (unofficial && !includeUnofficial) continue
                        val id = a.optInt("ID", 0)
                        val isHard = hardUnlocks.contains(id)
                        val isCasual = isHard || casualUnlocks.contains(id)
                        list.add(
                            RaAchievementBadge(
                                id = id,
                                title = a.optString("Title", ""),
                                description = a.optString("Description", ""),
                                points = a.optInt("Points", 0),
                                badgeName = a.optString("BadgeName", ""),
                                memAddr = a.optString("MemAddr", ""),
                                flags = flags,
                                type = a.optString("Type", ""),
                                isUnofficial = unofficial,
                                unlockedCasual = isCasual,
                                unlocked = isCasual,
                                unlockedHardcore = isHard,
                            ),
                        )
                    }
                }

                val lbs = mutableListOf<RaLeaderboard>()
                val lbArr = patchData.optJSONArray("Leaderboards")
                if (lbArr != null) {
                    for (i in 0 until lbArr.length()) {
                        val lb = lbArr.optJSONObject(i) ?: continue
                        lbs.add(
                            RaLeaderboard(
                                id = lb.optInt("ID", 0),
                                title = lb.optString("Title", ""),
                                description = lb.optString("Description", ""),
                                mem = lb.optString("Mem", ""),
                                format = lb.optString("Format", ""),
                                lowerIsBetter = lb.optInt("LowerIsBetter", 0) != 0 || lb.optBoolean("LowerIsBetter", false),
                                hidden = lb.optInt("Hidden", 0) != 0 || lb.optBoolean("Hidden", false),
                            ),
                        )
                    }
                }
                RaGameSession(
                    gameId = gameId,
                    gameTitle = title,
                    gameIconUrl = iconUrl,
                    boxArtUrl = boxArtUrl,
                    richPresencePatch = rp,
                    gameHash = raHash,
                    achievements = list,
                    leaderboards = lbs,
                )
            }
        }.getOrNull()
    }

    suspend fun fetchLeaderboardEntries(leaderboardId: Int, limit: Int = 15): List<RaLeaderboardEntry> =
        withContext(Dispatchers.IO) {
            val body = FormBody.Builder().add("r", "lbinfo").add("i", leaderboardId.toString()).add("c", limit.toString()).build()
            val req = Request.Builder().url(CONNECT_URL).post(body).header("User-Agent", buildUserAgent()).build()
            runCatching {
                client.newCall(req).execute().use { resp ->
                    val root = JSONObject(resp.body?.string() ?: "{}")
                    val lbData = root.optJSONObject("LeaderboardData") ?: return@use emptyList()
                    val entries = lbData.optJSONArray("Entries") ?: return@use emptyList()
                    val out = mutableListOf<RaLeaderboardEntry>()
                    for (i in 0 until entries.length()) {
                        val e = entries.optJSONObject(i) ?: continue
                        out.add(
                            RaLeaderboardEntry(
                                rank = e.optInt("Rank", i + 1),
                                user = e.optString("User", ""),
                                scoreFormatted = e.optString("FormattedScore", e.optString("Score", "")),
                            ),
                        )
                    }
                    out
                }
            }.getOrDefault(emptyList())
        }

    private fun fetchUnlockIds(user: String, token: String, gameId: Int, hardcore: Boolean): Set<Int> {
        val body = FormBody.Builder()
            .add("r", "unlocks")
            .add("u", user)
            .add("t", token)
            .add("g", gameId.toString())
            .add("h", if (hardcore) "1" else "0")
            .build()
        val req = Request.Builder().url(CONNECT_URL).post(body).header("User-Agent", buildUserAgent()).build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                val obj = JSONObject(resp.body?.string() ?: "{}")
                val arr = obj.optJSONArray("UserUnlocks") ?: return@use emptySet()
                val out = HashSet<Int>(arr.length())
                for (i in 0 until arr.length()) out.add(arr.optInt(i))
                out
            }
        }.getOrDefault(emptySet())
    }
}
