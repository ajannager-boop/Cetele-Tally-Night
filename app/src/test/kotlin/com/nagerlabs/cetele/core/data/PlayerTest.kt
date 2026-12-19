package com.nagerlabs.cetele.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerTest {

  @Test
  fun fullName_joinsFirstAndLastName() {
    val player = Player(id = 1, firstName = "Ali", lastName = "Veli")
    assertEquals("Ali Veli", player.fullName)
  }

  @Test
  fun fullName_omitsBlankLastName() {
    val player = Player(id = 1, firstName = "Ali", lastName = "  ")
    assertEquals("Ali", player.fullName)
  }

  @Test
  fun initials_usesFirstLetters() {
    val player = Player(id = 1, firstName = "Ali", lastName = "Veli")
    assertEquals("AV", player.initials)
  }

  @Test
  fun normalizeSpaces_collapsesWhitespace() {
    assertEquals("Ali Veli", PlayerRepository.normalizeSpaces("  Ali   Veli  "))
  }

  @Test
  fun normalizedNameKey_isCaseAndSpaceInsensitive() {
    val a = PlayerRepository.normalizedNameKey("Ali", "Veli")
    val b = PlayerRepository.normalizedNameKey("  ALİ ", "VELİ")
    assertEquals(a, b)
    assertTrue(a.isNotEmpty())
  }
}
