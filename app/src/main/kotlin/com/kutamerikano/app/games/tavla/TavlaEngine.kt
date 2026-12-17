package com.kutamerikano.app.games.tavla

/**
 * Tavla puanlama: normal oyun 1, mars 2, katmerli mars 3; hepsi katlama
 * küpüyle çarpılır. Geleneksel Türk tavlasında küp/katmerli/Crawford
 * yoktur (en fazla mars, 2 puan); modern (uluslararası maç) oyunda hepsi
 * vardır. Yeni oyun varsayılanı gelenekseldir.
 */
object TavlaEngine {

  const val TYPE_NORMAL = "normal"
  const val TYPE_MARS = "mars"
  const val TYPE_KATMERLI = "katmerli"

  /** Katlamaya pas: pas veren, katlamadan önceki küp değeriyle normal oyun kaybeder. */
  const val TYPE_DROP = "drop"

  val types = listOf(TYPE_NORMAL, TYPE_MARS, TYPE_KATMERLI, TYPE_DROP)

  val cubeValues = listOf(1, 2, 4, 8, 16, 32, 64)

  // ---- Hazır ayarlar (kurulumda birincil seçim) ----

  const val PRESET_TRADITIONAL = "traditional"
  const val PRESET_MODERN = "modern"
  const val PRESET_CUSTOM = "custom"

  /** Hazır ayarın küp/katmerli/Crawford üçlüsü. */
  data class Rules(val cube: Boolean, val katmerli: Boolean, val crawford: Boolean)

  fun rulesForPreset(preset: String): Rules? =
    when (preset) {
      PRESET_TRADITIONAL -> Rules(cube = false, katmerli = false, crawford = false)
      PRESET_MODERN -> Rules(cube = true, katmerli = true, crawford = true)
      else -> null
    }

  /** Üçlüden hazır ayarı çıkarır; karışım (ev kuralı) ise [PRESET_CUSTOM]. */
  fun presetForRules(rules: Rules): String =
    when (rules) {
      rulesForPreset(PRESET_TRADITIONAL) -> PRESET_TRADITIONAL
      rulesForPreset(PRESET_MODERN) -> PRESET_MODERN
      else -> PRESET_CUSTOM
    }

  /**
   * Config'ten kuralları okur. Anahtarları taşımayan eski oturumlar eski
   * varsayılanla (küp+katmerli+Crawford açık) açılır; yeni oyunlar
   * defaultsFor ile geleneksel anahtarları taşır.
   */
  fun rulesFromConfig(config: Map<String, String>): Rules =
    Rules(
      cube = (config["cube"] ?: "on") == "on",
      katmerli = (config["katmerli"] ?: "on") == "on",
      crawford = (config["crawford"] ?: "on") == "on",
    )

  // ---- Manuel puan ayarları ----

  /** Manuel puan ayarları; yaygın değerler varsayılandır (kurulumda değiştirilebilir). */
  data class Points(val normal: Int = 1, val mars: Int = 2, val katmerli: Int = 3)

  /**
   * Config'teki manuel puanları okur; anahtar yoksa yaygın değer geçerlidir.
   * Değerler kurulum aralığına (0..20) clamp'lenir.
   */
  fun pointsFromConfig(config: Map<String, String>): Points {
    val defaults = Points()
    fun read(key: String, default: Int): Int =
      (config[key]?.toIntOrNull() ?: default).coerceIn(0, 20)
    return Points(
      normal = read("tavlaNormalPoints", defaults.normal),
      mars = read("tavlaMarsPoints", defaults.mars),
      katmerli = read("tavlaKatmerliPoints", defaults.katmerli),
    )
  }

  /**
   * Kazananın puanı. Bilinmeyen tür veya listede olmayan küp değeri
   * kabul edilmez. Pas ([TYPE_DROP]) önceki küp değeriyle normal oyun
   * değerindedir; çağıran, katlama teklifinden önceki küpü geçer.
   */
  fun pointsFor(type: String, cube: Int, points: Points = Points()): Int {
    require(type in types) { "Bilinmeyen tavla oyun türü: $type" }
    require(cube in cubeValues) { "Geçersiz katlama küpü değeri: $cube" }
    val base =
      when (type) {
        TYPE_MARS -> points.mars
        TYPE_KATMERLI -> points.katmerli
        else -> points.normal // normal oyun ve pas
      }
    return base.coerceIn(0, 20) * cube
  }
}
