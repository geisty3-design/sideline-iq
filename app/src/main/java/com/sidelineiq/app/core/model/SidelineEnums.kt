package com.sidelineiq.app.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class GameTitle(val shortLabel: String, val fullTitle: String, val modeLabel: String) {
    CFB_27("CFB 27", "EA Sports College Football 27", "Dynasty"),
    MADDEN_27("MADDEN 27", "Madden NFL 27", "Franchise")
}

@Serializable
enum class HashMark(val label: String) {
    LEFT("L-Hash"),
    MIDDLE("Mid"),
    RIGHT("R-Hash")
}

@Serializable
enum class FieldZone(val label: String) {
    BACKED_UP("Backed Up (Own 1–10)"),
    OPEN_FIELD("Open Field (Own 11–Opp 41)"),
    FOUR_DOWN_TERRITORY("4-Down Zone (Opp 40–21)"),
    HIGH_RED_ZONE("High Red Zone (Opp 20–11)"),
    LOW_RED_ZONE("Low Red Zone (Opp 10–4)"),
    GOAL_LINE("Goal Line (Opp 3–1)");

    companion object {
        /** yardLineFromOwnGoal: 1..99 where 1 = Own 1, 50 = Midfield, 80 = Opp 20, 99 = Opp 1 */
        fun fromYardLine(yardLineFromOwnGoal: Int): FieldZone = when {
            yardLineFromOwnGoal <= 10 -> BACKED_UP
            yardLineFromOwnGoal <= 59 -> OPEN_FIELD
            yardLineFromOwnGoal <= 79 -> FOUR_DOWN_TERRITORY
            yardLineFromOwnGoal <= 89 -> HIGH_RED_ZONE
            yardLineFromOwnGoal <= 96 -> LOW_RED_ZONE
            else -> GOAL_LINE
        }
    }
}

@Serializable
enum class PlayCategory(val label: String) {
    RUN("Inside/Outside Run"),
    QUICK_GAME("Quick Game"),
    DROPBACK_PASS("Dropback Concept"),
    RPO("RPO Read"),
    PLAY_ACTION("Play Action"),
    SCREEN("Screen"),
    SPECIAL_TEAMS("Special Teams")
}

@Serializable
enum class CoverageShell(val shortLabel: String, val family: String) {
    COVER_2("Cover 2", "Two-High Zone"),
    COVER_3_SKY("Cover 3 Sky", "Single-High Zone"),
    COVER_4_QUARTERS("Quarters / C4", "Two-High Match/Zone"),
    MATCH_PALMS("Match / Palms", "Pattern Match"),
    MAN_COVER_1("Cover 1 Man", "Single-High Man"),
    COVER_0_BLITZ("Cover 0 Blitz", "All-Out Man Blitz"),
    ZONE_FIRE_BLITZ("Fire Zone Blitz", "3-Deep / 3-Under Sim"),
    RED_ZONE_BRACKET("RZ Bracket", "Compressed Goal-Line")
}

@Serializable
enum class PlayOutcomeTag(val label: String, val isPositive: Boolean) {
    WORKED("Worked", true),
    NEUTRAL("Neutral", true),
    BURNED_PRESSURE("Burned: Blitz/Pressure", false),
    BURNED_COVERAGE("Burned: Coverage Clamp", false),
    TURNOVER("Turnover", false)
}

@Serializable
enum class RecruitStage(val stepOrder: Int, val label: String) {
    OPEN(1, "Open"),
    TOP_5(2, "Top 5"),
    TOP_3(3, "Top 3"),
    VERBAL_COMMIT(4, "Verbal Commit"),
    HARD_COMMIT(5, "Hard Commit")
}

@Serializable
enum class SchoolGrade(val display: String, val numericScore: Int) {
    A_PLUS("A+", 12),
    A("A", 11),
    A_MINUS("A-", 10),
    B_PLUS("B+", 9),
    B("B", 8),
    B_MINUS("B-", 7),
    C_PLUS("C+", 6),
    C("C", 5),
    C_MINUS("C-", 4),
    D("D", 2),
    F("F", 0)
}

@Serializable
enum class NilRiskLevel(val label: String) {
    SAFE("Safe Valuation"),
    CAUTION("Caution (+5%..12%)"),
    FLOOR_INFLATION_ALERT("Floor Inflation Alert (>+12%)")
}

@Serializable
enum class FlipRiskLevel(val label: String) {
    NONE("Stable"),
    WATCH("Flip Watch"),
    HIGH_FLIP_ALERT("High Flip Risk!")
}

@Serializable
enum class RecruitActionRecommendation(val label: String) {
    SCOUT_AND_DM("Scout + DM Player"),
    SEND_THE_HOUSE("Send The House (50 Hrs)"),
    SOFT_SELL("Soft Sell (20 Hrs)"),
    HARD_SELL("Hard Sell (40 Hrs)"),
    SWAY_PITCH("Sway 3rd Motivator"),
    URGENT_VISIT_FLIP_DEFENSE("Flip Defense: Max Hours + Visit"),
    LOCKED_CONSERVE_HOURS("Hard Locked: Reallocate Hours")
}

@Serializable
enum class MaddenDevTrait(val label: String, val primeCeilingAge: Int) {
    NORMAL("Normal", 27),
    STAR("Star", 28),
    SUPERSTAR("Superstar", 30),
    X_FACTOR("Superstar X-Factor", 31)
}

@Serializable
enum class CapActionType(val label: String) {
    KEEP("Hold Contract"),
    EXTEND("Extend & Smooth"),
    RESTRUCTURE("Restructure Base -> Bonus"),
    TRADE("Trade Block"),
    PRE_JUNE1_CUT("Pre-June 1 Release"),
    POST_JUNE1_CUT("Post-June 1 Release")
}

@Serializable
enum class OcrScreenTarget(val label: String, val gameAffinity: GameTitle?) {
    RECRUIT_BOARD("CFB 27 Recruiting Board", GameTitle.CFB_27),
    PLAYER_STATS("Player / Team Stat Sheet", null),
    DEPTH_CHART("Team Depth Chart", null),
    BOX_SCORE("Live Box Score / Drive Stats", null),
    CAP_TABLE("Madden 27 Salary Cap Table", GameTitle.MADDEN_27)
}

@Serializable
enum class WindVectorAxis(val label: String) {
    HEAD_OR_TAIL("Head / Tail"),
    CROSSWIND("Crosswind")
}

@Serializable
enum class AcceleratedClockRunoff(val remainingPlayClockSec: Int, val label: String) {
    OFF(40, "Accel Off"),
    SEC_20(20, "20s Left"),
    SEC_15(15, "15s Left"),
    SEC_10(10, "10s Left")
}

@Serializable
enum class AudibleSlot(val controllerTag: String, val shortPill: String) {
    SQUARE_X("Square / X", "□/X"),
    TRIANGLE_Y("Triangle / Y", "△/Y"),
    L1_LB("L1 / LB", "L1/LB"),
    R1_RB("R1 / RB", "R1/RB")
}

@Serializable
enum class OpponentPersonnelGroup(val label: String) {
    PERS_11("11 Pers (1RB 1TE 3WR)"),
    PERS_12("12 Pers (1RB 2TE 2WR)"),
    PERS_21("21 Pers (2RB 1TE 2WR)"),
    EMPTY("Empty (0RB 5WR)"),
    FIVE_WIDE("5-Wide Spread")
}

@Serializable
enum class DefensivePressurePackage(val label: String) {
    FOUR_MAN_RUSH("4-Man Rush"),
    SIM_CREEPER("Sim Creeper"),
    NICKEL_BLITZ("Nickel Blitz"),
    COVER_0_FIRE("Cover 0 Fire")
}

@Serializable
enum class OpponentThreatTell(val label: String) {
    NONE("Balanced"),
    RPO_READ("RPO Glance/Bubble"),
    QB_SCRAMBLE("QB Scramble"),
    CORNER_FLOOD("Corner / Flood")
}

