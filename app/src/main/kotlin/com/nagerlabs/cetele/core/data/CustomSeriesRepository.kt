package com.nagerlabs.cetele.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class CustomSeries(
  val id: Long,
  val name: String,
  val taskKeys: List<String>,
)

class CustomSeriesRepository(private val db: AppDatabase) {
  private val dao = db.customSeriesDao()

  fun observeCustomSeries(): Flow<List<CustomSeries>> =
    dao.observeAll().map { entities -> entities.map { it.toDomain() } }

  suspend fun create(name: String, taskKeys: List<String>): Long =
    dao.insert(
      CustomSeriesEntity(
        name = name.trim(),
        taskKeysJson = taskKeys.joinToString(","),
      )
    )

  suspend fun delete(id: Long) {
    dao.deleteById(id)
  }

  suspend fun getById(id: Long): CustomSeries? = dao.getById(id)?.toDomain()

  companion object {
    fun encodeTaskKeys(taskKeys: List<String>): String = taskKeys.joinToString(",")

    fun decodeTaskKeys(raw: String): List<String> =
      raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
  }
}

private fun CustomSeriesEntity.toDomain(): CustomSeries =
  CustomSeries(
    id = id,
    name = name,
    taskKeys = CustomSeriesRepository.decodeTaskKeys(taskKeysJson),
  )
