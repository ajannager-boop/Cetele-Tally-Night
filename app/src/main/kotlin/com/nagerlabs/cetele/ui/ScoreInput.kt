package com.nagerlabs.cetele.ui

/** Elle girilebilecek en büyük mutlak skor. */
const val MAX_MANUAL_SCORE = 1_000_000

/**
 * Manuel skor metnini çözer: boş metin 0'dır; geçersiz ya da
 * ±[MAX_MANUAL_SCORE] dışı değer null döner (sessizce 0 kaydedilmez,
 * kayıt butonu devre dışı kalır).
 */
fun parseManualScore(text: String): Int? {
  val trimmed = text.trim()
  if (trimmed.isEmpty()) return 0
  return trimmed.toIntOrNull()?.takeIf { it in -MAX_MANUAL_SCORE..MAX_MANUAL_SCORE }
}

/** Manuel skor girişini temizler: başta tek '-', en çok 7 hane. */
fun sanitizeManualScoreInput(value: String): String {
  val negative = value.trimStart().startsWith("-")
  val digits = value.filter { it.isDigit() }.take(7)
  return if (negative) "-$digits" else digits
}

/** 101 kalan taş girişi: yalnız rakam, en çok 4 hane (değer motorda da clamp'lenir). */
fun sanitizeRemainingInput(value: String): String = value.filter { it.isDigit() }.take(4)
