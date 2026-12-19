package com.kutamerikano.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SnapshotMutationPolicy
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.structuralEqualityPolicy

/**
 * Form alanları için döndürme / süreç ölümü dayanıklı durum yardımcıları.
 *
 * Anahtar (key) oturum + panel + alan içerir: süreç ölümü sonrası aynı
 * oturumun formu geri gelir, başka oturumun formu sızmaz. [inputs] ise
 * (oturum, el, undo token'ı) değişince durumu sıfırlayıp [init] ile yeniden
 * başlatır; böylece yeni ele geçiş boş formla, undo ise geri alınan elin
 * meta'sından türetilen girişlerle açılır. Token anahtara konmaz: süreç
 * ölümünde ViewModel'deki token sıfırlanır ama kayıtlı form yine de
 * geri yüklenmelidir (ilk kompozisyonda inputs karşılaştırması yapılmaz).
 *
 * Özel key kullanımı bilinçlidir (deprecated uyarısı bastırılır): konumsal
 * anahtar, döndürmede dar/geniş düzen değişince (panel LazyColumn öğesinden
 * iki sütunlu düzene geçer) formu kaybettirir ve oturum ayrımı yapmaz.
 * Buradaki anahtarlar benzersiz ve oturuma bağlıdır; paylaşım çakışması yok.
 */

/** Oyuncu id → değer haritası (skor/el/durum girişleri). Değer String ya da Int olmalı. */
@Suppress("DEPRECATION")
@Composable
fun <V : Any> rememberSaveablePlayerMap(
  key: String,
  inputs: Array<out Any?>,
  init: () -> Map<Long, V>,
): SnapshotStateMap<Long, V> =
  rememberSaveable(
    inputs = inputs,
    saver =
      mapSaver<SnapshotStateMap<Long, V>>(
        save = { map -> map.entries.associate { it.key.toString() to it.value } },
        restore = { saved ->
          mutableStateMapOf<Long, V>().apply {
            saved.forEach { (k, v) ->
              @Suppress("UNCHECKED_CAST")
              k.toLongOrNull()?.let { put(it, v as V) }
            }
          }
        },
      ),
    key = key,
  ) {
    mutableStateMapOf<Long, V>().apply { putAll(init()) }
  }

/** Taraf indeksi → metin haritası (örn. Pişti kart sayıları). */
@Suppress("DEPRECATION")
@Composable
fun rememberSaveableSideTextMap(
  key: String,
  inputs: Array<out Any?>,
  init: () -> Map<Int, String>,
): SnapshotStateMap<Int, String> =
  rememberSaveable(
    inputs = inputs,
    saver =
      mapSaver<SnapshotStateMap<Int, String>>(
        save = { map -> map.entries.associate { it.key.toString() to it.value } },
        restore = { saved ->
          mutableStateMapOf<Int, String>().apply {
            saved.forEach { (k, v) -> k.toIntOrNull()?.let { put(it, v as String) } }
          }
        },
      ),
    key = key,
  ) {
    mutableStateMapOf<Int, String>().apply { putAll(init()) }
  }

/** Seçili oyuncu (null = seçim yok). Oyuncu id'leri pozitif olduğu için -1 null demek. */
@Suppress("DEPRECATION")
@Composable
fun rememberSaveableNullablePlayerId(
  key: String,
  inputs: Array<out Any?>,
  init: () -> Long?,
): MutableState<Long?> =
  rememberSaveable(
    inputs = inputs,
    saver =
      listSaver<MutableState<Long?>, Long>(
        save = { listOf(it.value ?: -1L) },
        restore = { mutableStateOf(it.firstOrNull()?.takeIf { id -> id > 0 }) },
      ),
    key = key,
  ) {
    mutableStateOf(init())
  }

/** Null olabilen metin seçimi (örn. King bölüm anahtarı; boş metin null demek). */
@Suppress("DEPRECATION")
@Composable
fun rememberSaveableNullableString(
  key: String,
  inputs: Array<out Any?>,
  init: () -> String?,
): MutableState<String?> =
  rememberSaveable(
    inputs = inputs,
    saver =
      listSaver<MutableState<String?>, String>(
        save = { listOf(it.value.orEmpty()) },
        restore = { mutableStateOf(it.firstOrNull()?.takeIf { value -> value.isNotEmpty() }) },
      ),
    key = key,
  ) {
    mutableStateOf(init())
  }

/** Basit (String/Int/Boolean) form alanı. */
@Suppress("DEPRECATION")
@Composable
fun <T : Any> rememberSaveableFormValue(
  key: String,
  inputs: Array<out Any?>,
  policy: SnapshotMutationPolicy<T> = structuralEqualityPolicy(),
  init: () -> T,
): MutableState<T> =
  rememberSaveable(inputs = inputs, key = key) { mutableStateOf(init(), policy) }

/** Enum form alanı; adı saklanır, bilinmeyen ad varsayılana düşer. */
@Suppress("DEPRECATION")
@Composable
inline fun <reified T : Enum<T>> rememberSaveableEnum(
  key: String,
  inputs: Array<out Any?>,
  crossinline init: () -> T,
): MutableState<T> {
  val saver: Saver<MutableState<T>, Any> =
    listSaver<MutableState<T>, String>(
      save = { listOf(it.value.name) },
      restore = { saved ->
        mutableStateOf(
          enumValues<T>().firstOrNull { it.name == saved.firstOrNull() } ?: init()
        )
      },
    )
  return rememberSaveable(inputs = inputs, saver = saver, key = key) {
    mutableStateOf(init())
  }
}

/** Liste form alanı; her öğe metne kodlanarak saklanır (örn. Pişti tarafları). */
@Suppress("DEPRECATION")
@Composable
fun <T> rememberSaveableFormList(
  key: String,
  inputs: Array<out Any?>,
  encode: (T) -> String,
  decode: (String?) -> T,
  init: () -> List<T>,
): SnapshotStateList<T> =
  rememberSaveable(
    inputs = inputs,
    saver =
      listSaver<SnapshotStateList<T>, String>(
        save = { list -> list.map(encode) },
        restore = { saved ->
          mutableStateListOf<T>().apply { addAll(saved.map { decode(it) }) }
        },
      ),
    key = key,
  ) {
    mutableStateListOf<T>().apply { addAll(init()) }
  }
