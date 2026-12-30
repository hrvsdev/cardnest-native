package app.cardnest.domain.card

import app.cardnest.domain.model.CardNetwork
import app.cardnest.domain.model.CardNetwork.AMEX
import app.cardnest.domain.model.CardNetwork.DINERS
import app.cardnest.domain.model.CardNetwork.DISCOVER
import app.cardnest.domain.model.CardNetwork.JCB
import app.cardnest.domain.model.CardNetwork.MASTERCARD
import app.cardnest.domain.model.CardNetwork.RUPAY
import app.cardnest.domain.model.CardNetwork.UNIONPAY
import app.cardnest.domain.model.CardNetwork.VISA

/**
 * Tells the network from the first six digits, by which numbers are given out. Discover, Diners, JCB and UnionPay are from the range summary Discover
 * publishes (2026), RuPay from the ranges credited to NPCI. As long as the digits typed so far could still be of more than one network there is none.
 */
object CardNetworkDetector {
  private const val DIGITS = 6

  private class Range(val network: CardNetwork, val first: Int, val last: Int)

  // The first that matches counts, so what lies within another range comes before it.
  private val RANGES = listOf(
    Range(VISA, 400000, 499999),
    Range(MASTERCARD, 510000, 559999),
    Range(MASTERCARD, 222100, 272099),
    Range(AMEX, 340000, 349999),
    Range(AMEX, 370000, 379999),
    Range(RUPAY, 652150, 653149),
    Range(RUPAY, 508000, 508999),
    Range(RUPAY, 817200, 829999),
    Range(DISCOVER, 601100, 601199),
    Range(DISCOVER, 644000, 659999),
    // Not only those of RuPay's own list: nobody else shown here has any of them.
    Range(RUPAY, 600000, 609999),
    Range(UNIONPAY, 620000, 629999),
    Range(UNIONPAY, 810000, 817199),
    // Also RuPay's cards with JCB, which are both.
    Range(JCB, 352800, 358999),
    Range(DINERS, 300000, 305999),
    Range(DINERS, 309500, 309599),
    Range(DINERS, 360000, 369999),
    Range(DINERS, 380000, 399999),
  )

  fun detect(rawNumber: String): CardNetwork {
    val digits = rawNumber.filter(Char::isDigit).take(DIGITS)
    if (digits.isEmpty()) return CardNetwork.OTHER
    val first = digits.padEnd(DIGITS, '0').toInt()
    val last = digits.padEnd(DIGITS, '9').toInt()
    val lowest = networkOf(first)
    // It can only change where a range begins or ends.
    val isSure = RANGES.none { (it.first in first + 1..last && networkOf(it.first) != lowest) || (it.last in first until last && networkOf(it.last + 1) != lowest) }
    return if (isSure) lowest else CardNetwork.OTHER
  }

  private fun networkOf(start: Int) = RANGES.firstOrNull { start in it.first..it.last }?.network ?: CardNetwork.OTHER
}
