package com.nagerlabs.cetele.core.data

import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Player(
  val id: Long,
  val firstName: String,
  val lastName: String = "",
  val colorIndex: Int = 0,
  val archived: Boolean = false,
) {
  val fullName: String get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
  val initials: String
    get() =
      listOf(firstName, lastName)
        .filter { it.isNotBlank() }
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "?" }
}

class PlayerRepository(private val dao: PlayerDao) {

  val players: Flow<List<Player>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

  val playerCount: Flow<Int> = dao.observeCount()

  suspend fun addPlayer(firstName: String, lastName: String): Long {
    val existing = dao.getAllOnce()
    val colorIndex = if (existing.isEmpty()) 0 else (existing.maxOf { it.colorIndex } + 1) % COLOR_COUNT
    return dao.insert(
      PlayerEntity(
        firstName = normalizeSpaces(firstName),
        lastName = normalizeSpaces(lastName),
        colorIndex = colorIndex,
      )
    )
  }

  suspend fun updatePlayer(player: Player) {
    val current = dao.getById(player.id) ?: return
    dao.update(
      current.copy(
        firstName = normalizeSpaces(player.firstName),
        lastName = normalizeSpaces(player.lastName),
      )
    )
  }

  /**
   * Oyuncuyu arşivler (soft-delete): listelerden ve kurulum seçimlerinden
   * kalkar ama geçmiş oyunları/istatistikleri/profili korunur. Aynı isimle
   * yeni oyuncu eklenebilir.
   */
  suspend fun deletePlayer(player: Player) {
    dao.getById(player.id)?.let { dao.update(it.copy(archived = true)) }
  }

  suspend fun isDuplicate(firstName: String, lastName: String, excludeId: Long? = null): Boolean {
    val key = normalizedNameKey(firstName, lastName)
    if (key.isEmpty()) return false
    // Arşivli oyuncu mükerrer sayılmaz; aynı isimle yenisi eklenebilir.
    return dao.getAllOnce().any { existing ->
      !existing.archived &&
        existing.id != excludeId &&
        normalizedNameKey(existing.firstName, existing.lastName) == key
    }
  }

  companion object {
    const val COLOR_COUNT = 8

    fun normalizeSpaces(value: String): String = value.trim().replace(Regex("\\s+"), " ")

    fun normalizedNameKey(firstName: String, lastName: String): String =
      normalizeSpaces("$firstName $lastName").lowercase(Locale.forLanguageTag("tr"))
  }
}

private fun PlayerEntity.toDomain(): Player =
  Player(
    id = id,
    firstName = firstName,
    lastName = lastName,
    colorIndex = colorIndex,
    archived = archived,
  )
