package com.kutamerikano.app.games.kut

data class KutSeries(val id: Int, val taskKeys: List<String>)

/**
 * Hazır oyun serileri (klasik masa listeleri ve uygulama standartlarından derlendi).
 * Elden Oyun Bitişi her seride otomatik son oyundur; Arabitiş açıksa +1 oyun eklenir.
 *
 * 1: Masa Standardı (12 oyun) — varsayılan, masalarda en yaygın liste
 * 2: Hızlı 5 (6 oyun) — kısa akşam / yeni başlayan
 * 3: Kahvehane 14 (14 oyun) — tam akşam
 * 4: Üçlüler Serisi (9 oyun) — sadece 3'lü küt/seri görevleri
 * 5: Gelişmiş 17 (17 oyun) — çift oyunlarıyla
 * 6: Maraton 24 (24 oyun) — tam set / turnuva
 *
 * Kendi masanın listesi farklıysa "Özel Seri" oluşturulup kaydedilebilir.
 */
object KutSeriesRegistry {
  val series: List<KutSeries> =
    listOf(
      // Seri 1 — Masa Standardı: 11 görev + Elden Bitişi = 12 oyun
      KutSeries(
        id = 1,
        taskKeys =
          listOf(
            "one_triple_set",
            "one_triple_run",
            "two_triple_sets",
            "two_triple_runs",
            "one_triple_set_one_triple_run",
            "one_four_set",
            "one_four_run",
            "two_four_sets",
            "two_four_runs",
            "one_four_set_one_four_run",
            "one_five_run",
          ),
      ),
      // Seri 2 — Hızlı 5: 5 görev + Elden Bitişi = 6 oyun
      KutSeries(
        id = 2,
        taskKeys =
          listOf(
            "one_triple_set",
            "one_triple_run",
            "two_triple_sets",
            "two_triple_runs",
            "one_triple_set_one_triple_run",
          ),
      ),
      // Seri 3 — Kahvehane 14: Masa Standardı + 2 zor oyun = 13 görev + Elden = 14 oyun
      KutSeries(
        id = 3,
        taskKeys =
          listOf(
            "one_triple_set",
            "one_triple_run",
            "two_triple_sets",
            "two_triple_runs",
            "one_triple_set_one_triple_run",
            "one_four_set",
            "one_four_run",
            "two_four_sets",
            "two_four_runs",
            "one_four_set_one_four_run",
            "one_five_run",
            "two_five_runs",
            "one_five_run_one_four_set",
          ),
      ),
      // Seri 4 — Üçlüler Serisi: 8 görev + Elden Bitişi = 9 oyun
      KutSeries(
        id = 4,
        taskKeys =
          listOf(
            "one_triple_set",
            "one_triple_run",
            "two_triple_sets",
            "two_triple_runs",
            "one_triple_set_one_triple_run",
            "three_triple_sets",
            "three_triple_runs",
            "two_triple_runs_two_triple_sets",
          ),
      ),
      // Seri 5 — Gelişmiş 17: 16 görev + Elden Bitişi = 17 oyun
      KutSeries(
        id = 5,
        taskKeys =
          listOf(
            "one_triple_set",
            "one_triple_run",
            "two_triple_sets",
            "two_triple_runs",
            "one_triple_set_one_triple_run",
            "three_triple_sets",
            "three_triple_runs",
            "two_triple_runs_two_triple_sets",
            "one_four_set",
            "one_four_run",
            "one_four_set_one_four_run",
            "two_four_sets",
            "two_four_runs",
            "one_five_run",
            "one_six_run",
            "six_pairs",
          ),
      ),
      // Seri 6 — Maraton 24: 23 görev + Elden Bitişi = 24 oyun
      KutSeries(
        id = 6,
        taskKeys =
          listOf(
            "one_triple_set",
            "one_triple_run",
            "two_triple_sets",
            "two_triple_runs",
            "one_triple_set_one_triple_run",
            "one_four_set",
            "one_four_run",
            "two_four_sets",
            "two_four_runs",
            "one_four_set_one_four_run",
            "three_triple_sets",
            "three_triple_runs",
            "two_triple_runs_two_triple_sets",
            "one_five_run",
            "two_five_runs",
            "one_five_run_one_four_set",
            "one_six_run",
            "one_seven_run",
            "three_four_sets",
            "six_pairs",
            "seven_pairs",
            "three_pairs_one_triple_set",
            "four_pairs_one_four_run",
          ),
      ),
    )

  fun byId(id: Int): KutSeries = series.firstOrNull { it.id == id } ?: series.first()
}
