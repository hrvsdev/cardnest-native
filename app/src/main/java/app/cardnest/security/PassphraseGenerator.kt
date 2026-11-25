package app.cardnest.security

import java.security.SecureRandom

enum class PassphraseStrengthLevel {
  TOO_SHORT,
  WEAK,
  FAIR,
  STRONG,
  VERY_STRONG,
}

data class PassphraseEvaluation(
  val level: PassphraseStrengthLevel,
  val meetsMinimum: Boolean,
  val length: Int,
)

object PassphraseStrength {
  const val MIN_LENGTH = 12
  const val RECOMMENDED_LENGTH = 16

  fun evaluate(passphrase: String): PassphraseEvaluation {
    val length = passphrase.length
    val uniqueChars = passphrase.toSet().size

    val level = when {
      length < MIN_LENGTH -> PassphraseStrengthLevel.TOO_SHORT
      uniqueChars <= 3 -> PassphraseStrengthLevel.WEAK
      length >= 22 && uniqueChars >= 8 -> PassphraseStrengthLevel.VERY_STRONG
      length >= RECOMMENDED_LENGTH && uniqueChars >= 6 -> PassphraseStrengthLevel.STRONG
      else -> PassphraseStrengthLevel.FAIR
    }

    return PassphraseEvaluation(
      level = level,
      meetsMinimum = length >= MIN_LENGTH && level != PassphraseStrengthLevel.WEAK,
      length = length,
    )
  }
}

object PassphraseGenerator {
  const val DEFAULT_WORD_COUNT = 5

  private const val WORDLIST_RESOURCE = "eff_short_wordlist.txt"
  private val secureRandom = SecureRandom()

  val wordList: List<String> by lazy { loadWordList() }

  fun generate(wordCount: Int = DEFAULT_WORD_COUNT, separator: String = " "): String {
    require(wordCount >= 4) { "Use at least 4 words for backup passphrases" }

    val words = wordList
    return List(wordCount) { words[secureRandom.nextInt(words.size)] }.joinToString(separator)
  }

  private fun loadWordList(): List<String> {
    val stream = PassphraseGenerator::class.java.classLoader?.getResourceAsStream(WORDLIST_RESOURCE)
      ?: error("Missing $WORDLIST_RESOURCE on classpath")

    return stream.bufferedReader().useLines { lines ->
      lines.map(String::trim).filter(String::isNotEmpty).toList()
    }
  }
}
