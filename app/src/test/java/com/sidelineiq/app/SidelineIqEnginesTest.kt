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

    @Test
    fun wave002_kpwWindCoffinCornerAndBreakEvenThreshold() {
        val calmHighKpw = GameDayCoachingEngines.evaluateFourthDown(
            gameTitle = GameTitle.MADDEN_27,
            yardsToGain = 6,
            yardLineFromOwnGoal = 53, // Opp 47 -> 64-yd FG
            hashMark = HashMark.MIDDLE,
            scoreDiff = -2,
            quarter = 4,
            clockSecondsRemaining = 55,
            kickerKpw = 99,
            windMph = 14,
            windAxis = com.sidelineiq.app.core.model.WindVectorAxis.HEAD_OR_TAIL
        )
        val headwindLowKpw = GameDayCoachingEngines.evaluateFourthDown(
            gameTitle = GameTitle.MADDEN_27,
            yardsToGain = 6,
            yardLineFromOwnGoal = 53,
            hashMark = HashMark.MIDDLE,
            scoreDiff = -2,
            quarter = 4,
            clockSecondsRemaining = 55,
            kickerKpw = 74,
            windMph = -16,
            windAxis = com.sidelineiq.app.core.model.WindVectorAxis.HEAD_OR_TAIL
        )
        assertTrue(calmHighKpw.maxEffectiveFgRangeYards > headwindLowKpw.maxEffectiveFgRangeYards + 15)
        assertTrue(calmHighKpw.fieldGoalMakeProbPct > headwindLowKpw.fieldGoalMakeProbPct)
        assertTrue(calmHighKpw.breakEvenConversionPct in 12..95)
        // [W002.5] Gray-zone coffin-corner punt pins opponent inside the 10
        assertEquals(8, calmHighKpw.projectedOppStartYardLine)
        assertEquals(39, calmHighKpw.expectedNetPuntYards)
    }

    @Test
    fun wave002_cfb3OtShootoutAndMaddenPlayoffVsRegularSeasonOvertime() {
        val cfb3Ot = GameDayCoachingEngines.evaluateTwoPointChart(
            scoreDiffAfterSix = 0,
            quarter = 5,
            clockSecondsRemaining = 0,
            gameTitle = GameTitle.CFB_27,
            overtimePeriod = 3
        )
        assertTrue(cfb3Ot.shouldGoForTwo)
        assertTrue(cfb3Ot.headline.contains("3OT"))

        // At 0:22 left in Q4 down 1 after TD: Madden Reg Season walks off with 2-Pt, Playoff OT kicks PAT
        val maddenReg = GameDayCoachingEngines.evaluateTwoPointChart(
            scoreDiffAfterSix = -1,
            quarter = 4,
            clockSecondsRemaining = 22,
            gameTitle = GameTitle.MADDEN_27,
            isPostseason = false
        )
        val maddenPlayoff = GameDayCoachingEngines.evaluateTwoPointChart(
            scoreDiffAfterSix = -1,
            quarter = 4,
            clockSecondsRemaining = 22,
            gameTitle = GameTitle.MADDEN_27,
            isPostseason = true
        )
        assertTrue(maddenReg.shouldGoForTwo)
        assertFalse(maddenPlayoff.shouldGoForTwo)
    }

    @Test
    fun wave003_cfbFirstDownStopAccelClockDefTimeoutAndIntentionalSafety() {
        val cfbUnder2 = GameDayCoachingEngines.calculateClockBurn(
            gameTitle = GameTitle.CFB_27,
            leadPoints = -4,
            clockSecondsRemaining = 95,
            oppTimeouts = 2,
            currentDown = 1,
            quarter = 4,
            yardLineFromOwnGoal = 68
        )
        val maddenUnder2 = GameDayCoachingEngines.calculateClockBurn(
            gameTitle = GameTitle.MADDEN_27,
            leadPoints = -4,
            clockSecondsRemaining = 95,
            oppTimeouts = 2,
            currentDown = 1,
            quarter = 4,
            yardLineFromOwnGoal = 68
        )
        assertTrue(cfbUnder2.twoMinuteTempo.cfbFirstDownChainFreezeActive)
        assertFalse(maddenUnder2.twoMinuteTempo.cfbFirstDownChainFreezeActive)
        assertEquals(3, cfbUnder2.twoMinuteTempo.spikeClockCostSeconds)
        assertTrue(cfbUnder2.twoMinuteTempo.hurryUpWarpCostSeconds in 8..14)

        // [W003.3] Defensive timeout pre-2:00 hold (2:06) vs call immediately (2:25)
        val holdAt206 = GameDayCoachingEngines.calculateClockBurn(
            gameTitle = GameTitle.MADDEN_27,
            leadPoints = -3,
            clockSecondsRemaining = 126,
            oppTimeouts = 3,
            currentDown = 2,
            quarter = 4,
            myTimeouts = 2,
            weHavePossession = false
        )
        val callAt225 = GameDayCoachingEngines.calculateClockBurn(
            gameTitle = GameTitle.MADDEN_27,
            leadPoints = -3,
            clockSecondsRemaining = 145,
            oppTimeouts = 3,
            currentDown = 2,
            quarter = 4,
            myTimeouts = 2,
            weHavePossession = false
        )
        assertTrue(holdAt206.defensiveTimeoutDirective.contains("HOLD"))
        assertTrue(callAt225.defensiveTimeoutDirective.contains("CALL TO IMMEDIATELY"))

        // [W003.4] Intentional safety drain on 4th down up +5 with 0:07 left
        val safetyDrain = GameDayCoachingEngines.calculateClockBurn(
            gameTitle = GameTitle.CFB_27,
            leadPoints = 5,
            clockSecondsRemaining = 7,
            oppTimeouts = 1,
            currentDown = 4,
            quarter = 4
        )
        assertTrue(safetyDrain.intentionalSafetyDirective?.contains("INTENTIONAL SAFETY") == true)
    }

    @Test
    fun wave004_compositeIndexSqlAndJsonBackupRoundTripSerialization() {
        val sql = com.sidelineiq.app.data.local.SidelineIqDatabase.COMPOSITE_SITUATIONAL_INDEX_SQL
        assertTrue(sql.contains("index_play_call_logs_sessionId_down_fieldZone"))
        assertTrue(sql.contains("(`sessionId`, `down`, `fieldZone`)"))

        val payload = com.sidelineiq.app.data.backup.SidelineFullBackupPayload(
            programs = listOf(
                com.sidelineiq.app.data.local.entity.CoachProgramEntity(
                    id = 7L,
                    gameTitle = GameTitle.CFB_27,
                    teamName = "Custom User Dynasty",
                    seasonYear = 2028,
                    weekNumber = 9,
                    conferenceOrDivision = "SEC",
                    offensivePlaybook = "Custom Spread",
                    defensivePlaybook = "3-3-5 Tite"
                )
            )
        )
        val json = com.sidelineiq.app.data.backup.SidelineDatabaseBackupManager.encodePayloadToJson(payload)
        val restored = com.sidelineiq.app.data.backup.SidelineDatabaseBackupManager.decodePayloadFromJson(json)
        assertEquals(1, restored.programs.size)
        assertEquals("Custom User Dynasty", restored.programs.first().teamName)
    }

    @Test
    fun wave005_ltpoFramePacingAndFourAppMultitaskingSoftMemoryCertification() {
        val ltpo = com.sidelineiq.app.core.designsystem.LtpoFramePacingStateMachine
        // [W005.4] Idle HUD drops to 10Hz LTPO; thumb contact ramps immediately to 120Hz; Victory pulse holds 60Hz
        assertEquals(10f, ltpo.resolveTargetHz(adaptiveEnabled = true, isThumbActiveWindow = false, hasContinuousAlertPulse = false), 0.01f)
        assertEquals(120f, ltpo.resolveTargetHz(adaptiveEnabled = true, isThumbActiveWindow = true, hasContinuousAlertPulse = false), 0.01f)
        assertEquals(60f, ltpo.resolveTargetHz(adaptiveEnabled = true, isThumbActiveWindow = false, hasContinuousAlertPulse = true), 0.01f)
        assertEquals(120f, ltpo.resolveTargetHz(adaptiveEnabled = false, isThumbActiveWindow = false, hasContinuousAlertPulse = false), 0.01f)

        // [W005.7] Certify < 14 MB Android 18 background soft memory budget under simulated 4-app multitasking
        val passingCert = com.sidelineiq.app.core.memory.BitmapLifecycleGuard.certifyFourAppMultitaskingBudget(
            cacheDir = null,
            simulatedRetainedWorkingSetBytesOverride = 8L * 1024L * 1024L // 8.0 MB < 14.0 MB
        )
        assertTrue(passingCert.certifiedUnder14Mb)
        assertEquals(4, passingCert.simulatedConcurrentApps)
        assertEquals(0, passingCert.coldActivityRecreations)

        val exceedingCert = com.sidelineiq.app.core.memory.BitmapLifecycleGuard.certifyFourAppMultitaskingBudget(
            cacheDir = null,
            simulatedRetainedWorkingSetBytesOverride = 15L * 1024L * 1024L // 15.0 MB > 14.0 MB
        )
        assertFalse(exceedingCert.certifiedUnder14Mb)

        // Restore healthy certified snapshot
        com.sidelineiq.app.core.memory.BitmapLifecycleGuard.certifyFourAppMultitaskingBudget(
            cacheDir = null,
            simulatedRetainedWorkingSetBytesOverride = 6L * 1024L * 1024L
        )
    }

    @Test
    fun careerVaultAndSpreadsheetEngine_computesRecordsPasserRatingsAndCsvRoundTrip() {
        val engine = com.sidelineiq.app.domain.career.CareerSpreadsheetEngine
        val campaigns = listOf(
            com.sidelineiq.app.data.local.entity.GamingCampaignEntity(
                id = 1L,
                campaignTitle = "Buckeyes Dynasty",
                gameName = "CFB 27",
                linkedSidelineGameName = "CFB_27",
                teamOrCharacterName = "Ohio State",
                currentSeasonYear = 2028,
                statusLabel = "ACTIVE"
            ),
            com.sidelineiq.app.data.local.entity.GamingCampaignEntity(
                id = 2L,
                campaignTitle = "Birds CFM",
                gameName = "Madden 27",
                linkedSidelineGameName = "MADDEN_27",
                teamOrCharacterName = "Eagles",
                currentSeasonYear = 2027,
                statusLabel = "ONLINE LEAGUE"
            )
        )
        val seasons = listOf(
            com.sidelineiq.app.data.local.entity.DynastySeasonRecordEntity(
                id = 10L,
                campaignId = 1L,
                seasonYear = 2027,
                teamName = "Ohio State",
                wins = 15,
                losses = 1,
                confWins = 9,
                confLosses = 0,
                pointsFor = 560,
                pointsAgainst = 210,
                postseasonResult = "Won CFP National Title",
                wonChampionship = true
            ),
            com.sidelineiq.app.data.local.entity.DynastySeasonRecordEntity(
                id = 11L,
                campaignId = 2L,
                seasonYear = 2027,
                teamName = "Eagles",
                wins = 13,
                losses = 4,
                pointsFor = 445,
                pointsAgainst = 310,
                postseasonResult = "NFC Championship",
                wonChampionship = false
            )
        )
        val stats = listOf(
            com.sidelineiq.app.data.local.entity.PlayerStatLineEntity(
                id = 20L,
                campaignId = 1L,
                seasonYear = 2027,
                scopeLabel = "Season",
                playerName = "Julian Sayin",
                position = "QB",
                gamesPlayed = 16,
                passCompletions = 310,
                passAttempts = 430,
                passYards = 4250,
                passTouchdowns = 42,
                interceptionsThrown = 6,
                honorsOrNotes = "Heisman Trophy, 1st Team All-American"
            )
        )

        val summary = engine.summarizeCareerVault(campaigns, seasons, stats)
        assertEquals(2, summary.totalCampaigns)
        assertEquals(28, summary.allTimeWins)
        assertEquals(5, summary.allTimeLosses)
        assertEquals(1, summary.totalChampionships)
        assertTrue(summary.careerWinPct > 84.0)

        val nflRtg = engine.computeNflPasserRating(310, 430, 4250, 42, 6)
        val cfbEff = engine.computeCfbPassEfficiency(310, 430, 4250, 42, 6)
        assertTrue(nflRtg > 125.0)
        assertTrue(cfbEff > 180.0)
        assertEquals(125, engine.parseSacksInputToTenths("12.5"))
        assertEquals("12.5", engine.formatSacksTenths(125))

        val statsGrid = engine.buildSpreadsheetGrid(
            tab = com.sidelineiq.app.domain.career.SpreadsheetWorkbookTab.PLAYER_GAME_STATS,
            campaigns = campaigns,
            seasons = seasons,
            stats = stats,
            recruits = emptyList(),
            nilValuations = emptyList(),
            contracts = emptyList(),
            draftProspects = emptyList(),
            customRows = emptyList(),
            activeCustomSheetName = "Custom"
        )
        val csv = engine.encodeToCsv(statsGrid)
        val tsv = engine.encodeToTsv(statsGrid, includeHeaders = false)
        assertTrue(csv.contains("\"Heisman Trophy, 1st Team All-American\"") || csv.contains("Heisman Trophy"))
        assertTrue(tsv.contains("Julian Sayin\tQB"))

        val parsedCsv = engine.parseCsv(csv)
        assertEquals(2, parsedCsv.size) // Header row + 1 stat row
        assertEquals("Julian Sayin", parsedCsv[1][3])
    }
}
