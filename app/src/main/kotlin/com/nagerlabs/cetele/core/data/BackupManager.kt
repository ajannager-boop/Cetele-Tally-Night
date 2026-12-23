package com.nagerlabs.cetele.core.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Tüm verilerin JSON dosyası olarak dışa aktarılması / geri yüklenmesi.
 *
 * İçe aktarma güvenliği: dosya önce tamamen ayrıştırılıp doğrulanır
 * (sürüm, zorunlu diziler, tip kontrolleri, ID benzersizliği, FK
 * tutarlılığı). Doğrulama geçmezse hiçbir tabloya dokunulmaz; bozuk ya da
 * eksik bir dosya mevcut veriyi silemez.
 */
object BackupManager {

  data class BackupPreview(
    val playerCount: Int,
    val gameCount: Int,
    val activeGameCount: Int,
    val roundCount: Int,
  )

  /** İçe aktarılabilecek en büyük yedek dosyası (10 MB). */
  const val MAX_BACKUP_BYTES = 10 * 1024 * 1024

  private const val BACKUP_VERSION = 1

  suspend fun exportJson(db: AppDatabase): String =
    // Okuma + JSON üretimi ana thread'i kilitlemesin diye IO'da çalışır.
    withContext(Dispatchers.IO) {
      // Tutarlı anlık görüntü: tüm tablolar tek transaction içinde okunur.
      db.withTransaction {
      val root = JSONObject()
      root.put("version", BACKUP_VERSION)
      root.put("app", "cetele")
      root.put(
        "players",
        JSONArray().apply {
          db.playerDao().getAllOnce().forEach { e ->
            put(
              JSONObject().apply {
                put("id", e.id)
                put("firstName", e.firstName)
                put("lastName", e.lastName)
                put("colorIndex", e.colorIndex)
                put("createdAt", e.createdAt)
                put("archived", e.archived)
              }
            )
          }
        },
      )
      root.put(
        "sessions",
        JSONArray().apply {
          db.gameSessionDao().getAllOnce().forEach { e ->
            put(
              JSONObject().apply {
                put("id", e.id)
                put("gameType", e.gameType)
                put("configJson", e.configJson)
                put("status", e.status)
                put("createdAt", e.createdAt)
                put("finishedAt", e.finishedAt ?: JSONObject.NULL)
              }
            )
          }
        },
      )
      root.put(
        "sessionPlayers",
        JSONArray().apply {
          db.gameSessionDao().getAllPlayersOnce().forEach { e ->
            put(
              JSONObject().apply {
                put("id", e.id)
                put("sessionId", e.sessionId)
                put("playerId", e.playerId)
                put("seatOrder", e.seatOrder)
                put("teamIndex", e.teamIndex ?: JSONObject.NULL)
              }
            )
          }
        },
      )
      root.put(
        "rounds",
        JSONArray().apply {
          db.roundDao().getAllOnce().forEach { e ->
            put(
              JSONObject().apply {
                put("id", e.id)
                put("sessionId", e.sessionId)
                put("roundIndex", e.roundIndex)
                put("metaJson", e.metaJson)
                put("note", e.note ?: JSONObject.NULL)
                put("createdAt", e.createdAt)
              }
            )
          }
        },
      )
      root.put(
        "scores",
        JSONArray().apply {
          db.scoreEntryDao().getAllOnce().forEach { e ->
            put(
              JSONObject().apply {
                put("id", e.id)
                put("roundId", e.roundId)
                put("sessionPlayerId", e.sessionPlayerId)
                put("points", e.points)
                put("breakdownJson", e.breakdownJson)
                put("createdAt", e.createdAt)
                put("updatedAt", e.updatedAt)
              }
            )
          }
        },
      )
      root.put(
        "penalties",
        JSONArray().apply {
          db.penaltyEntryDao().getAllOnce().forEach { e ->
            put(
              JSONObject().apply {
                put("id", e.id)
                put("roundId", e.roundId)
                put("sessionPlayerId", e.sessionPlayerId)
                put("typeKey", e.typeKey)
                put("label", e.label)
                put("points", e.points)
                put("createdAt", e.createdAt)
              }
            )
          }
        },
      )
      root.put(
        "customSeries",
        JSONArray().apply {
          db.customSeriesDao().getAllOnce().forEach { e ->
            put(
              JSONObject().apply {
                put("id", e.id)
                put("name", e.name)
                put("taskKeysJson", e.taskKeysJson)
                put("createdAt", e.createdAt)
              }
            )
          }
        },
      )
      root.put(
        "customGames",
        JSONArray().apply {
          db.customGameDao().getAllOnce().forEach { e ->
            put(
              JSONObject().apply {
                put("id", e.id)
                put("name", e.name)
                put("configJson", e.configJson)
                put("createdAt", e.createdAt)
              }
            )
          }
        },
      )
      root.put(
        "auditLogs",
        JSONArray().apply {
          db.auditLogDao().getAllOnce().forEach { e ->
            put(
              JSONObject().apply {
                put("id", e.id)
                put("sessionId", e.sessionId)
                put("roundIndex", e.roundIndex)
                put("playerId", e.playerId)
                put("field", e.field)
                put("oldPoints", e.oldPoints)
                put("newPoints", e.newPoints)
                put("createdAt", e.createdAt)
              }
            )
          }
        },
      )
        root.toString(2)
      }
    }

  suspend fun importJson(db: AppDatabase, text: String): Boolean =
    // Ayrıştırma + doğrulama + yazma ana thread'i kilitlemesin diye IO'da.
    withContext(Dispatchers.IO) {
      if (text.length > MAX_BACKUP_BYTES) return@withContext false
      // Önce tam doğrulama; geçmezse mevcut veriye hiç dokunulmaz.
      val parsed = parseAndValidate(text) ?: return@withContext false
      try {
      db.withTransaction {
        db.auditLogDao().deleteAll()
        db.penaltyEntryDao().deleteAll()
        db.scoreEntryDao().deleteAll()
        db.roundDao().deleteAll()
        db.gameSessionDao().deleteAllPlayers()
        db.gameSessionDao().deleteAllSessions()
        db.customSeriesDao().deleteAll()
        db.customGameDao().deleteAll()
        db.playerDao().deleteAll()

        db.playerDao().insertAll(parsed.players)
        db.gameSessionDao().insertAll(parsed.sessions)
        db.gameSessionDao().insertAllPlayers(parsed.sessionPlayers)
        db.roundDao().insertAll(parsed.rounds)
        db.scoreEntryDao().insertAll(parsed.scores)
        db.penaltyEntryDao().insertAll(parsed.penalties)
        db.customSeriesDao().insertAll(parsed.customSeries)
        db.customGameDao().insertAll(parsed.customGames)
        db.auditLogDao().insertAll(parsed.auditLogs)
      }
        true
      } catch (_: Exception) {
        false
      } catch (_: StackOverflowError) {
        false
      }
    }

  fun previewJson(text: String): BackupPreview? {
    if (text.length > MAX_BACKUP_BYTES) return null
    val parsed = parseAndValidate(text) ?: return null
    return BackupPreview(
      playerCount = parsed.players.size,
      gameCount = parsed.sessions.size,
      activeGameCount = parsed.sessions.count { it.status == "ACTIVE" },
      roundCount = parsed.rounds.size,
    )
  }

  internal data class ParsedBackup(
    val players: List<PlayerEntity>,
    val sessions: List<GameSessionEntity>,
    val sessionPlayers: List<SessionPlayerEntity>,
    val rounds: List<RoundEntity>,
    val scores: List<ScoreEntryEntity>,
    val penalties: List<PenaltyEntryEntity>,
    val customSeries: List<CustomSeriesEntity>,
    val customGames: List<CustomGameEntity>,
    val auditLogs: List<AuditLogEntity>,
  )

  /**
   * Metni ayrıştırır ve doğrular; herhangi bir sorun varsa null döner.
   * Tip kontrolleri ayrıştırma sırasında (katı getter'lar), benzersizlik ve
   * FK kontrolleri [validate] içinde yapılır.
   */
  /** JSON iç içe derinliği üst sınırı; aşan dosya ayrıştırılmadan reddedilir. */
  internal const val MAX_JSON_DEPTH = 100

  /**
   * Metindeki en büyük iç içe derinlik sınırı aşıyor mu? String içindeki
   * parantezler sayılmaz. Derin iç içe JSON, org.json ayrıştırıcısında
   * StackOverflowError ile crash edebileceği için önceden elenir.
   */
  internal fun exceedsMaxDepth(text: String, maxDepth: Int = MAX_JSON_DEPTH): Boolean {
    var depth = 0
    var inString = false
    var escaped = false
    for (c in text) {
      when {
        inString -> {
          when {
            escaped -> escaped = false
            c == '\\' -> escaped = true
            c == '"' -> inString = false
          }
        }
        c == '"' -> inString = true
        c == '{' || c == '[' -> {
          depth++
          if (depth > maxDepth) return true
        }
        c == '}' || c == ']' -> if (depth > 0) depth--
      }
    }
    return false
  }

  internal fun parseAndValidate(text: String): ParsedBackup? {
    if (exceedsMaxDepth(text)) return null
    val root =
      try {
        JSONObject(text)
      } catch (_: Exception) {
        return null
      } catch (_: StackOverflowError) {
        return null
      }
    return try {
      if (root.opt("app") != "cetele") return null
      // Sürüm zorunlu ve desteklenen aralıkta olmalı.
      val version = root.reqInt("version")
      if (version !in 1..BACKUP_VERSION) return null

      val parsed =
        ParsedBackup(
          players =
            root.reqArray("players").objects().map { o ->
              PlayerEntity(
                id = o.reqLong("id"),
                firstName = o.reqString("firstName"),
                lastName = o.optStringOr("lastName", ""),
                colorIndex = o.optIntOr("colorIndex", 0),
                createdAt = o.optLongOr("createdAt", 0L),
                // Eski yedeklerde yok; yoksa arşivsiz kabul edilir.
                archived = o.optBooleanOr("archived", false),
              )
            },
          sessions =
            root.reqArray("sessions").objects().map { o ->
              GameSessionEntity(
                id = o.reqLong("id"),
                gameType = o.reqString("gameType"),
                configJson = o.optStringOr("configJson", "{}"),
                status = o.optStringOr("status", "ACTIVE"),
                createdAt = o.optLongOr("createdAt", 0L),
                finishedAt = o.optNullableLong("finishedAt"),
              )
            },
          sessionPlayers =
            root.reqArray("sessionPlayers").objects().map { o ->
              SessionPlayerEntity(
                id = o.reqLong("id"),
                sessionId = o.reqLong("sessionId"),
                playerId = o.reqLong("playerId"),
                seatOrder = o.reqInt("seatOrder"),
                teamIndex = o.optNullableInt("teamIndex"),
              )
            },
          rounds =
            root.reqArray("rounds").objects().map { o ->
              RoundEntity(
                id = o.reqLong("id"),
                sessionId = o.reqLong("sessionId"),
                roundIndex = o.reqInt("roundIndex"),
                metaJson = o.optStringOr("metaJson", "{}"),
                note = o.optNullableString("note"),
                createdAt = o.optLongOr("createdAt", 0L),
              )
            },
          scores =
            root.reqArray("scores").objects().map { o ->
              ScoreEntryEntity(
                id = o.reqLong("id"),
                roundId = o.reqLong("roundId"),
                sessionPlayerId = o.reqLong("sessionPlayerId"),
                points = o.reqInt("points"),
                breakdownJson = o.optStringOr("breakdownJson", "{}"),
                createdAt = o.optLongOr("createdAt", 0L),
                updatedAt = o.optLongOr("updatedAt", 0L),
              )
            },
          penalties =
            root.reqArray("penalties").objects().map { o ->
              PenaltyEntryEntity(
                id = o.reqLong("id"),
                roundId = o.reqLong("roundId"),
                sessionPlayerId = o.reqLong("sessionPlayerId"),
                typeKey = o.reqString("typeKey"),
                label = o.reqString("label"),
                points = o.reqInt("points"),
                createdAt = o.optLongOr("createdAt", 0L),
              )
            },
          customSeries =
            root.reqArray("customSeries").objects().map { o ->
              CustomSeriesEntity(
                id = o.reqLong("id"),
                name = o.reqString("name"),
                taskKeysJson = o.optStringOr("taskKeysJson", ""),
                createdAt = o.optLongOr("createdAt", 0L),
              )
            },
          customGames =
            root.reqArray("customGames").objects().map { o ->
              CustomGameEntity(
                id = o.reqLong("id"),
                name = o.reqString("name"),
                configJson = o.optStringOr("configJson", ""),
                createdAt = o.optLongOr("createdAt", 0L),
              )
            },
          auditLogs =
            root.reqArray("auditLogs").objects().map { o ->
              AuditLogEntity(
                id = o.reqLong("id"),
                sessionId = o.reqLong("sessionId"),
                roundIndex = o.reqInt("roundIndex"),
                playerId = o.reqLong("playerId"),
                field = o.optStringOr("field", "score"),
                oldPoints = o.reqInt("oldPoints"),
                newPoints = o.reqInt("newPoints"),
                createdAt = o.optLongOr("createdAt", 0L),
              )
            },
        )
      if (validate(parsed)) parsed else null
    } catch (_: Exception) {
      null
    } catch (_: StackOverflowError) {
      null
    }
  }

  /** Benzersizlik, FK tutarlılığı ve temel değer kontrolleri (saf Kotlin). */
  internal fun validate(b: ParsedBackup): Boolean {
    fun <T> idsUniquePositive(items: List<T>, id: (T) -> Long): Boolean {
      val seen = HashSet<Long>()
      return items.all { val v = id(it); v > 0 && seen.add(v) }
    }
    if (!idsUniquePositive(b.players) { it.id }) return false
    if (!idsUniquePositive(b.sessions) { it.id }) return false
    if (!idsUniquePositive(b.sessionPlayers) { it.id }) return false
    if (!idsUniquePositive(b.rounds) { it.id }) return false
    if (!idsUniquePositive(b.scores) { it.id }) return false
    if (!idsUniquePositive(b.penalties) { it.id }) return false
    if (!idsUniquePositive(b.customSeries) { it.id }) return false
    if (!idsUniquePositive(b.customGames) { it.id }) return false
    if (!idsUniquePositive(b.auditLogs) { it.id }) return false

    if (b.players.any { it.firstName.isBlank() || it.colorIndex < 0 || it.createdAt < 0 }) {
      return false
    }
    if (
      b.sessions.any {
        it.gameType.isBlank() ||
          it.status !in setOf("ACTIVE", "FINISHED") ||
          it.createdAt < 0 ||
          (it.finishedAt != null && it.finishedAt < 0)
      }
    ) {
      return false
    }
    if (b.customSeries.any { it.name.isBlank() || it.createdAt < 0 }) return false
    if (b.customGames.any { it.name.isBlank() || it.createdAt < 0 }) return false

    val playerIds = b.players.mapTo(HashSet()) { it.id }
    val sessionIds = b.sessions.mapTo(HashSet()) { it.id }
    val sessionPlayerById = b.sessionPlayers.associateBy { it.id }
    val roundById = b.rounds.associateBy { it.id }

    // session_players -> players / sessions + benzersizlik kısıtları
    val seatKeys = HashSet<Pair<Long, Int>>()
    val memberKeys = HashSet<Pair<Long, Long>>()
    for (sp in b.sessionPlayers) {
      if (sp.sessionId !in sessionIds || sp.playerId !in playerIds) return false
      if (sp.seatOrder < 0 || (sp.teamIndex != null && sp.teamIndex < 0)) return false
      if (!memberKeys.add(sp.sessionId to sp.playerId)) return false
      if (!seatKeys.add(sp.sessionId to sp.seatOrder)) return false
    }
    // rounds -> sessions
    val roundKeys = HashSet<Pair<Long, Int>>()
    for (r in b.rounds) {
      if (r.sessionId !in sessionIds || r.roundIndex < 0 || r.createdAt < 0) return false
      if (!roundKeys.add(r.sessionId to r.roundIndex)) return false
    }
    // scores -> rounds / session_players (aynı oturuma ait olmalı)
    val scoreKeys = HashSet<Pair<Long, Long>>()
    for (s in b.scores) {
      val round = roundById[s.roundId] ?: return false
      val sp = sessionPlayerById[s.sessionPlayerId] ?: return false
      if (sp.sessionId != round.sessionId) return false
      if (s.createdAt < 0 || s.updatedAt < 0) return false
      if (!scoreKeys.add(s.roundId to s.sessionPlayerId)) return false
    }
    // penalties -> rounds / session_players (aynı oturuma ait olmalı)
    for (p in b.penalties) {
      val round = roundById[p.roundId] ?: return false
      val sp = sessionPlayerById[p.sessionPlayerId] ?: return false
      if (sp.sessionId != round.sessionId) return false
      if (p.createdAt < 0) return false
    }
    // audit_logs -> sessions (playerId FK değil; eski yedeklerde silinmiş
    // oyuncuya ait kayıt kalmış olabilir, o yüzden oyuncu kontrolü yok)
    for (a in b.auditLogs) {
      if (a.sessionId !in sessionIds || a.roundIndex < 0 || a.createdAt < 0) return false
    }
    return true
  }

  // --- Katı JSON getter'ları: yanlış tip IllegalArgumentException fırlatır ---

  private fun JSONObject.reqArray(key: String): JSONArray =
    opt(key) as? JSONArray ?: throw IllegalArgumentException("missing array: $key")

  private fun JSONArray.objects(): List<JSONObject> =
    (0 until length()).map { i ->
      get(i) as? JSONObject ?: throw IllegalArgumentException("array element is not an object")
    }

  private fun JSONObject.reqLong(key: String): Long =
    when (val v = opt(key)) {
      is Int -> v.toLong()
      is Long -> v
      else -> throw IllegalArgumentException("missing/invalid long: $key")
    }

  private fun JSONObject.reqInt(key: String): Int =
    when (val v = opt(key)) {
      is Int -> v
      is Long ->
        if (v in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) v.toInt()
        else throw IllegalArgumentException("int out of range: $key")
      else -> throw IllegalArgumentException("missing/invalid int: $key")
    }

  private fun JSONObject.reqString(key: String): String =
    opt(key) as? String ?: throw IllegalArgumentException("missing/invalid string: $key")

  private fun JSONObject.optLongOr(key: String, default: Long): Long =
    if (!has(key) || isNull(key)) default else reqLong(key)

  private fun JSONObject.optIntOr(key: String, default: Int): Int =
    if (!has(key) || isNull(key)) default else reqInt(key)

  private fun JSONObject.optStringOr(key: String, default: String): String =
    if (!has(key) || isNull(key)) default else reqString(key)

  private fun JSONObject.optBooleanOr(key: String, default: Boolean): Boolean =
    if (!has(key) || isNull(key)) default
    else opt(key) as? Boolean ?: throw IllegalArgumentException("invalid boolean: $key")

  private fun JSONObject.optNullableLong(key: String): Long? =
    if (!has(key) || isNull(key)) null else reqLong(key)

  private fun JSONObject.optNullableInt(key: String): Int? =
    if (!has(key) || isNull(key)) null else reqInt(key)

  private fun JSONObject.optNullableString(key: String): String? =
    if (!has(key) || isNull(key)) null else reqString(key)
}
