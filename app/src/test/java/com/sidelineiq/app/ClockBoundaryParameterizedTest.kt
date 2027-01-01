package com.sidelineiq.app

import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.domain.gameday.GameDayCoachingEngines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * [W003.7] Parameterized JUnit boundary tests across all 0..3 timeout combinations
 * spanning the 2:05 (125s) to 1:55 (115s) two-minute clock transition for CFB 27 and Madden 27.
 */
@RunWith(Parameterized::class)
class ClockBoundaryParameterizedTest(
    private val gameTitle: GameTitle,
    private val clockSeconds: Int,
    private val oppTimeouts: Int,
    private val expectImmediateKneelOut: Boolean
) {

    @Test
    fun verifyTwoMinuteTransitionKneelBoundary() {
        val plan = GameDayCoachingEngines.calculateClockBurn(
            gameTitle = gameTitle,
            leadPoints = 3,
            clockSecondsRemaining = clockSeconds,
            oppTimeouts = oppTimeouts,
            currentDown = 1,
            playClockSeconds = 40,
            quarter = 4
        )

        assertEquals(
            "Mismatch for ${gameTitle.name} @ ${clockSeconds}s with $oppTimeouts opp TOs",
            expectImmediateKneelOut,
            plan.canKneelOutImmediately
        )

        if (expectImmediateKneelOut) {
            assertEquals(0, plan.firstDownsNeededToIce)
            assertEquals(0, plan.projectedClockRemainingAfterSeries)
        } else {
            assertFalse(plan.canKneelOutImmediately)
            assertTrue(plan.firstDownsNeededToIce >= 1)
            assertTrue(plan.projectedClockRemainingAfterSeries > 0)
        }
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0} clock={1}s oppTOs={2} -> kneelNow={3}")
        fun data(): Collection<Array<Any>> {
            val rows = mutableListOf<Array<Any>>()
            val clocks = listOf(125, 121, 120, 118, 115) // 2:05 -> 1:55 transition window

            for (game in listOf(GameTitle.CFB_27, GameTitle.MADDEN_27)) {
                for (clock in clocks) {
                    for (timeouts in 0..3) {
                        // Analytical invariant on 1st down with 3 available kneels (4s snap + 40s runoff):
                        // - If clock > 120 (2:05 or 2:01): Snap #1 hits 2:00 automatic stop (clock=120).
                        //   Then 2 kneels remain:
                        //     * 0 opp TOs: Snap #2 burns 120 -> 76, Snap #3 burns 76 -> 32 (> 0) -> CANNOT kneel out!
                        //     * 1..3 opp TOs: Even less clock burned -> CANNOT kneel out!
                        // - If clock <= 120 (2:00, 1:58, 1:55): 2:00 stop is ALREADY past!
                        //     * 0 opp TOs: 3 kneels burn up to 3 * 44 = 132s >= 120s -> CAN KNEEL OUT IMMEDIATELY!
                        //     * 1 opp TO: Snap #1 stopped by TO (-4s), Snap #2 & #3 burn 2 * 44 = 88s (total 92s < 115s) -> CANNOT!
                        //     * 2..3 opp TOs: CANNOT kneel out!
                        val expectedKneel = (clock <= 120) && (timeouts == 0)
                        rows.add(arrayOf(game, clock, timeouts, expectedKneel))
                    }
                }
            }
            return rows
        }
    }
}
