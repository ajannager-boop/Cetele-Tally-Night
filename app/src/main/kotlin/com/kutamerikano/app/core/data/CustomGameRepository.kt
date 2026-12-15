package com.kutamerikano.app.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class CustomGame(
  val id: Long,
  val name: String,
  val config: Map<String, String>,
)

class CustomGameRepository(private val db: AppDatabase) {
  private val dao = db.customGameDao()

  fun observeCustomGames(): Flow<List<CustomGame>> =
    dao.observeAll().map { entities -> entities.map { it.toDomain() } }

  suspend fun create(name: String, config: Map<String, String>): Long =
    dao.insert(
      CustomGameEntity(
        name = name.trim(),
        configJson = KutGameRepository.encodeMeta(
          config + ("name" to GameDefinitionsSanitizer.sanitize(name.trim()))
        ),
      )
    )

  suspend fun delete(id: Long) {
    dao.deleteById(id)
  }

  suspend fun getById(id: Long): CustomGame? = dao.getById(id)?.toDomain()

  private fun CustomGameEntity.toDomain(): CustomGame =
    CustomGame(
      id = id,
      name = name,
      config = KutGameRepository.decodeMeta(configJson),
    )
}

object GameDefinitionsSanitizer {
  fun sanitize(value: String): String =
    value.replace(";", " ").replace("=", " ").replace(",", " ").replace("|", " ").trim()
}
