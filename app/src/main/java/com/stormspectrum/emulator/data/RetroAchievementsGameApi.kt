package com.stormspectrum.emulator.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject

internal suspend fun RetroAchievementsClient.resolveGameBoxArtUrlImpl(
    @Suppress("UNUSED_PARAMETER") context: Context,
    raHash: String,
): String? = withContext(Dispatchers.IO) {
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
            .url(RetroAchievementsClient.CONNECT_URL)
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

internal fun RetroAchievementsClient.resolveGameId(raHash: String): Int {
    gameIdCache[raHash]?.let { return it }
    val body = FormBody.Builder().add("r", "gameid").add("m", raHash).build()
    val req = Request.Builder()
        .url(RetroAchievementsClient.CONNECT_URL)
        .post(body)
        .header("User-Agent", buildUserAgent())
        .build()
    val id = runCatching {
        client.newCall(req).execute().use { resp ->
            JSONObject(resp.body?.string() ?: "{}").optInt("GameID", 0)
        }
    }.getOrDefault(0)
    if (id > 0) gameIdCache[raHash] = id
    return id
}

internal suspend fun RetroAchievementsClient.lookupGameSessionImpl(raHash: String): RaGameSession? =
    withContext(Dispatchers.IO) {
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
            .url(RetroAchievementsClient.CONNECT_URL)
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

internal suspend fun RetroAchievementsClient.fetchLeaderboardEntriesImpl(
    leaderboardId: Int,
    limit: Int = 15,
): List<RaLeaderboardEntry> = withContext(Dispatchers.IO) {
    val body = FormBody.Builder().add("r", "lbinfo").add("i", leaderboardId.toString()).add("c", limit.toString()).build()
    val req = Request.Builder()
        .url(RetroAchievementsClient.CONNECT_URL)
        .post(body)
        .header("User-Agent", buildUserAgent())
        .build()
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

private fun RetroAchievementsClient.fetchUnlockIds(
    user: String,
    token: String,
    gameId: Int,
    hardcore: Boolean,
): Set<Int> {
    val body = FormBody.Builder()
        .add("r", "unlocks")
        .add("u", user)
        .add("t", token)
        .add("g", gameId.toString())
        .add("h", if (hardcore) "1" else "0")
        .build()
    val req = Request.Builder()
        .url(RetroAchievementsClient.CONNECT_URL)
        .post(body)
        .header("User-Agent", buildUserAgent())
        .build()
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
