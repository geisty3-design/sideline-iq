package com.sidelineiq.app

import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.core.model.NilRiskLevel
import com.sidelineiq.app.core.model.RecruitActionRecommendation
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.domain.cfb27.DynastyAndRecruitingEngines
import com.sidelineiq.app.domain.gameday.FourthDownCall
import com.sidelineiq.app.domain.gameday.GameDayCoachingEngines
import com.sidelineiq.app.domain.madden27.MaddenCapAndDraftEngines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SidelineIqEnginesTest {

    @Test
    fun fourthDown_cfb27_recommendsGoForItOn4thAnd3AtOpp38() {
        val rec = GameDayCoachingEngines.evaluateFourthDown(
            gameTitle = GameTitle.CFB_27,
            yardsToGain = 3,
            yardLineFromOwnGoal = 62, // Opp 38 (55-yd college FG from right hash)
            hashMark = HashMark.RIGHT,
            scoreDiff = 3,
            quarter = 4,
            clockSecondsRemaining = 134
        )
        assertEquals(FourthDownCall.GO_FOR_IT, rec.recommendedCall)
        assertTrue(rec.winProbDeltaPct > 0.0)
    }

    @Test
    fun twoPointChart_recommendsGoForTwoWhenDownEightAfterTouchdown() {
        val decision = GameDayCoachingEngines.evaluateTwoPointChart(
            scoreDiffAfterSix = -8,
            quarter = 4,
            clockSecondsRemaining = 410
        )
        assertTrue(decision.shouldGoForTwo)
    }

    @Test
    fun clockBurn_detectsImmediateVictoryFormationKneelOut() {
        val plan = GameDayCoachingEngines.calculateClockBurn(
            gameTitle = GameTitle.CFB_27,
            leadPoints = 3,
            clockSecondsRemaining = 75,
            oppTimeouts = 0,
            currentDown = 1
        )
        assertTrue(plan.canKneelOutImmediately)
        assertEquals(0, plan.firstDownsNeededToIce)
    }

    @Test
    fun clockBurn_accountsForTwoMinuteStoppageAndOpponentTimeouts() {
        val plan = GameDayCoachingEngines.calculateClockBurn(
            gameTitle = GameTitle.MADDEN_27,
            leadPoints = 4,
            clockSecondsRemaining = 135, // Above 2:00 warning
            oppTimeouts = 2,
            currentDown = 1
        )
        assertFalse(plan.canKneelOutImmediately)
        assertTrue(plan.firstDownsNeededToIce >= 1)
    }

    @Test
    fun smartNilGuardrail_flagsPermanentFloorInflationAboveTwelvePercent() {
        val safe = DynastyAndRecruitingEngines.evaluateNilOffer("QB", 750, 780) // +4%
        val caution = DynastyAndRecruitingEngines.evaluateNilOffer("WR", 500, 545) // +9%
        val inflation = DynastyAndRecruitingEngines.evaluateNilOffer("LT", 600, 690) // +15%

        assertEquals(NilRiskLevel.SAFE, safe.riskLevel)
        assertEquals(NilRiskLevel.CAUTION, caution.riskLevel)
        assertEquals(NilRiskLevel.FLOOR_INFLATION_ALERT, inflation.riskLevel)
    }

    @Test
    fun recruitingFunnel_triggersFlipDefenseOnTightVerbalCommit() {
        val eval = DynastyAndRecruitingEngines.evaluateRecruitFunnel(
            stage = RecruitStage.VERBAL_COMMIT,
            knownMotivatorCount = 3,
            motivator1 = SchoolGrade.A_PLUS,
            motivator2 = SchoolGrade.A,
            motivator3 = SchoolGrade.B_PLUS,
            myDealbreakerGrade = SchoolGrade.A,
            requiredDealbreakerGrade = SchoolGrade.B,
            pipelineTier = 4,
            leadMarginPoints = 85,
            rivalSchool = "Oregon"
        )
        assertEquals(FlipRiskLevel.HIGH_FLIP_ALERT, eval.flipRiskLevel)
        assertEquals(RecruitActionRecommendation.URGENT_VISIT_FLIP_DEFENSE, eval.recommendedAction)
    }

    @Test
    fun maddenCapSimulator_computesRestructureAndPostJune1SavingsAndCfbStorylineBridge() {
        val contract = MaddenPlayerContractEntity(
            id = 1,
            programId = 2,
            externalMaddenRosterId = "MAD27_PHI_WR_11",
            fullName = "A.J. Brown",
            position = "WR",
            depthOrder = 1,
            age = 31, // At X-Factor prime ceiling -> regression watch
            overallRating = 96,
            devTrait = MaddenDevTrait.X_FACTOR,
            contractYearsLeft = 3,
            baseSalaryMillions = 21.25,
            proratedBonusMillions = 8.0,
            totalPenaltyDeadCapMillions = 24.0,
            plannedCapAction = CapActionType.RESTRUCTURE
        )

        val restructure = MaddenCapAndDraftEngines.simulateCapMove(contract, CapActionType.RESTRUCTURE)
        assertTrue(restructure.netCurrentYearSavingsMillions > 12.0)
        assertTrue(restructure.isRegressionCliffAlert)

        val postJune1 = MaddenCapAndDraftEngines.simulateCapMove(contract, CapActionType.POST_JUNE1_CUT)
        assertEquals(8.0, postJune1.deadCapThisYearMillions, 0.01)
        assertEquals(16.0, postJune1.deadCapNextYearMillions, 0.01)

        val cfbGraduate = CfbRecruitEntity(
            id = 42L,
            programId = 1L,
            fullName = "Darius Sterling",
            position = "EDGE",
            starRating = 5,
            archetype = "Power Rusher",
            stage = RecruitStage.HARD_COMMIT,
            weeklyHoursAllocated = 0,
            pipelineTier = 5,
            dealbreakerName = "Pro Potential",
            myDealbreakerGrade = SchoolGrade.A_PLUS,
            requiredDealbreakerGrade = SchoolGrade.B_PLUS,
            pitchName = "Sunday Pipeline",
            motivatorGrade1 = SchoolGrade.A_PLUS,
            motivatorGrade2 = SchoolGrade.A,
            motivatorGrade3 = SchoolGrade.A_MINUS,
            knownMotivatorCount = 3,
            rivalSchoolName = "Georgia",
            leadMarginPoints = 900,
            recommendedAction = RecruitActionRecommendation.LOCKED_CONSERVE_HOURS,
            flipRiskLevel = FlipRiskLevel.NONE,
            exportToMaddenDraftStoryline = "34.5 Career Sacks at Ohio State"
        )
        val bridged = MaddenCapAndDraftEngines.bridgeCfbGraduateToMaddenProspect(
            maddenProgramId = 2L,
            cfbRecruit = cfbGraduate,
            cfbSchoolName = "Ohio State",
            nextBoardRank = 1
        )
        assertEquals(42L, bridged.linkedCfbRecruitId)
        assertEquals("A+", bridged.scoutingLetterGrade)
    }

    @Test
    fun waveOtaUpdater_parsesWaveTagsAndDetectsNewerReleasesAndMajorUpgrades() {
        val dto = com.sidelineiq.app.data.updater.GitHubReleaseDto(
            tagName = "wave-005-b3",
            name = "Wave 005: Android 18 Platform Stability",
            body = "7 Major Upgrade improvements",
            assets = listOf(
                com.sidelineiq.app.data.updater.GitHubAssetDto(
                    name = "sideline-iq-pixel10proxl.apk",
                    size = 9_400_000L,
                    browserDownloadUrl = "https://github.com/geisty3-design/sideline-iq/releases/download/wave-005-b3/sideline-iq-pixel10proxl.apk"
                )
            )
        )
        val parsed = com.sidelineiq.app.data.updater.WaveOtaUpdateManager.parseReleaseInfo(
            dto = dto,
            installedVersionCode = 10_001 // Wave 000, build 1
        )
        assertEquals(5, parsed.remoteWaveNumber)
        assertEquals(10_503, parsed.remoteVersionCode)
        assertTrue(parsed.isMajorUpgrade)
        assertTrue(parsed.isNewerThanInstalled)
    }

    @Test
    fun wave001_pixel10ProXlThumbZoneValidatorRejectsTop40PercentTaps() {
        // Top 40% of 2992px = 0..1196.7px (strictly read-only HUD)
        assertFalse(com.sidelineiq.app.core.designsystem.ErgonomicZoneValidator.isInteractiveNodeAllowed(0f))
        assertFalse(com.sidelineiq.app.core.designsystem.ErgonomicZoneValidator.isInteractiveNodeAllowed(1196f))
        // Bottom 60% thumb deck starts at 1196.8px..2992px
        assertTrue(com.sidelineiq.app.core.designsystem.ErgonomicZoneValidator.isInteractiveNodeAllowed(1197f))
        assertTrue(com.sidelineiq.app.core.designsystem.ErgonomicZoneValidator.isInteractiveNodeAllowed(2850f))
    }
}
