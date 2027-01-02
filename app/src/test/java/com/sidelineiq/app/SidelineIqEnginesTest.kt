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

    @Test
    fun wave006_tvOpticsDeskewGlareAntiMoireAndStatRouting() {
        val w = 40
        val h = 30
        // 1. Balanced dark OLED TV frame -> zero glare hotspot warning
        val balancedFrame = IntArray(w * h) { (0xFF shl 24) or (38 shl 16) or (46 shl 8) or 54 }
        val cleanDiag = com.sidelineiq.app.data.ocr.TvImagePreProcessor.analyzeArgbPixels(
            argbPixels = balancedFrame,
            width = w,
            height = h,
            sampleStride = 1
        )
        assertEquals(null, cleanDiag.glareWarning)
        assertTrue(cleanDiag.clippedHotspotPct < 1.0)

        // 2. Specular room-lamp reflection (> 6.5% pixels clipped >= 246 luma) -> triggers ~5 deg tilt prompt
        val glareFrame = balancedFrame.copyOf()
        for (y in 8 until 16) {
            for (x in 10 until 24) {
                glareFrame[y * w + x] = (0xFF shl 24) or (255 shl 16) or (255 shl 8) or 255
            }
        }
        val glareDiag = com.sidelineiq.app.data.ocr.TvImagePreProcessor.analyzeArgbPixels(
            argbPixels = glareFrame,
            width = w,
            height = h,
            sampleStride = 1
        )
        assertTrue(glareDiag.clippedHotspotPct > com.sidelineiq.app.data.ocr.TvImagePreProcessor.GLARE_HOTSPOT_WARN_PCT)
        assertTrue(glareDiag.glareWarning?.contains("5°") == true)

        // 3. 4-corner perspective homography source quad solver & separable 3-tap Gaussian anti-moire damper
        val quad = com.sidelineiq.app.data.ocr.TvImagePreProcessor.computePerspectiveSourceQuad(
            width = 1920,
            height = 1080,
            horizontalSkewRatio = 0.02f,
            verticalKeystoneRatio = -0.015f
        )
        assertEquals(8, quad.size)
        assertTrue(quad[0] > 0f)

        // High-frequency alternating subpixel moire checkerboard (0 vs 200) is dampened toward ~100
        val moireStripe = IntArray(9 * 9) { idx ->
            val v = if (idx % 2 == 0) 200 else 0
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val smoothed = com.sidelineiq.app.data.ocr.TvImagePreProcessor.applySeparableGaussianAntiMoire(
            pixels = moireStripe,
            width = 9,
            height = 9
        )
        val centerRed = (smoothed[4 * 9 + 4] ushr 16) and 0xFF
        assertTrue("Expected anti-moire kernel to dampen 0/200 checkerboard near 100, got $centerRed", centerRed in 85..115)

        // 4. [W006.7] 5x TV Player Stat Sheet OCR parsing & position-aware Stat Vault entity mapping
        val extractor = com.sidelineiq.app.data.ocr.TvScreenStructuredExtractor()
        val parsedStatRows = extractor.parseMlKitTextBlocks(
            rawText = """
                Arch Manning QB 22 30 348 4
                Jeremiah Smith WR 9 164 2
                Abdul Carter EDGE 8 2
            """.trimIndent(),
            target = com.sidelineiq.app.core.model.OcrScreenTarget.PLAYER_STATS
        )
        assertEquals(3, parsedStatRows.size)
        assertEquals("QB", parsedStatRows[0].positionOrTag)
        assertEquals(348, parsedStatRows[0].numericMetricA)
        assertEquals(4, parsedStatRows[0].numericMetricB)

        val qbEntity = com.sidelineiq.app.feature.tvocr.TvOcrViewModel.mapOcrRowToPlayerStatEntity(
            row = parsedStatRows[0],
            campaignId = 1L,
            campaignTag = "Texas Dynasty",
            seasonYear = 2027
        )
        assertEquals(348, qbEntity.passYards)
        assertEquals(4, qbEntity.passTouchdowns)

        val edgeEntity = com.sidelineiq.app.feature.tvocr.TvOcrViewModel.mapOcrRowToPlayerStatEntity(
            row = parsedStatRows[2],
            campaignId = 1L,
            campaignTag = "Penn St",
            seasonYear = 2027
        )
        assertEquals(8, edgeEntity.totalTackles)
        assertEquals(20, edgeEntity.sacksTenths) // 2.0 sacks = 20 tenths
    }

    @Test
    fun wave007_spatialTiltClustering136FbsLevenshteinPitchGradesAndBoxScore() {
        val parser = com.sidelineiq.app.data.ocr.EaSportsMenuSpatialParser
        // [W007.2] Complete 136-team FBS dictionary verification
        assertEquals(136, parser.ALL_136_FBS_SCHOOLS.size)
        assertEquals(136, parser.ALL_136_FBS_SCHOOLS.distinct().size)
        assertEquals("Ohio State", parser.matchClosestFbsSchool("0hio Stste")?.canonicalSchool)
        assertEquals("Alabama", parser.matchClosestFbsSchool("Alabarna")?.canonicalSchool)
        assertEquals("Texas A&M", parser.matchClosestFbsSchool("TAMU")?.canonicalSchool)
        assertEquals("Delaware", parser.matchClosestFbsSchool("Delware")?.canonicalSchool)

        // [W007.1] Tilt-compensated X/Y bounding-box row clustering under +4.0° handheld couch tilt
        // At x = 1000px, tan(4°) * 1000 = +69.9px vertical drift — naive Y clustering would merge Row 1 right col into Row 2!
        val tan4 = kotlin.math.tan(Math.toRadians(4.0)).toFloat()
        fun tiltedToken(text: String, x: Float, baseRowY: Float, conf: Float = 0.91f) =
            com.sidelineiq.app.data.ocr.EaSportsMenuSpatialParser.SpatialOcrToken(
                text = text,
                left = x,
                top = baseRowY + x * tan4 - 12f,
                right = x + 90f,
                bottom = baseRowY + x * tan4 + 12f,
                confidence = conf
            )

        val tokens = listOf(
            tiltedToken("Jeremiah", 60f, 100f),
            tiltedToken("WR", 480f, 100f),
            tiltedToken("5", 980f, 100f, conf = 0.94f),
            tiltedToken("Caleb", 60f, 155f),
            tiltedToken("FS", 480f, 155f),
            tiltedToken("4", 980f, 155f, conf = 0.72f)
        )
        val clustered = parser.clusterSpatialRows(tokens)
        assertEquals(2, clustered.size)
        assertEquals("Jeremiah WR 5", clustered[0].joinedLine)
        assertEquals("Caleb FS 4", clustered[1].joinedLine)
        // [W007.6] Confidence < 0.78 triggers amber low-confidence verification flag
        assertTrue(!clustered[0].hasLowConfidenceCell)
        assertTrue(clustered[1].hasLowConfidenceCell)

        // [W007.3] Fuzzy position & Madden 27 dev-trait token normalizer
        assertEquals(com.sidelineiq.app.core.model.MaddenDevTrait.X_FACTOR, parser.normalizeMaddenDevTrait("Micah Parsons EDGE 97 SSXF"))
        assertEquals(com.sidelineiq.app.core.model.MaddenDevTrait.SUPERSTAR, parser.normalizeMaddenDevTrait("Jalen Carter DT 92 S-STAR"))
        assertEquals("CB", parser.normalizePositionToken("C8"))
        assertEquals("OT", parser.normalizePositionToken("0T"))

        // [W007.4] CFB 27 Recruiting Pitch letter-grade pill parser
        val grades = parser.extractCfbPitchGrades("Hard Sell A+ A- B+ vs Bama")
        assertEquals(
            listOf(
                com.sidelineiq.app.core.model.SchoolGrade.A_PLUS,
                com.sidelineiq.app.core.model.SchoolGrade.A_MINUS,
                com.sidelineiq.app.core.model.SchoolGrade.B_PLUS
            ),
            grades
        )

        // [W007.5] Quarter-by-quarter box-score parser & 2nd-half momentum / drive efficiency summary
        val box = parser.parseQuarterByQuarterBoxScore(
            """
            TEAM Q1 Q2 Q3 Q4 TOTAL
            Texas 7 10 7 14 38
            Georgia 3 14 7 7 31
            """.trimIndent()
        )
        assertTrue(box != null)
        assertEquals(38, box!!.myTeamLine.total)
        assertEquals(31, box.opponentLine.total)
        assertEquals(7, box.secondHalfMomentumDelta) // Texas 21 vs Georgia 14 in 2H = +7
    }

    @Test
    fun wave008_android18EmbeddedPickerConsole16x9And60sTempCacheSweep() {
        // [W008.2]..[W008.4] Verify EmbeddedPhotoPickerFeatureInfo configuration audit invariants
        val cfg = com.sidelineiq.app.data.ocr.Android18PhotoPickerCompat.expectedWave008ConfigAudit(4)
        assertTrue(cfg.cameraButtonEnabled)
        assertTrue(!cfg.searchBarVisibleInExpandedMode)
        assertEquals(listOf("NAV_TAB_PHOTOS", "NAV_TAB_COLLECTIONS"), cfg.allowedTabs)

        // [W008.5] & [W008.6] PS5 / Xbox Series X 4K 16:9 direct capture & Ultra HDR / 10-bit HEIC detection
        val ps5Heic = com.sidelineiq.app.data.ocr.Android18PhotoPickerCompat.classifyPickerMediaSource(
            mimeType = "image/heic",
            width = 3840,
            height = 2160,
            wasWideGamutOrHdr = true
        )
        assertTrue(ps5Heic.isDirect16x9ConsoleScreenshot)
        assertTrue(ps5Heic.skipPerspectiveWarp)
        assertTrue(ps5Heic.isUltraHdrOrWideGamutInput)

        // [W008.7] Auto-purge temporary cache files under cacheDir/tv_ocr/ older than 60 seconds
        val tmpCache = kotlin.io.path.createTempDirectory("sideline_w008_cache").toFile()
        try {
            val ocrDir = java.io.File(tmpCache, "tv_ocr").apply { mkdirs() }
            val now = 1_800_000_000_000L
            val expiredCrop = java.io.File(ocrDir, "crop_old.jpg").apply {
                writeText("expired")
                setLastModified(now - 75_000L) // 75s old (> 60s threshold)
            }
            val freshCrop = java.io.File(ocrDir, "crop_fresh.jpg").apply {
                writeText("fresh")
                setLastModified(now - 15_000L) // 15s old (< 60s threshold)
            }

            val purged = com.sidelineiq.app.core.memory.BitmapLifecycleGuard.sweepExpiredOcrCacheFiles(
                cacheDir = tmpCache,
                maxAgeMs = 60_000L,
                nowEpochMs = now
            )
            assertEquals(1, purged)
            assertTrue(!expiredCrop.exists())
            assertTrue(freshCrop.exists())
        } finally {
            tmpCache.deleteRecursively()
        }
    }

    @Test
    fun wave009_bezelCropKeystoreAes256GcmStreamingStepDeltaAndStoreFalse() {
        // [W009.1] Inactive black TV bezel margin auto-cropper (~38% token reduction)
        val w = 160
        val h = 90
        val bezelFrame = IntArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            // Active illuminated TV sits inside central ~78% x 78% (~61% area -> ~39% bezel savings!)
            val insideTv = x in 18 until 142 && y in 10 until 80
            val v = if (insideTv) 150 else 8
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val crop = com.sidelineiq.app.data.ocr.TvImagePreProcessor.detectActiveTvBezelCropBounds(bezelFrame, w, h)
        assertTrue("Expected >= 30% bezel trim token savings, got ${crop.bezelTrimSavedPct}%", crop.bezelTrimSavedPct in 30..48)

        val fullTokens = com.sidelineiq.app.data.ocr.TvScreenStructuredExtractor.estimateHeliumTokenCount(1920, 1080, 260, 300)
        val croppedTokens = com.sidelineiq.app.data.ocr.TvScreenStructuredExtractor.estimateHeliumTokenCount(1490, 840, 260, 300)
        assertTrue(croppedTokens < fullTokens)

        // [W009.6] Deterministic SHA-256 frame hash for offline Airplane-Mode queue
        val shaA = com.sidelineiq.app.data.ocr.TvImagePreProcessor.computeFrameSha256(bezelFrame, w, h)
        val shaB = com.sidelineiq.app.data.ocr.TvImagePreProcessor.computeFrameSha256(bezelFrame, w, h)
        assertEquals(32, shaA.length)
        assertEquals(shaA, shaB)

        // [W009.2] AES-256-GCM authenticated encryption & tamper rejection
        val keyGen = javax.crypto.KeyGenerator.getInstance("AES").apply { init(256) }
        val secretKey = keyGen.generateKey()
        val encrypted = com.sidelineiq.app.core.security.HardwareKeystoreApiKeyVault.encryptWithSecretKey(
            plaintext = "AIzaSy_TestHeliumKey_Pixel10ProXL",
            secretKey = secretKey
        )
        assertTrue(encrypted.ciphertextBase64 != "AIzaSy_TestHeliumKey_Pixel10ProXL")
        val decrypted = com.sidelineiq.app.core.security.HardwareKeystoreApiKeyVault.decryptWithSecretKey(encrypted, secretKey)
        assertEquals("AIzaSy_TestHeliumKey_Pixel10ProXL", decrypted)

        // [W009.3], [W009.4], & [W009.7] store=false enforcement, 3,500ms RTT cap, and streaming step.delta partial row preview
        assertEquals(3_500L, com.sidelineiq.app.data.ocr.TvScreenStructuredExtractor.CLOUD_RTT_FALLBACK_TIMEOUT_MS)
        val payload = com.sidelineiq.app.data.ocr.TvScreenStructuredExtractor.buildHeliumInteractionsPayload(
            jpegBase64 = "dGVzdA==",
            target = com.sidelineiq.app.core.model.OcrScreenTarget.RECRUIT_BOARD,
            stream = true
        )
        assertTrue(payload.contains("\"store\": false"))
        assertTrue(payload.contains("\"stream\": true"))

        // Simulate streaming SSE step.delta where Row #1 completes while Row #2 is still mid-object!
        val acc = StringBuilder()
        val sseChunk1 = """data: {"type":"step.delta","delta":{"text":"[{\"primaryLabel\":\"DJ Lagway\",\"positionOrTag\":\"QB\",\"numericMetricA\":5,\"numericMetricB\":50,\"rawNotes\":\"Florida A+ A B+\",\"confidence\":0.94},{\"primaryLabel\":\"Incomp"}}"""
        val partialAfterChunk1 = com.sidelineiq.app.data.ocr.TvScreenStructuredExtractor.appendStreamingSseEventAndExtractPartialRows(
            sseLine = sseChunk1,
            accumulatedModelText = acc,
            target = com.sidelineiq.app.core.model.OcrScreenTarget.RECRUIT_BOARD
        )
        assertEquals(1, partialAfterChunk1.size)
        assertEquals("DJ Lagway", partialAfterChunk1[0].primaryLabel)
        assertEquals("Florida", partialAfterChunk1[0].matchedFbsRival)
        assertEquals(listOf("A+", "A", "B+"), partialAfterChunk1[0].extractedPitchGrades)
    }

    @Test
    fun wave010_tensorG5CoachingBrainSemanticSearchMemoryUnloadAndBenchmark() {
        val brain = com.sidelineiq.app.domain.ai.OnDeviceCoachingBrain

        // [W010.1] & [W010.2] 100% offline structured table parsing -> typed CfbRecruitEntity & MaddenPlayerContractEntity
        val rawRecruitTvText = """
            Jeremiah Smith WR 5 65 Ohio State A+ A A- VERBAL
            Caleb Downs FS 5 50 Alabama A+ A+ B+
        """.trimIndent()
        val parsedRecruitRows = brain.parseOfflineStructuredTable(
            rawText = rawRecruitTvText,
            target = com.sidelineiq.app.core.model.OcrScreenTarget.RECRUIT_BOARD
        )
        assertEquals(2, parsedRecruitRows.size)
        val recruitEntity = brain.mapRowToCfbRecruitSchema(parsedRecruitRows[0], programId = 7L)
        assertEquals("WR", recruitEntity.position)
        assertEquals(5, recruitEntity.starRating)
        assertEquals("Ohio State", recruitEntity.rivalSchoolName)
        assertEquals(com.sidelineiq.app.core.model.FlipRiskLevel.HIGH_FLIP_ALERT, recruitEntity.flipRiskLevel)

        val rawMaddenTvText = "Micah Parsons EDGE 97 29 SSXF AGE 27"
        val parsedContractRows = brain.parseOfflineStructuredTable(
            rawText = rawMaddenTvText,
            target = com.sidelineiq.app.core.model.OcrScreenTarget.CAP_TABLE
        )
        assertEquals(1, parsedContractRows.size)
        val contractEntity = brain.mapRowToMaddenContractSchema(parsedContractRows[0], programId = 9L)
        assertEquals("EDGE", contractEntity.position)
        assertEquals(97, contractEntity.overallRating)
        assertEquals(com.sidelineiq.app.core.model.MaddenDevTrait.X_FACTOR, contractEntity.devTrait)
        assertEquals(27, contractEntity.age)

        // [W010.3] On-device 64-D semantic vector embeddings matching "beater for cover 3 mable"
        val notes = listOf(
            com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity(
                id = 1L,
                programId = 1L,
                targetShell = com.sidelineiq.app.core.model.CoverageShell.COVER_0_BLITZ,
                preferredFieldZone = com.sidelineiq.app.core.model.FieldZone.LOW_RED_ZONE,
                formationName = "Gun Empty",
                playName = "Quick Slant Zig",
                primaryReadAndHotRoute = "Hot slant beats Cover 0 man blitz",
                historicalWinRatePct = 80
            ),
            com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity(
                id = 2L,
                programId = 1L,
                targetShell = com.sidelineiq.app.core.model.CoverageShell.COVER_3_SKY,
                preferredFieldZone = com.sidelineiq.app.core.model.FieldZone.OPEN_FIELD,
                formationName = "Gun Trips TE",
                playName = "Flood Sail Mable Beater",
                primaryReadAndHotRoute = "High-low sideline corner + flat vs Cover 3 Mable",
                historicalWinRatePct = 76
            )
        )
        val ranked = brain.rankPlaybookCounters("beater for cover 3 mable", notes)
        assertEquals(2L, ranked.first().note.id)
        assertTrue(ranked.first().similarityScore > ranked.last().similarityScore)
        assertTrue(brain.cachedVectorCount() >= 2)

        // [W010.4] Android 18 TRIM_MEMORY_UI_HIDDEN (20) unloads cached NPU/vector embeddings immediately
        val evicted = brain.onAndroid18TrimMemory(20)
        assertTrue(evicted >= 2)
        assertEquals(0, brain.cachedVectorCount())

        // [W010.5] Local confidence calibration penalizes out-of-range / placeholder rows
        val noisyRow = com.sidelineiq.app.data.ocr.OcrExtractedFieldRow(
            primaryLabel = "TV",
            positionOrTag = "???",
            numericMetricA = 9,
            numericMetricB = 140,
            rawNotes = "",
            confidence = 0.85f
        )
        val calibratedNoisy = brain.calibrateFieldConfidence(noisyRow, com.sidelineiq.app.core.model.OcrScreenTarget.RECRUIT_BOARD)
        assertTrue(calibratedNoisy.calibratedConfidence < 0.78f)

        // [W010.6] Zero-latency tactical explanation synthesis ("Why Go For It beats 54-yd R-Hash FG here")
        val rec = GameDayCoachingEngines.evaluateFourthDown(
            gameTitle = GameTitle.CFB_27,
            yardsToGain = 3,
            yardLineFromOwnGoal = 63, // OPP 37 -> 54-yd FG!
            hashMark = HashMark.RIGHT,
            scoreDiff = -3,
            quarter = 4,
            clockSecondsRemaining = 210,
            kickerKpw = 88,
            windMph = -12
        )
        val explanation = brain.synthesizeTacticalExplanation(
            gameTitle = GameTitle.CFB_27,
            down = 4,
            yardsToGain = 3,
            yardLineFromOwnGoal = 63,
            hashMark = HashMark.RIGHT,
            windMph = -12,
            rec = rec
        )
        assertTrue(explanation.contains("54-yd") || explanation.contains("R-Hash"))

        // [W010.7] End-to-end benchmark < 450 ms P95 and < 16 MB transient heap
        val bench = brain.benchmarkEndToEndOfflineParse(
            rawText = rawRecruitTvText,
            target = com.sidelineiq.app.core.model.OcrScreenTarget.RECRUIT_BOARD
        )
        assertTrue("Expected < 450 ms, got ${bench.elapsedMs} ms", bench.withinLatencyBudget)
        assertTrue("Expected < 16 MB transient heap, got ${bench.peakTransientBytes} bytes", bench.withinMemoryBudget)
        assertTrue(bench.certifiedForPixel10ProXl)
    }

    @Test
    fun waves011To014_driveMomentumDefensiveCallSheetSpecialTeamsAndAudibleBags() {
        val eng = com.sidelineiq.app.domain.gameday.DriveAndCoordinatorEngines

        // ==================== WAVE 011: DRIVE TRACKER, MOMENTUM & AUTO-ADVANCE ====================
        val baseSession = com.sidelineiq.app.data.local.entity.GameSessionEntity(
            id = 10L,
            programId = 1L,
            opponentName = "Michigan",
            myScore = 24,
            oppScore = 17,
            quarter = 4,
            clockSecondsRemaining = 0,
            myTimeouts = 2,
            oppTimeouts = 1,
            currentDown = 1,
            yardsToGain = 10,
            yardLineFromOwnGoal = 30,
            oppAvgStartYardLine = 22
        )

        val logs = listOf(
            com.sidelineiq.app.data.local.entity.PlayCallLogEntity(
                sessionId = 10L,
                down = 1,
                distance = 10,
                yardLineFromOwnGoal = 30,
                hashMark = HashMark.LEFT,
                fieldZone = com.sidelineiq.app.core.model.FieldZone.OPEN_FIELD,
                playConcept = "Inside Zone",
                playCategory = com.sidelineiq.app.core.model.PlayCategory.RUN,
                opponentShell = com.sidelineiq.app.core.model.CoverageShell.COVER_3_SKY,
                yardsGained = 2,
                outcomeTag = com.sidelineiq.app.core.model.PlayOutcomeTag.NEUTRAL,
                timestampEpochMs = 1_000L,
                driveNumber = 1
            ),
            com.sidelineiq.app.data.local.entity.PlayCallLogEntity(
                sessionId = 10L,
                down = 1,
                distance = 10,
                yardLineFromOwnGoal = 45,
                hashMark = HashMark.MIDDLE,
                fieldZone = com.sidelineiq.app.core.model.FieldZone.OPEN_FIELD,
                playConcept = "Inside Zone",
                playCategory = com.sidelineiq.app.core.model.PlayCategory.RUN,
                opponentShell = com.sidelineiq.app.core.model.CoverageShell.COVER_0_BLITZ,
                yardsGained = 0,
                outcomeTag = com.sidelineiq.app.core.model.PlayOutcomeTag.BURNED_PRESSURE,
                timestampEpochMs = 2_000L,
                driveNumber = 1
            ),
            com.sidelineiq.app.data.local.entity.PlayCallLogEntity(
                sessionId = 10L,
                down = 1,
                distance = 10,
                yardLineFromOwnGoal = 60,
                hashMark = HashMark.RIGHT,
                fieldZone = com.sidelineiq.app.core.model.FieldZone.FOUR_DOWN_TERRITORY,
                playConcept = "Duo",
                playCategory = com.sidelineiq.app.core.model.PlayCategory.RUN,
                opponentShell = com.sidelineiq.app.core.model.CoverageShell.COVER_4_QUARTERS,
                yardsGained = 14,
                outcomeTag = com.sidelineiq.app.core.model.PlayOutcomeTag.WORKED,
                timestampEpochMs = 3_000L,
                driveNumber = 1
            ),
            com.sidelineiq.app.data.local.entity.PlayCallLogEntity(
                sessionId = 10L,
                down = 2,
                distance = 6,
                yardLineFromOwnGoal = 82,
                hashMark = HashMark.RIGHT,
                fieldZone = com.sidelineiq.app.core.model.FieldZone.HIGH_RED_ZONE,
                playConcept = "Flood Divide",
                playCategory = com.sidelineiq.app.core.model.PlayCategory.DROPBACK_PASS,
                opponentShell = com.sidelineiq.app.core.model.CoverageShell.COVER_3_SKY,
                yardsGained = 18,
                outcomeTag = com.sidelineiq.app.core.model.PlayOutcomeTag.WORKED,
                timestampEpochMs = 4_000L,
                driveNumber = 2
            ),
            // [W012] Two Defensive Call-Sheet snaps
            com.sidelineiq.app.data.local.entity.PlayCallLogEntity(
                sessionId = 10L,
                down = 3,
                distance = 7,
                yardLineFromOwnGoal = 55,
                hashMark = HashMark.RIGHT,
                fieldZone = com.sidelineiq.app.core.model.FieldZone.OPEN_FIELD,
                playConcept = "Cover 4 Palms Sim",
                playCategory = com.sidelineiq.app.core.model.PlayCategory.DROPBACK_PASS,
                opponentShell = com.sidelineiq.app.core.model.CoverageShell.MATCH_PALMS,
                yardsGained = -4,
                outcomeTag = com.sidelineiq.app.core.model.PlayOutcomeTag.WORKED,
                timestampEpochMs = 5_000L,
                isDefensiveCallLog = true,
                oppPersonnelTag = com.sidelineiq.app.core.model.OpponentPersonnelGroup.EMPTY.name,
                defPressureTypeTag = com.sidelineiq.app.core.model.DefensivePressurePackage.SIM_CREEPER.name,
                oppThreatTag = com.sidelineiq.app.core.model.OpponentThreatTell.QB_SCRAMBLE.name
            )
        )

        val dm = eng.analyzeDrivesAndMomentum(baseSession, logs)
        assertEquals(2, dm.drives.size)
        assertEquals(12.0, dm.pointsPerDrive, 0.01)
        assertEquals(2, dm.explosivePlayCount)
        assertEquals(50, dm.explosivePlayRatePct)
        assertEquals(1, dm.stuffCount)
        assertEquals(25, dm.stuffRatePct)
        assertTrue(dm.firstDownRunPredictabilityAlert != null)
        assertEquals(100, dm.highRedZoneTdPct)
        assertEquals(3, dm.postGameThreeBullets.size)

        // [W011.5] Auto-advance ball spot and down/distance
        val snap1 = eng.advanceBallSpotAndDownDistance(baseSession, yardsGained = 6)
        assertFalse(snap1.resultedInFirstDown)
        assertEquals(2, snap1.updatedSession.currentDown)
        assertEquals(4, snap1.updatedSession.yardsToGain)
        assertEquals(36, snap1.updatedSession.yardLineFromOwnGoal)

        val snap2 = eng.advanceBallSpotAndDownDistance(snap1.updatedSession, yardsGained = 7)
        assertTrue(snap2.resultedInFirstDown)
        assertEquals(1, snap2.updatedSession.currentDown)
        assertEquals(10, snap2.updatedSession.yardsToGain)
        assertEquals(43, snap2.updatedSession.yardLineFromOwnGoal)

        // ==================== WAVE 012: DEFENSIVE CALL-SHEET ====================
        val defSheet = eng.analyzeDefensiveCallSheet(
            gameTitle = GameTitle.CFB_27,
            allLogs = logs,
            selectedShell = com.sidelineiq.app.core.model.CoverageShell.COVER_3_SKY,
            scoreDiff = 7,
            quarter = 4
        )
        assertEquals(1, defSheet.totalDefensiveSnaps)
        assertEquals("Empty", defSheet.dominantPersonnelLabel)
        assertEquals(com.sidelineiq.app.core.model.OpponentThreatTell.QB_SCRAMBLE, defSheet.flaggedThreatTell)
        assertTrue(defSheet.recommendedShellAndContain.contains("QB Spy"))
        assertEquals(100, defSheet.pressureWinRatesByPackage[com.sidelineiq.app.core.model.DefensivePressurePackage.SIM_CREEPER])
        assertTrue(defSheet.maddenCoachingAdjustments.contains("Zone Drops"))

        // ==================== WAVE 013: SPECIAL TEAMS & HIDDEN YARDS ====================
        val stHidden = eng.evaluateSpecialTeamsAndHiddenYards(
            gameTitle = GameTitle.CFB_27,
            session = baseSession,
            drives = dm.drives,
            kickerKpw = 90,
            windMph = 0,
            weHavePossession = true
        )
        // Drive #1 start 30, Drive #2 start 82 -> mean 56 vs Opp 22 = +34 net hidden yards
        assertEquals(34, stHidden.hiddenYardageNetDiff)

        val lateDefSession = baseSession.copy(
            quarter = 4,
            clockSecondsRemaining = 6,
            currentDown = 4,
            yardsToGain = 2,
            yardLineFromOwnGoal = 48
        )
        val stDefAlerts = eng.evaluateSpecialTeamsAndHiddenYards(
            gameTitle = GameTitle.CFB_27,
            session = lateDefSession,
            drives = dm.drives,
            kickerKpw = 90,
            windMph = 0,
            weHavePossession = false
        )
        assertTrue(stDefAlerts.puntReturnSafeManAlert?.contains("PUNT SAFE MAN") == true)
        assertTrue(stDefAlerts.hailMaryPreventAlert?.contains("PREVENT") == true)

        val wideHashSession = baseSession.copy(
            quarter = 2,
            clockSecondsRemaining = 14,
            currentDown = 3,
            yardsToGain = 14,
            yardLineFromOwnGoal = 71, // 46-yd FG
            currentHash = HashMark.RIGHT
        )
        val stCenterCue = eng.evaluateSpecialTeamsAndHiddenYards(
            gameTitle = GameTitle.CFB_27,
            session = wideHashSession,
            drives = dm.drives,
            kickerKpw = 90,
            windMph = 0,
            weHavePossession = true
        )
        assertTrue(stCenterCue.wideHashCenteringRunCue?.contains("LEFT SWEEP") == true)

        // ==================== WAVE 014: 4-PLAY AUDIBLE BAG, BAYESIAN RANKING & JSON PACK ====================
        val customNotes = listOf(
            com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity(
                id = 11L,
                programId = 1L,
                targetShell = com.sidelineiq.app.core.model.CoverageShell.COVER_3_SKY,
                preferredFieldZone = com.sidelineiq.app.core.model.FieldZone.HIGH_RED_ZONE,
                formationName = "Gun Trips TE",
                playName = "Flood Divide",
                primaryReadAndHotRoute = "High-low flat defender",
                historicalWinRatePct = 75,
                audibleSlotTag = com.sidelineiq.app.core.model.AudibleSlot.SQUARE_X.name,
                hotRouteShorthand = "X->Drag, Y->Seam, RB->Texas",
                isStarredBreadAndButter = true
            ),
            com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity(
                id = 12L,
                programId = 1L,
                targetShell = com.sidelineiq.app.core.model.CoverageShell.COVER_2,
                preferredFieldZone = com.sidelineiq.app.core.model.FieldZone.OPEN_FIELD,
                formationName = "Gun Trips TE",
                playName = "Smash Post",
                primaryReadAndHotRoute = "Split safeties",
                historicalWinRatePct = 72,
                audibleSlotTag = com.sidelineiq.app.core.model.AudibleSlot.TRIANGLE_Y.name
            ),
            com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity(
                id = 13L,
                programId = 1L,
                targetShell = com.sidelineiq.app.core.model.CoverageShell.MATCH_PALMS,
                preferredFieldZone = com.sidelineiq.app.core.model.FieldZone.OPEN_FIELD,
                formationName = "Gun Trips TE",
                playName = "Inside Zone RPO",
                primaryReadAndHotRoute = "Count box",
                historicalWinRatePct = 70,
                audibleSlotTag = com.sidelineiq.app.core.model.AudibleSlot.L1_LB.name
            )
        )

        val starredOnly = eng.rankPlaysWithBayesianLiveLogs(customNotes, logs, onlyStarredBreadAndButter = true)
        assertEquals(1, starredOnly.size)
        assertEquals(listOf("X->Drag", "Y->Seam", "RB->Texas"), starredOnly[0].parsedHotRoutes)
        assertTrue(starredOnly[0].posteriorWinRatePct >= 75) // Flood Divide worked in logs -> posterior boosted!

        val allRanked = eng.rankPlaysWithBayesianLiveLogs(customNotes, logs, onlyStarredBreadAndButter = false)
        val bags = eng.buildFormationAudibleBags(allRanked)
        assertEquals(1, bags.size)
        assertFalse(bags[0].coversManBlitz)
        assertTrue(bags[0].blindspotWarnings.any { it.contains("Man-Blitz") })

        val exportedJson = eng.exportPlaybookCounterPackJson(customNotes)
        val reimported = eng.importPlaybookCounterPackJson(exportedJson, targetProgramId = 99L)
        assertEquals(3, reimported.size)
        assertEquals("X->Drag, Y->Seam, RB->Texas", reimported[0].hotRouteShorthand)
        assertTrue(reimported[0].isStarredBreadAndButter)
    }

    @Test
    fun wave015_fullFbsNflCatalogTeamBuilderWebpHighlightListAndPhotoBackupArchive() {
        // [W015.1] Complete 138 FBS (+ 4 Generic FCS) college football programs + all 32 NFL franchises
        val cfbTeams = com.sidelineiq.app.core.model.TeamCatalog.CFB_TEAMS
        val nflTeams = com.sidelineiq.app.core.model.TeamCatalog.NFL_TEAMS
        val fbsTeams = cfbTeams.filter { it.conferenceOrDivision != "FCS" }
        val fcsTeams = cfbTeams.filter { it.conferenceOrDivision == "FCS" }
        assertEquals(138, fbsTeams.size)
        assertEquals(4, fcsTeams.size)
        assertEquals(142, cfbTeams.size)
        assertEquals(cfbTeams.size, cfbTeams.map { it.name.lowercase() }.distinct().size)
        assertEquals(32, nflTeams.size)
        assertEquals(32, nflTeams.map { it.abbr }.distinct().size)

        // Verify fuzzy ranking/venue prefix resolution, Delaware Blue Hens, NDSU, and FCS slots
        val resolvedDelaware = com.sidelineiq.app.core.model.TeamCatalog.resolveTeam("Delaware", GameTitle.CFB_27)
        assertEquals("DEL", resolvedDelaware.abbr)
        assertEquals("C-USA", resolvedDelaware.conferenceOrDivision)
        val resolvedNdsu = com.sidelineiq.app.core.model.TeamCatalog.resolveTeam("North Dakota State", GameTitle.CFB_27)
        assertEquals("NDSU", resolvedNdsu.abbr)
        val resolvedFcsEast = com.sidelineiq.app.core.model.TeamCatalog.resolveTeam("vs FCS East", GameTitle.CFB_27)
        assertEquals("FCS East", resolvedFcsEast.name)
        assertEquals("FCS", resolvedFcsEast.conferenceOrDivision)
        val resolvedRank = com.sidelineiq.app.core.model.TeamCatalog.resolveTeam("#4 Ohio State", GameTitle.CFB_27)
        assertEquals("Ohio State", resolvedRank.name)
        assertEquals("OSU", resolvedRank.abbr)
        val resolvedBoise = com.sidelineiq.app.core.model.TeamCatalog.resolveTeam("@ Boise State", GameTitle.CFB_27)
        assertEquals("Boise State", resolvedBoise.name)
        assertEquals("Pac-12", resolvedBoise.conferenceOrDivision)
        val resolvedJmu = com.sidelineiq.app.core.model.TeamCatalog.resolveTeam("James Madison", GameTitle.CFB_27)
        assertEquals("Sun Belt", resolvedJmu.conferenceOrDivision)

        // [W015.4] TeamBuilder custom primary & secondary #RRGGBB hex parsing + override resolution
        val parsedPrim = com.sidelineiq.app.core.model.TeamCatalog.parseHexColorOrNull("#14532D")
        val parsedSec = com.sidelineiq.app.core.model.TeamCatalog.parseHexColorOrNull("F59E0B")
        assertEquals(0xFF14532DL, parsedPrim)
        assertEquals(0xFFF59E0BL, parsedSec)
        assertEquals(null, com.sidelineiq.app.core.model.TeamCatalog.parseHexColorOrNull("XYZ"))
        assertEquals("#14532D", com.sidelineiq.app.core.model.TeamCatalog.formatHexRgb(parsedPrim!!))

        val customTb = com.sidelineiq.app.core.model.TeamCatalog.resolveTeam(
            rawName = "Anchorage Huskies",
            preferredGame = GameTitle.CFB_27,
            customColorOverrideHex = parsedPrim,
            customSecondaryOverrideHex = parsedSec!!
        )
        assertEquals(0xFF14532DL, customTb.primaryHex)
        assertEquals(0xFFF59E0BL, customTb.secondaryHex)

        // [W015.5] & [W015.6] 3-photo highlight cap, deduplication, and 160 KB WebP media cap invariant
        assertEquals(160 * 1024, com.sidelineiq.app.core.media.SidelineMediaStore.MAX_STORED_WEBP_BYTES)
        val encodedHighlights = com.sidelineiq.app.core.media.SidelineMediaStore.encodePhotoPathList(
            listOf("/tmp/a.webp", "/tmp/b.webp", "/tmp/a.webp", "/tmp/c.webp", "/tmp/d.webp")
        )
        val decodedHighlights = com.sidelineiq.app.core.media.SidelineMediaStore.decodePhotoPathList(encodedHighlights)
        assertEquals(listOf("/tmp/a.webp", "/tmp/b.webp", "/tmp/c.webp"), decodedHighlights)

        // [W015.7] Photo-inclusive .sidelinebackup ZIP archive streaming + cross-device path remapping + legacy JSON compatibility
        val srcMediaDir = kotlin.io.path.createTempDirectory("sideline_w015_src").toFile()
        val dstMediaDir = kotlin.io.path.createTempDirectory("sideline_w015_dst").toFile()
        try {
            val stadiumFile = java.io.File(srcMediaDir, "stadium_banner_101.webp").apply {
                writeBytes(ByteArray(2048) { (it % 251).toByte() })
            }
            val headshotFile = java.io.File(srcMediaDir, "player_headshot_202.webp").apply {
                writeBytes(ByteArray(1024) { ((it * 7) % 251).toByte() })
            }
            val highlight1 = java.io.File(srcMediaDir, "game_highlight_301.webp").apply {
                writeBytes(ByteArray(1536) { ((it * 13) % 251).toByte() })
            }

            val payload = com.sidelineiq.app.data.backup.SidelineFullBackupPayload(
                programs = listOf(
                    com.sidelineiq.app.data.local.entity.CoachProgramEntity(
                        id = 1L,
                        gameTitle = GameTitle.CFB_27,
                        teamName = "Anchorage Huskies",
                        seasonYear = 2028,
                        weekNumber = 4,
                        conferenceOrDivision = "Pac-12",
                        offensivePlaybook = "Spread",
                        defensivePlaybook = "4-2-5",
                        stadiumBannerPath = stadiumFile.absolutePath,
                        customPrimaryHex = 0xFF14532DL,
                        customSecondaryHex = 0xFFF59E0BL
                    )
                ),
                gameSessions = listOf(
                    com.sidelineiq.app.data.local.entity.GameSessionEntity(
                        id = 5L,
                        programId = 1L,
                        opponentName = "Boise State",
                        myScore = 34,
                        oppScore = 27,
                        quarter = 4,
                        clockSecondsRemaining = 0,
                        myTimeouts = 0,
                        oppTimeouts = 0,
                        isArchivedCompletedGame = true,
                        highlightPhotoPaths = highlight1.absolutePath
                    )
                ),
                playerStatLines = listOf(
                    com.sidelineiq.app.data.local.entity.PlayerStatLineEntity(
                        id = 9L,
                        campaignTag = "Anchorage Dynasty",
                        seasonYear = 2028,
                        scopeLabel = "Season",
                        playerName = "Marcus Vance",
                        position = "QB",
                        passYards = 1280,
                        passTouchdowns = 14,
                        photoPath = headshotFile.absolutePath
                    )
                )
            )

            val archiveBytes = java.io.ByteArrayOutputStream().also { out ->
                com.sidelineiq.app.data.backup.SidelineDatabaseBackupManager.writeBackupArchiveToStream(payload, out)
            }.toByteArray()
            // Verify ZIP magic bytes 'P','K'
            assertEquals('P'.code.toByte(), archiveBytes[0])
            assertEquals('K'.code.toByte(), archiveBytes[1])

            val restored = com.sidelineiq.app.data.backup.SidelineDatabaseBackupManager.readBackupArchiveOrLegacyJson(
                inputStream = java.io.ByteArrayInputStream(archiveBytes),
                targetMediaDir = dstMediaDir
            )
            val expectedDestStadium = java.io.File(dstMediaDir, "stadium_banner_101.webp")
            val expectedDestHeadshot = java.io.File(dstMediaDir, "player_headshot_202.webp")
            val expectedDestHighlight = java.io.File(dstMediaDir, "game_highlight_301.webp")
            assertTrue(expectedDestStadium.exists())
            assertTrue(expectedDestHeadshot.exists())
            assertTrue(expectedDestHighlight.exists())
            assertEquals(2048L, expectedDestStadium.length())
            assertEquals(expectedDestStadium.absolutePath, restored.programs.single().stadiumBannerPath)
            assertEquals(expectedDestHeadshot.absolutePath, restored.playerStatLines.single().photoPath)
            assertEquals(expectedDestHighlight.absolutePath, restored.gameSessions.single().highlightPhotoPaths)
            assertEquals(0xFF14532DL, restored.programs.single().customPrimaryHex)
            assertEquals(0xFFF59E0BL, restored.programs.single().customSecondaryHex)

            // Also verify legacy plain JSON backup restores cleanly through the same reader!
            val legacyJsonBytes = com.sidelineiq.app.data.backup.SidelineDatabaseBackupManager
                .encodePayloadToJson(payload)
                .toByteArray(Charsets.UTF_8)
            val restoredFromJson = com.sidelineiq.app.data.backup.SidelineDatabaseBackupManager.readBackupArchiveOrLegacyJson(
                inputStream = java.io.ByteArrayInputStream(legacyJsonBytes),
                targetMediaDir = dstMediaDir
            )
            assertEquals("Anchorage Huskies", restoredFromJson.programs.single().teamName)
        } finally {
            srcMediaDir.deleteRecursively()
            dstMediaDir.deleteRecursively()
        }
    }
}
