package com.kutamerikano.app.ui

import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Çift dokunma koruması: bir işlem sürerken ikinci çağrıyı reddeder.
 *
 * ViewModel'lar el kaydı / tur açma / ceza ekleme gibi yazma işlemlerini
 * bununla sarar; ikinci dokunma, benzersizlik kısıtına çarpıp
 * SQLiteConstraintException ile crash etmek yerine sessizce yok sayılır.
 * [inProgress] arayüzde butonları devre dışı bırakmak için gözlenebilir.
 */
class DoubleTapGuard {
  private val busy = AtomicBoolean(false)
  private val _inProgress = MutableStateFlow(false)
  val inProgress: StateFlow<Boolean> = _inProgress

  /** İşlemi başlatır; zaten süren bir işlem varsa false döner. */
  fun tryAcquire(): Boolean {
    if (!busy.compareAndSet(false, true)) return false
    _inProgress.value = true
    return true
  }

  /** İşlem bittiğinde (finally içinde) çağrılır. */
  fun release() {
    busy.set(false)
    _inProgress.value = false
  }
}
