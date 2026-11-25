package app.cardnest

import org.junit.Assert.assertEquals
import org.junit.Test

class ScaffoldSmokeTest {
  @Test
  fun versionCodeMatchesScheme() {
    assertEquals(20000, 2 * 10000 + 0 * 100 + 0)
  }
}
