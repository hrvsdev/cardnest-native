package app.cardnest.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PassphraseGeneratorTest {
  @Test
  fun loadsEffShortWordlistAndGeneratesPassphrases() {
    assertEquals(1296, PassphraseGenerator.wordList.size)

    val generated = PassphraseGenerator.generate()
    val words = generated.split(" ")

    assertEquals(PassphraseGenerator.DEFAULT_WORD_COUNT, words.size)
    assertTrue(words.all { it in PassphraseGenerator.wordList })
    assertTrue(PassphraseStrength.evaluate(generated).meetsMinimum)
  }

  @Test
  fun evaluatesStrengthUsingLengthFirstRules() {
    val tooShort = PassphraseStrength.evaluate("short pass")
    assertEquals(PassphraseStrengthLevel.TOO_SHORT, tooShort.level)
    assertFalse(tooShort.meetsMinimum)

    val repetitive = PassphraseStrength.evaluate("aaaaaaaaaaaaaaa")
    assertEquals(PassphraseStrengthLevel.WEAK, repetitive.level)
    assertFalse(repetitive.meetsMinimum)

    val fair = PassphraseStrength.evaluate("twelve chars")
    assertEquals(PassphraseStrengthLevel.FAIR, fair.level)
    assertTrue(fair.meetsMinimum)

    val strong = PassphraseStrength.evaluate("four nice words!")
    assertEquals(PassphraseStrengthLevel.STRONG, strong.level)
    assertTrue(strong.meetsMinimum)

    val veryStrong = PassphraseStrength.evaluate("acorn brisk mango velvet orbit")
    assertEquals(PassphraseStrengthLevel.VERY_STRONG, veryStrong.level)
    assertTrue(veryStrong.meetsMinimum)
  }
}
