package io.github.collin440.tsebo

import kotlin.time.Clock

private const val MILLIS_PER_DAY = 86_400_000L

/** Whole days since 1 January 1970 (UTC). This number changes once a day. */
fun editionDay(): Int = (Clock.System.now().toEpochMilliseconds() / MILLIS_PER_DAY).toInt()

/** Today's pattern number. [salt] gives each grid on a screen its own pattern. */
fun editionSeed(salt: Int = 0): Int = editionDay() * 31 + salt