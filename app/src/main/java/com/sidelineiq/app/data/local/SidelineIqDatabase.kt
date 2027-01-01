package com.sidelineiq.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.core.model.NilRiskLevel
import com.sidelineiq.app.core.model.PlayCategory
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.core.model.RecruitActionRecommendation
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade
import com.sidelineiq.app.data.local.dao.DynastyDao
import com.sidelineiq.app.data.local.dao.FranchiseDao
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.dao.SyncAuditDao
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.DynastyBudgetEntity
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.data.local.entity.OcrCaptureAuditEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import com.sidelineiq.app.data.local.entity.WebhookSyncCursorEntity

@Database(
    entities = [
        CoachProgramEntity::class,
        GameSessionEntity::class,
        PlayCallLogEntity::class,
        PlaybookCounterNoteEntity::class,
        DynastyBudgetEntity::class,
        NilValuationEntity::class,
        CfbRecruitEntity::class,
        MaddenPlayerContractEntity::class,
        MaddenDraftProspectEntity::class,
        WebhookSyncCursorEntity::class,
        OcrCaptureAuditEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(SidelineConverters::class)
abstract class SidelineIqDatabase : RoomDatabase() {

    abstract fun gameDayDao(): GameDayDao
    abstract fun dynastyDao(): DynastyDao
    abstract fun franchiseDao(): FranchiseDao
    abstract fun syncAuditDao(): SyncAuditDao

    companion object {
        fun build(context: Context): SidelineIqDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SidelineIqDatabase::class.java,
                "sideline_iq_v1.db"
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}

/**
 * Seeds realistic CFB 27 Dynasty & Madden 27 Franchise starter programs on first launch
 * so every thumb-zone HUD, NIL guardrail, 5-stage funnel, and cap simulator is immediately actionable.
 */
object SidelineSeedInitializer {

    suspend fun ensureSeeded(db: SidelineIqDatabase) {
        val gameDayDao = db.gameDayDao()
        if (gameDayDao.countPrograms() > 0) return

        val dynastyDao = db.dynastyDao()
        val franchiseDao = db.franchiseDao()
        val syncDao = db.syncAuditDao()

        // 1. CFB 27 Dynasty Program
        val cfbProgramId = gameDayDao.insertProgram(
            CoachProgramEntity(
                gameTitle = GameTitle.CFB_27,
                teamName = "Ohio State Buckeyes",
                seasonYear = 2027,
                weekNumber = 9,
                conferenceOrDivision = "Big Ten",
                offensivePlaybook = "Multiple Power Spread (Custom)",
                defensivePlaybook = "4-2-5 Quarters Match"
            )
        )

        val cfbSessionId = gameDayDao.insertGameSession(
            GameSessionEntity(
                programId = cfbProgramId,
                opponentName = "#7 Penn State",
                myScore = 24,
                oppScore = 21,
                quarter = 4,
                clockSecondsRemaining = 134, // 2:14 left
                myTimeouts = 3,
                oppTimeouts = 1,
                currentDown = 4,
                yardsToGain = 3,
                yardLineFromOwnGoal = 62, // Opp 38
                currentHash = HashMark.RIGHT,
                wearAndTearSubAlert = "RB1 Moderate Torso Wear (-6 SPD, High Fumble Risk) • Sub RB2 on Inside Zone"
            )
        )

        gameDayDao.insertPlayLog(
            PlayCallLogEntity(
                sessionId = cfbSessionId,
                down = 3,
                distance = 7,
                yardLineFromOwnGoal = 58,
                hashMark = HashMark.RIGHT,
                fieldZone = FieldZone.OPEN_FIELD,
                playConcept = "Gun Trips TE • Flood Divide",
                playCategory = PlayCategory.DROPBACK_PASS,
                opponentShell = CoverageShell.COVER_3_SKY,
                yardsGained = 4,
                outcomeTag = PlayOutcomeTag.WORKED
            )
        )

        // Custom Playbook Counters for CFB 27
        gameDayDao.insertPlaybookCounters(
            listOf(
                PlaybookCounterNoteEntity(
                    programId = cfbProgramId,
                    targetShell = CoverageShell.COVER_3_SKY,
                    preferredFieldZone = FieldZone.FOUR_DOWN_TERRITORY,
                    formationName = "Gun Trips TE",
                    playName = "Flood / Seam Divide",
                    primaryReadAndHotRoute = "High-low flat curl defender; alert #3 TE seam split",
                    historicalWinRatePct = 76
                ),
                PlaybookCounterNoteEntity(
                    programId = cfbProgramId,
                    targetShell = CoverageShell.COVER_2,
                    preferredFieldZone = FieldZone.OPEN_FIELD,
                    formationName = "Gun Bunch Offset",
                    playName = "Smash Corner / Post Hole",
                    primaryReadAndHotRoute = "Motion Z for boundary leverage; hit 18-yd turkey hole",
                    historicalWinRatePct = 71
                ),
                PlaybookCounterNoteEntity(
                    programId = cfbProgramId,
                    targetShell = CoverageShell.MATCH_PALMS,
                    preferredFieldZone = FieldZone.FOUR_DOWN_TERRITORY,
                    formationName = "Singleback Wing Pair",
                    playName = "PA Dagger Switch",
                    primaryReadAndHotRoute = "Clear palms #2 carry with wheel; hit X dig at 14 yds",
                    historicalWinRatePct = 68
                ),
                PlaybookCounterNoteEntity(
                    programId = cfbProgramId,
                    targetShell = CoverageShell.COVER_0_BLITZ,
                    preferredFieldZone = FieldZone.HIGH_RED_ZONE,
                    formationName = "Gun Empty Quads",
                    playName = "Mesh Rail / Hot RB Angle",
                    primaryReadAndHotRoute = "Slide protection left; instant rub crosser vs zero man",
                    historicalWinRatePct = 82
                )
            )
        )

        // CFB 27 Dynasty Budget & NIL Guardrail
        dynastyDao.upsertBudget(
            DynastyBudgetEntity(
                programId = cfbProgramId,
                seasonYear = 2027,
                totalDynastyPoints = 1600,
                coordinatorStaffPts = 260,
                supportStaffBuffPts = 140,
                facilitiesTierPts = 280,
                equipmentTierPts = 120,
                recruitingNilPts = 460,
                rosterRetentionNilPts = 310,
                activeStaffBuffSummary = "OC Elite Recruiter T3 (+15 QB/WR Hrs) • DC Tactician T3 (+DB Press/Match)"
            )
        )

        dynastyDao.insertNilValuations(
            listOf(
                NilValuationEntity(
                    programId = cfbProgramId,
                    athleteName = "Marcus Vance",
                    position = "QB",
                    isReturningPlayer = false,
                    overallOrStarLabel = "5★ #2 Natl Field General",
                    expectedNilThousands = 750,
                    offeredNilThousands = 780, // +4% -> SAFE
                    riskLevel = NilRiskLevel.SAFE
                ),
                NilValuationEntity(
                    programId = cfbProgramId,
                    athleteName = "Jalen Mercer",
                    position = "LT",
                    isReturningPlayer = true,
                    overallOrStarLabel = "93 OVR Jr (Draft Borderline)",
                    expectedNilThousands = 620,
                    offeredNilThousands = 720, // +16.1% -> FLOOR_INFLATION_ALERT
                    riskLevel = NilRiskLevel.FLOOR_INFLATION_ALERT
                ),
                NilValuationEntity(
                    programId = cfbProgramId,
                    athleteName = "Tre'Von Brooks",
                    position = "WR",
                    isReturningPlayer = false,
                    overallOrStarLabel = "4★ Portal Deep Threat (97 SPD)",
                    expectedNilThousands = 480,
                    offeredNilThousands = 525, // +9.3% -> CAUTION
                    riskLevel = NilRiskLevel.CAUTION
                )
            )
        )

        // 5-Stage Recruiting Funnel + Graduating Storyline Prospect
        val graduatingEdgeRecruitId = dynastyDao.upsertRecruit(
            CfbRecruitEntity(
                programId = cfbProgramId,
                fullName = "Darius Sterling",
                position = "EDGE",
                starRating = 5,
                archetype = "Power Rusher",
                stage = RecruitStage.HARD_COMMIT,
                weeklyHoursAllocated = 0,
                maxHoursCap = 65,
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
                leadMarginPoints = 950,
                recommendedAction = RecruitActionRecommendation.LOCKED_CONSERVE_HOURS,
                flipRiskLevel = FlipRiskLevel.NONE,
                exportToMaddenDraftStoryline = "2× Big Ten Defensive POY, 34.5 Career Sacks, Relentless Motor Storyline"
            )
        )

        dynastyDao.insertRecruits(
            listOf(
                CfbRecruitEntity(
                    programId = cfbProgramId,
                    fullName = "Devon Holloway",
                    position = "CB",
                    starRating = 5,
                    archetype = "Man-to-Man",
                    stage = RecruitStage.VERBAL_COMMIT,
                    weeklyHoursAllocated = 50,
                    maxHoursCap = 65,
                    pipelineTier = 4,
                    dealbreakerName = "Championship Contender",
                    myDealbreakerGrade = SchoolGrade.A_PLUS,
                    requiredDealbreakerGrade = SchoolGrade.A_MINUS,
                    pitchName = "Title Contender",
                    motivatorGrade1 = SchoolGrade.A_PLUS,
                    motivatorGrade2 = SchoolGrade.A,
                    motivatorGrade3 = SchoolGrade.B_PLUS,
                    knownMotivatorCount = 3,
                    rivalSchoolName = "Oregon",
                    leadMarginPoints = 85, // Tight lead on Verbal -> High Flip Risk!
                    recommendedAction = RecruitActionRecommendation.URGENT_VISIT_FLIP_DEFENSE,
                    flipRiskLevel = FlipRiskLevel.HIGH_FLIP_ALERT
                ),
                CfbRecruitEntity(
                    programId = cfbProgramId,
                    fullName = "Kobe Henderson",
                    position = "OT",
                    starRating = 4,
                    archetype = "Pass Protector",
                    stage = RecruitStage.TOP_3,
                    weeklyHoursAllocated = 40,
                    maxHoursCap = 65,
                    pipelineTier = 5,
                    dealbreakerName = "Coach Prestige",
                    myDealbreakerGrade = SchoolGrade.A,
                    requiredDealbreakerGrade = SchoolGrade.B,
                    pitchName = "It's Game Time",
                    motivatorGrade1 = SchoolGrade.A,
                    motivatorGrade2 = SchoolGrade.A_MINUS,
                    motivatorGrade3 = SchoolGrade.A,
                    knownMotivatorCount = 3,
                    rivalSchoolName = "Michigan",
                    leadMarginPoints = 290,
                    recommendedAction = RecruitActionRecommendation.HARD_SELL,
                    flipRiskLevel = FlipRiskLevel.NONE
                ),
                CfbRecruitEntity(
                    programId = cfbProgramId,
                    fullName = "Malik Dorsey",
                    position = "ATH",
                    starRating = 4,
                    archetype = "Scrambler / Slot",
                    stage = RecruitStage.TOP_5,
                    weeklyHoursAllocated = 25,
                    maxHoursCap = 50,
                    pipelineTier = 3,
                    dealbreakerName = "Playing Style",
                    myDealbreakerGrade = SchoolGrade.B_PLUS,
                    requiredDealbreakerGrade = SchoolGrade.B_MINUS,
                    pitchName = "Grassroots",
                    motivatorGrade1 = SchoolGrade.A_MINUS,
                    motivatorGrade2 = SchoolGrade.B_PLUS,
                    motivatorGrade3 = SchoolGrade.C_PLUS,
                    knownMotivatorCount = 2,
                    rivalSchoolName = "Penn State",
                    leadMarginPoints = 110,
                    recommendedAction = RecruitActionRecommendation.SOFT_SELL,
                    flipRiskLevel = FlipRiskLevel.WATCH
                ),
                CfbRecruitEntity(
                    programId = cfbProgramId,
                    fullName = "Xavier Vance",
                    position = "DT",
                    starRating = 4,
                    archetype = "Run Stopper",
                    stage = RecruitStage.OPEN,
                    weeklyHoursAllocated = 50,
                    maxHoursCap = 50,
                    pipelineTier = 4,
                    dealbreakerName = "Proximity to Home",
                    myDealbreakerGrade = SchoolGrade.A,
                    requiredDealbreakerGrade = SchoolGrade.C_PLUS,
                    pitchName = "Unidentified",
                    motivatorGrade1 = SchoolGrade.A,
                    motivatorGrade2 = SchoolGrade.B,
                    motivatorGrade3 = SchoolGrade.B,
                    knownMotivatorCount = 1,
                    rivalSchoolName = "Notre Dame",
                    leadMarginPoints = -40,
                    recommendedAction = RecruitActionRecommendation.SEND_THE_HOUSE,
                    flipRiskLevel = FlipRiskLevel.NONE
                )
            )
        )

        // 2. Madden 27 Franchise Program
        val maddenProgramId = gameDayDao.insertProgram(
            CoachProgramEntity(
                gameTitle = GameTitle.MADDEN_27,
                teamName = "Philadelphia Eagles",
                seasonYear = 2027,
                weekNumber = 12,
                conferenceOrDivision = "NFC East",
                offensivePlaybook = "West Coast Spread RPO",
                defensivePlaybook = "Vic Fangio Disguised 3-4 Quarters"
            )
        )

        gameDayDao.insertGameSession(
            GameSessionEntity(
                programId = maddenProgramId,
                opponentName = "Dallas Cowboys",
                myScore = 20,
                oppScore = 17,
                quarter = 4,
                clockSecondsRemaining = 118, // Inside 2-Minute Warning
                myTimeouts = 2,
                oppTimeouts = 2,
                currentDown = 4,
                yardsToGain = 2,
                yardLineFromOwnGoal = 66, // Opp 34
                currentHash = HashMark.LEFT,
                wearAndTearSubAlert = "Pass Protection Alert: Slide RG/RT right vs Micah Parsons overload"
            )
        )

        gameDayDao.insertPlaybookCounters(
            listOf(
                PlaybookCounterNoteEntity(
                    programId = maddenProgramId,
                    targetShell = CoverageShell.COVER_3_SKY,
                    preferredFieldZone = FieldZone.FOUR_DOWN_TERRITORY,
                    formationName = "Gun Bunch Str Offset",
                    playName = "Portland / Seam Flood",
                    primaryReadAndHotRoute = "Streak solo WR left to hold FS; hit RB flat -> TE corner",
                    historicalWinRatePct = 73
                ),
                PlaybookCounterNoteEntity(
                    programId = maddenProgramId,
                    targetShell = CoverageShell.COVER_0_BLITZ,
                    preferredFieldZone = FieldZone.OPEN_FIELD,
                    formationName = "Gun Trey Y-Flex",
                    playName = "Z-Spot / Zig Whip",
                    primaryReadAndHotRoute = "Block TE, quick whip route beats man leverage before free rusher",
                    historicalWinRatePct = 79
                )
            )
        )

        franchiseDao.insertContracts(
            listOf(
                MaddenPlayerContractEntity(
                    programId = maddenProgramId,
                    externalMaddenRosterId = "MAD27_PHI_WR_11",
                    fullName = "A.J. Brown",
                    position = "WR",
                    depthOrder = 1,
                    age = 29,
                    overallRating = 96,
                    devTrait = MaddenDevTrait.X_FACTOR,
                    contractYearsLeft = 3,
                    baseSalaryMillions = 21.5,
                    proratedBonusMillions = 8.4,
                    totalPenaltyDeadCapMillions = 24.2,
                    plannedCapAction = CapActionType.RESTRUCTURE
                ),
                MaddenPlayerContractEntity(
                    programId = maddenProgramId,
                    externalMaddenRosterId = "MAD27_PHI_DT_98",
                    fullName = "Jalen Carter",
                    position = "DT",
                    depthOrder = 1,
                    age = 26,
                    overallRating = 95,
                    devTrait = MaddenDevTrait.X_FACTOR,
                    contractYearsLeft = 1,
                    baseSalaryMillions = 18.2,
                    proratedBonusMillions = 4.0,
                    totalPenaltyDeadCapMillions = 4.0,
                    plannedCapAction = CapActionType.EXTEND
                ),
                MaddenPlayerContractEntity(
                    programId = maddenProgramId,
                    externalMaddenRosterId = "MAD27_PHI_CB_24",
                    fullName = "Veteran Boundary CB",
                    position = "CB",
                    depthOrder = 2,
                    age = 31,
                    overallRating = 81,
                    devTrait = MaddenDevTrait.STAR,
                    contractYearsLeft = 2,
                    baseSalaryMillions = 13.0,
                    proratedBonusMillions = 3.2,
                    totalPenaltyDeadCapMillions = 6.4,
                    plannedCapAction = CapActionType.POST_JUNE1_CUT
                )
            )
        )

        franchiseDao.insertDraftProspects(
            listOf(
                MaddenDraftProspectEntity(
                    programId = maddenProgramId,
                    fullName = "Darius Sterling",
                    college = "Ohio State",
                    position = "EDGE",
                    archetype = "Power Rusher",
                    projectedRound = 1,
                    customBoardRank = 1,
                    fortyYardDashSeconds = 4.51,
                    combineGradeScore = 96,
                    scoutingLetterGrade = "A+",
                    linkedCfbRecruitId = graduatingEdgeRecruitId,
                    cfbStorylineNotes = "Imported from your CFB 27 Dynasty: 2× Big Ten DPOY, 34.5 Career Sacks"
                ),
                MaddenDraftProspectEntity(
                    programId = maddenProgramId,
                    fullName = "Camden Thorne",
                    college = "Texas",
                    position = "CB",
                    archetype = "Zone Hawk",
                    projectedRound = 1,
                    customBoardRank = 2,
                    fortyYardDashSeconds = 4.36,
                    combineGradeScore = 93,
                    scoutingLetterGrade = "A",
                    linkedCfbRecruitId = null,
                    cfbStorylineNotes = "Elite 1.48s 10-yd split • Fluid hips in Fangio Quarters"
                )
            )
        )

        syncDao.upsertWebhookCursor(
            WebhookSyncCursorEntity(
                programId = maddenProgramId,
                firebaseWebhookUrl = "https://us-east1-sideline-iq-sync.cloudfunctions.net/madden27ExportWebhook",
                franchiseLeagueId = "EAGLES_FRANCHISE_2027",
                lastSyncEpochMs = System.currentTimeMillis() - 240_000L,
                lastExportSha256 = "e3b0c44298fc1c149afbf4c8996fb924",
                lastUpsertedRosterCount = 53,
                syncStatusMessage = "Webhook Ready • Listening for Madden 27 Companion JSON Exports"
            )
        )
    }
}
