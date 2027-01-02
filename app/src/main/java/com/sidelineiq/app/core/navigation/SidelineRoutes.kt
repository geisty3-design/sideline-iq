package com.sidelineiq.app.core.navigation

import kotlinx.serialization.Serializable

/**
 * 5-Tab Modern Dynasty Dashboard Navigation Routes:
 * 1. DashboardHomeRoute — Team Overview, Next Matchup, Standings, Recent Recaps & Leaders
 * 2. TeamRosterRoute — Roster, Contracts/NIL, Visual Depth Chart & 3-Player Compare
 * 3. ScoutingHubRoute — CFB 27 Recruiting Board & Budget / Madden 27 Draft Board & Trade Calculator
 * 4. GamesAndCoachRoute — Season Schedule, Weekly Recaps, Live Game-Day Coach & Playbook
 * 5. CareerVaultRoute — All Dynasties & Gaming Saves, Player Stat Cards & Spreadsheets
 */
@Serializable
object DashboardHomeRoute

@Serializable
object TeamRosterRoute

@Serializable
object ScoutingHubRoute

@Serializable
object GamesAndCoachRoute

@Serializable
object CareerVaultRoute

// Legacy aliases retained for clean source compatibility
typealias GameDayRoute = GamesAndCoachRoute
typealias CfbDynastyHubRoute = ScoutingHubRoute
typealias MaddenFranchiseHubRoute = ScoutingHubRoute
