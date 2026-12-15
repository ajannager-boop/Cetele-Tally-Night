package com.kutamerikano.app.core.data

import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject

/** Tüm verilerin JSON dosyası olarak dışa aktarılması / geri yüklenmesi. */
object BackupManager {

  suspend fun exportJson(db: AppDatabase): String {
    val root = JSONObject()
    root.put("version", 1)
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
    return root.toString(2)
  }

  suspend fun importJson(db: AppDatabase, text: String): Boolean {
    val root = try {
      JSONObject(text)
    } catch (_: Exception) {
      return false
    }
    if (root.optString("app") != "cetele") return false
    return try {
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

        val players = root.optJSONArray("players") ?: JSONArray()
        db.playerDao().insertAll(
          (0 until players.length()).map { i ->
            val o = players.getJSONObject(i)
            PlayerEntity(
              id = o.optLong("id"),
              firstName = o.optString("firstName"),
              lastName = o.optString("lastName"),
              colorIndex = o.optInt("colorIndex"),
              createdAt = o.optLong("createdAt"),
            )
          }
        )
        val sessions = root.optJSONArray("sessions") ?: JSONArray()
        db.gameSessionDao().insertAll(
          (0 until sessions.length()).map { i ->
            val o = sessions.getJSONObject(i)
            GameSessionEntity(
              id = o.optLong("id"),
              gameType = o.optString("gameType"),
              configJson = o.optString("configJson", "{}"),
              status = o.optString("status", "ACTIVE"),
              createdAt = o.optLong("createdAt"),
              finishedAt = if (o.isNull("finishedAt")) null else o.optLong("finishedAt"),
            )
          }
        )
        val sessionPlayers = root.optJSONArray("sessionPlayers") ?: JSONArray()
        db.gameSessionDao().insertAllPlayers(
          (0 until sessionPlayers.length()).map { i ->
            val o = sessionPlayers.getJSONObject(i)
            SessionPlayerEntity(
              id = o.optLong("id"),
              sessionId = o.optLong("sessionId"),
              playerId = o.optLong("playerId"),
              seatOrder = o.optInt("seatOrder"),
              teamIndex = if (o.isNull("teamIndex")) null else o.optInt("teamIndex"),
            )
          }
        )
        val rounds = root.optJSONArray("rounds") ?: JSONArray()
        db.roundDao().insertAll(
          (0 until rounds.length()).map { i ->
            val o = rounds.getJSONObject(i)
            RoundEntity(
              id = o.optLong("id"),
              sessionId = o.optLong("sessionId"),
              roundIndex = o.optInt("roundIndex"),
              metaJson = o.optString("metaJson", "{}"),
              note = if (o.isNull("note")) null else o.optString("note"),
              createdAt = o.optLong("createdAt"),
            )
          }
        )
        val scores = root.optJSONArray("scores") ?: JSONArray()
        db.scoreEntryDao().insertAll(
          (0 until scores.length()).map { i ->
            val o = scores.getJSONObject(i)
            ScoreEntryEntity(
              id = o.optLong("id"),
              roundId = o.optLong("roundId"),
              sessionPlayerId = o.optLong("sessionPlayerId"),
              points = o.optInt("points"),
              breakdownJson = o.optString("breakdownJson", "{}"),
              createdAt = o.optLong("createdAt"),
              updatedAt = o.optLong("updatedAt"),
            )
          }
        )
        val penalties = root.optJSONArray("penalties") ?: JSONArray()
        db.penaltyEntryDao().insertAll(
          (0 until penalties.length()).map { i ->
            val o = penalties.getJSONObject(i)
            PenaltyEntryEntity(
              id = o.optLong("id"),
              roundId = o.optLong("roundId"),
              sessionPlayerId = o.optLong("sessionPlayerId"),
              typeKey = o.optString("typeKey"),
              label = o.optString("label"),
              points = o.optInt("points"),
              createdAt = o.optLong("createdAt"),
            )
          }
        )
        val customSeries = root.optJSONArray("customSeries") ?: JSONArray()
        db.customSeriesDao().insertAll(
          (0 until customSeries.length()).map { i ->
            val o = customSeries.getJSONObject(i)
            CustomSeriesEntity(
              id = o.optLong("id"),
              name = o.optString("name"),
              taskKeysJson = o.optString("taskKeysJson"),
              createdAt = o.optLong("createdAt"),
            )
          }
        )
        val customGames = root.optJSONArray("customGames") ?: JSONArray()
        db.customGameDao().insertAll(
          (0 until customGames.length()).map { i ->
            val o = customGames.getJSONObject(i)
            CustomGameEntity(
              id = o.optLong("id"),
              name = o.optString("name"),
              configJson = o.optString("configJson"),
              createdAt = o.optLong("createdAt"),
            )
          }
        )
        val auditLogs = root.optJSONArray("auditLogs") ?: JSONArray()
        db.auditLogDao().insertAll(
          (0 until auditLogs.length()).map { i ->
            val o = auditLogs.getJSONObject(i)
            AuditLogEntity(
              id = o.optLong("id"),
              sessionId = o.optLong("sessionId"),
              roundIndex = o.optInt("roundIndex"),
              playerId = o.optLong("playerId"),
              field = o.optString("field", "score"),
              oldPoints = o.optInt("oldPoints"),
              newPoints = o.optInt("newPoints"),
              createdAt = o.optLong("createdAt"),
            )
          }
        )
      }
      true
    } catch (_: Exception) {
      false
    }
  }
}
