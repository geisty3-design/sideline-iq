package com.sidelineiq.app.feature.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.DynastyNavTab
import com.sidelineiq.app.core.designsystem.DynastySectionHeader
import com.sidelineiq.app.core.designsystem.DynastySegmentedPills
import com.sidelineiq.app.core.designsystem.LocalSportsPalette
import com.sidelineiq.app.core.designsystem.SportsCard
import com.sidelineiq.app.core.designsystem.SportsTextField
import com.sidelineiq.app.core.designsystem.TeamCrestBadge
import com.sidelineiq.app.core.media.SidelineMediaStore
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SportsTeamPreset
import com.sidelineiq.app.core.model.TeamCatalog
import com.sidelineiq.app.data.local.entity.GamingCampaignEntity
import com.sidelineiq.app.feature.career.CareerVaultUiState
import com.sidelineiq.app.feature.cfb27.CfbDynastyUiState
import com.sidelineiq.app.feature.gameday.GameDayUiState
import com.sidelineiq.app.feature.madden27.MaddenFranchiseUiState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.sidelineiq.app.core.media.EditorialAthletePortrait
import com.sidelineiq.app.core.media.EditorialHighlightPhotoStrip
import com.sidelineiq.app.core.media.MediaPhotoKind

/**
 * Tab 1 — Apple Sports / ESPN / Sleeper Dynasty & Franchise Hub.
 * Clean team-colored hero banner with optional 16:9 stadium photography, zero '--' placeholder boxes,
 * instant opponent-colored matchup card, unified season stat leaders with athlete portraits, and recent game recaps.
 */
@Composable
fun DashboardHomeScreen(
    contentPadding: PaddingValues,
    activeGame: GameTitle,
    teamPreset: SportsTeamPreset,
    gameDayState: GameDayUiState,
    cfbState: CfbDynastyUiState,
    maddenState: MaddenFranchiseUiState,
    careerState: CareerVaultUiState,
    onOpenTeamPicker: () -> Unit,
    onSaveTeamLogo: (String) -> Unit,
    onSaveStadiumBanner: (String) -> Unit,
    onAdvanceWeekOrEditSeason: (Int, Int) -> Unit,
    onQuickLogGameScore: (String, Int, Int, String, List<String>) -> Unit,
    onOpenLiveCoach: () -> Unit,
    onNavigateToTab: (DynastyNavTab) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalSportsPalette.current
    val program = gameDayState.program
    val hasTeam = program != null && program.teamName.isNotBlank() && !program.teamName.equals("My Team", ignoreCase = true)

    var showLogScoreSheet by rememberSaveable { mutableStateOf(false) }
    var showEditSeasonSheet by rememberSaveable { mutableStateOf(false) }

    val quickCrestPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(
                    context = context,
                    sourceUri = uri,
                    prefix = "team_logo",
                    kind = MediaPhotoKind.PORTRAIT_OR_CREST
                )?.let { path ->
                    onSaveTeamLogo(path)
                }
            }
        }
    }

    val stadiumBannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(
                    context = context,
                    sourceUri = uri,
                    prefix = "stadium_banner",
                    kind = MediaPhotoKind.WIDE_BANNER_OR_HIGHLIGHT
                )?.let { path ->
                    onSaveStadiumBanner(path)
                }
            }
        }
    }

    val stadiumBannerPath = program?.stadiumBannerPath.orEmpty()
    val wordmarkPath = program?.wordmarkBannerPath.orEmpty()
    val stadiumBitmapState = androidx.compose.runtime.produceState<ImageBitmap?>(
        initialValue = null,
        key1 = stadiumBannerPath
    ) {
        value = if (stadiumBannerPath.isNotBlank()) {
            SidelineMediaStore.loadSavedImageBitmap(stadiumBannerPath)
        } else null
    }
    val wordmarkBitmapState = androidx.compose.runtime.produceState<ImageBitmap?>(
        initialValue = null,
        key1 = wordmarkPath
    ) {
        value = if (wordmarkPath.isNotBlank()) {
            SidelineMediaStore.loadSavedImageBitmap(wordmarkPath, preferFullColorOrAlpha = true)
        } else null
    }

    val archivedGames = gameDayState.archivedScheduleGames
    val wins = archivedGames.count { it.myScore > it.oppScore }
    val losses = archivedGames.count { it.myScore < it.oppScore }
    val ties = archivedGames.count { it.myScore == it.oppScore }
    val recordLabel = if (ties > 0) "$wins-$losses-$ties" else "$wins-$losses"

    // Match linked campaign for coach name & championships
    val activeCampaign = careerState.campaigns.firstOrNull {
        it.linkedSidelineGameName == activeGame.name &&
            (program == null || it.teamOrCharacterName.equals(program.teamName, ignoreCase = true))
    } ?: careerState.campaigns.firstOrNull { it.linkedSidelineGameName == activeGame.name }

    val titlesWon = careerState.seasonRecords.count {
        it.wonChampionship && (activeCampaign == null || it.campaignId == activeCampaign.id)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!hasTeam) {
            // ==================== CLEAN WELCOME ONBOARDING (ZERO '--' BOXES!) ====================
            WelcomeTeamOnboardingCard(
                activeGame = activeGame,
                savedCampaignCount = careerState.campaigns.size,
                onOpenTeamPicker = onOpenTeamPicker,
                onOpenCareerGames = { onNavigateToTab(DynastyNavTab.VAULT) }
            )
        } else {
            // ==================== 1. APPLE SPORTS REAL TEAM-COLORED + STADIUM PHOTO HERO BANNER ====================
            val basePrimary = Color(teamPreset.primaryHex)
            val darkStop = Color(
                red = (basePrimary.red * 0.56f).coerceIn(0f, 1f),
                green = (basePrimary.green * 0.56f).coerceIn(0f, 1f),
                blue = (basePrimary.blue * 0.58f).coerceIn(0f, 1f),
                alpha = 1f
            )
            val stadiumBmp = stadiumBitmapState.value
            val heroOnColor = if (stadiumBmp == null && basePrimary.luminance() > 0.65f) {
                Color(0xFF0F172A)
            } else {
                Color.White
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(basePrimary, darkStop)))
            ) {
                if (stadiumBmp != null) {
                    Image(
                        bitmap = stadiumBmp,
                        contentDescription = "${teamPreset.fullDisplayName} Stadium",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    // Editorial team-tinted scrim keeping headlines crystal-clear in Light & Dark modes
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        basePrimary.copy(alpha = 0.64f),
                                        Color(0xFF0B0F17).copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.clickable {
                                quickCrestPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            TeamCrestBadge(
                                teamPreset = teamPreset,
                                logoPath = program?.teamLogoPath.orEmpty(),
                                size = 60.dp
                            )
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val confLabel = program?.conferenceOrDivision?.ifBlank { teamPreset.conferenceOrDivision }
                                .orEmpty()
                            Text(
                                text = listOfNotNull(
                                    activeGame.shortLabel,
                                    confLabel.takeIf { it.isNotBlank() },
                                    "${program?.seasonYear ?: 2027} • Week ${program?.weekNumber ?: 1}"
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                color = heroOnColor.copy(alpha = 0.84f)
                            )
                            wordmarkBitmapState.value?.let { wm ->
                                Image(
                                    bitmap = wm,
                                    contentDescription = "${teamPreset.name} Wordmark",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .height(22.dp)
                                        .padding(vertical = 1.dp)
                                )
                            }
                            Text(
                                text = teamPreset.fullDisplayName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = heroOnColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val coachLine = buildString {
                                if (!activeCampaign?.coachOrHandleName.isNullOrBlank()) {
                                    append("${activeCampaign?.coachOrHandleName} • ")
                                }
                                append("Record $recordLabel")
                                if (titlesWon > 0) append(" • $titlesWon 🏆")
                            }
                            Text(
                                text = coachLine,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = heroOnColor.copy(alpha = 0.92f)
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = { showEditSeasonSheet = true },
                                shape = RoundedCornerShape(10.dp),
                                color = heroOnColor.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Season",
                                        tint = heroOnColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Edit",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = heroOnColor
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    stadiumBannerPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = heroOnColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (stadiumBmp != null) "Photo" else "+ Stadium",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = heroOnColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Dynamic Team Snapshot Pills (ONLY clean real figures — ZERO '--' placeholders!)
                    val rosterCount = if (activeGame == GameTitle.MADDEN_27) {
                        maddenState.contracts.size
                    } else {
                        maxOf(cfbState.nilValuations.size, careerState.playerStats.size)
                    }
                    val avgOvrOrStars: String? = if (activeGame == GameTitle.MADDEN_27) {
                        maddenState.contracts.takeIf { it.isNotEmpty() }?.let {
                            "${it.map { c -> c.overallRating }.average().roundToInt()} OVR"
                        }
                    } else {
                        val commits = cfbState.recruits.count {
                            it.stage == RecruitStage.VERBAL_COMMIT || it.stage == RecruitStage.HARD_COMMIT
                        }
                        if (commits > 0) "$commits Commits" else null
                    }
                    val thirdPill: String = if (activeGame == GameTitle.MADDEN_27) {
                        if (maddenState.baseCapSpaceMillions > 0.0 || maddenState.contracts.isNotEmpty()) {
                            "\$${String.format(Locale.US, "%.1f", maddenState.effectiveCapSpaceMillions)}M Cap"
                        } else {
                            "${maddenState.draftProspects.size} Draft Targets"
                        }
                    } else {
                        "${cfbState.recruits.size} Targets"
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroGlassChip(label = "Season", value = recordLabel, textColor = heroOnColor, modifier = Modifier.weight(1f))
                        HeroGlassChip(label = "Roster", value = "$rosterCount Players", textColor = heroOnColor, modifier = Modifier.weight(1f))
                        HeroGlassChip(
                            label = if (activeGame == GameTitle.MADDEN_27) "Front Office" else "Recruiting",
                            value = avgOvrOrStars ?: thirdPill,
                            textColor = heroOnColor,
                            modifier = Modifier.weight(1.15f)
                        )
                    }
                }
            }

            // ==================== 2. CURRENT WEEK MATCHUP CARD ====================
            val liveSession = gameDayState.session?.takeIf { !it.isArchivedCompletedGame }
            SportsCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Week ${program?.weekNumber ?: 1} Matchup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        if (liveSession != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.winGreen.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "LIVE • Q${liveSession.quarter}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.winGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (liveSession != null) {
                        val oppPreset = TeamCatalog.resolveTeam(liveSession.opponentName, activeGame)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                TeamCrestBadge(teamPreset = teamPreset, logoPath = program?.teamLogoPath.orEmpty(), size = 38.dp)
                                Text(
                                    text = teamPreset.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${liveSession.myScore} – ${liveSession.oppScore}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = liveSession.opponentName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TeamCrestBadge(teamPreset = oppPreset, size = 38.dp)
                            }
                        }
                    } else {
                        Text(
                            text = "Finished your Week ${program?.weekNumber ?: 1} game? Log the final score in seconds to update your schedule and season record.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showLogScoreSheet = true },
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.teamAccent,
                                contentColor = palette.onTeamAccent
                            )
                        ) {
                            Text("Log Game Score", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenLiveCoach,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.hairline)
                        ) {
                            Text(
                                text = if (liveSession != null) "Resume Coach" else "Sideline Coach",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // ==================== 3. SEASON STAT LEADERS ====================
        val realPlayerStats = careerState.playerStats.filter { !it.position.equals("TEAM", ignoreCase = true) }
        val topPasser = realPlayerStats.filter { it.passYards > 0 }.maxByOrNull { it.passYards }
        val topRusher = realPlayerStats.filter { it.rushYards > 0 }.maxByOrNull { it.rushYards }
        val topReceiver = realPlayerStats.filter { it.receivingYards > 0 }.maxByOrNull { it.receivingYards }
        val topDefender = realPlayerStats.filter { it.totalTackles > 0 || it.sacksTenths > 0 || it.defensiveInterceptions > 0 }
            .maxByOrNull { it.totalTackles * 2 + it.sacksTenths + it.defensiveInterceptions * 10 }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DynastySectionHeader(
                title = "Team Leaders",
                trailingText = "Open Roster",
                onTrailingClick = { onNavigateToTab(DynastyNavTab.ROSTER) }
            )
            SportsCard {
                if (topPasser == null && topRusher == null && topReceiver == null && topDefender == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToTab(DynastyNavTab.ROSTER) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Build Your Roster & Player Stats",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Add your QB, skill players, and defenders in one unified Roster card view.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = palette.textSecondary
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        topPasser?.let { p ->
                            LeaderStatRow(
                                category = "PASSING",
                                playerName = p.playerName,
                                position = p.position,
                                photoPath = p.photoPath,
                                primaryStat = "${p.passYards} YDS",
                                secondaryStat = "${p.passTouchdowns} TD • ${p.interceptionsThrown} INT"
                            )
                        }
                        topRusher?.let { p ->
                            LeaderStatRow(
                                category = "RUSHING",
                                playerName = p.playerName,
                                position = p.position,
                                photoPath = p.photoPath,
                                primaryStat = "${p.rushYards} YDS",
                                secondaryStat = "${p.rushTouchdowns} TD • ${p.rushAttempts} CAR"
                            )
                        }
                        topReceiver?.let { p ->
                            LeaderStatRow(
                                category = "RECEIVING",
                                playerName = p.playerName,
                                position = p.position,
                                photoPath = p.photoPath,
                                primaryStat = "${p.receivingYards} YDS",
                                secondaryStat = "${p.receptions} REC • ${p.receivingTouchdowns} TD"
                            )
                        }
                        topDefender?.let { p ->
                            val sacksFmt = String.format(Locale.US, "%.1f", p.sacksTenths / 10.0)
                            LeaderStatRow(
                                category = "DEFENSE",
                                playerName = p.playerName,
                                position = p.position,
                                photoPath = p.photoPath,
                                primaryStat = "${p.totalTackles} TKL",
                                secondaryStat = "$sacksFmt SK • ${p.defensiveInterceptions} INT"
                            )
                        }
                    }
                }
            }
        }

        // ==================== 4. RECENT SCHEDULE RESULTS ====================
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DynastySectionHeader(
                title = "Season Schedule",
                trailingText = if (archivedGames.isNotEmpty()) "All ${archivedGames.size} Games" else "View Schedule",
                onTrailingClick = { onNavigateToTab(DynastyNavTab.GAMES) }
            )
            SportsCard {
                if (archivedGames.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLogScoreSheet = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "No Games Logged Yet This Season",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Tap here to log your first score — opponents automatically show their real school/NFL colors.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = palette.teamAccent)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        archivedGames.take(4).forEachIndexed { index, g ->
                            if (index > 0) {
                                HorizontalDivider(thickness = 1.dp, color = palette.hairline)
                            }
                            val opp = TeamCatalog.resolveTeam(g.opponentName, activeGame)
                            val highlightCount = SidelineMediaStore.decodePhotoPathList(g.highlightPhotoPaths).size
                            val won = g.myScore > g.oppScore
                            val lost = g.myScore < g.oppScore
                            val badgeColor = when {
                                won -> palette.winGreen
                                lost -> palette.lossRed
                                else -> palette.goldStar
                            }
                            val wl = when {
                                won -> "W"
                                lost -> "L"
                                else -> "T"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToTab(DynastyNavTab.GAMES) },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "WK ${g.sessionWeekNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textSecondary,
                                        modifier = Modifier.width(42.dp)
                                    )
                                    TeamCrestBadge(teamPreset = opp, size = 32.dp)
                                    Column {
                                        Text(
                                            text = g.opponentName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (highlightCount > 0) {
                                            Text(
                                                text = "$highlightCount highlight ${if (highlightCount == 1) "photo" else "photos"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.teamAccent
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeColor.copy(alpha = 0.13f)
                                ) {
                                    Text(
                                        text = "$wl ${g.myScore}–${g.oppScore}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==================== 5. QUICK LINKS TO RECRUITING / DRAFT & TROPHY ROOM ====================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SportsCard(
                modifier = Modifier.weight(1f),
                onClick = { onNavigateToTab(DynastyNavTab.SCOUTING) }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (activeGame == GameTitle.CFB_27) "Recruiting Board" else "Draft & Trades",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (activeGame == GameTitle.CFB_27) {
                            "${cfbState.recruits.size} prospects tracked"
                        } else {
                            "${maddenState.draftProspects.size} prospects • Trade calc"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            SportsCard(
                modifier = Modifier.weight(1f),
                onClick = { onNavigateToTab(DynastyNavTab.VAULT) }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = palette.goldStar,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Career & Games",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                    }
                    Text(
                        text = "${careerState.seasonRecords.size} seasons • ${careerState.campaigns.size} saves",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }

    if (showLogScoreSheet) {
        HomeQuickScoreSheet(
            activeGame = activeGame,
            myTeamPreset = teamPreset,
            currentConference = program?.conferenceOrDivision?.ifBlank { teamPreset.conferenceOrDivision }.orEmpty(),
            weekNumber = program?.weekNumber ?: 1,
            defaultOpponent = gameDayState.session?.takeIf { !it.isArchivedCompletedGame }?.opponentName.orEmpty(),
            onDismiss = { showLogScoreSheet = false },
            onSave = { opp, myPts, oppPts, note, photos ->
                onQuickLogGameScore(opp, myPts, oppPts, note, photos)
                showLogScoreSheet = false
            }
        )
    }

    if (showEditSeasonSheet && program != null) {
        EditSeasonYearWeekSheet(
            teamName = teamPreset.fullDisplayName,
            currentYear = program.seasonYear,
            currentWeek = program.weekNumber,
            hasStadiumPhoto = program.stadiumBannerPath.isNotBlank(),
            onClearStadiumPhoto = {
                onSaveStadiumBanner("")
            },
            onSwitchOrChangeTeam = {
                showEditSeasonSheet = false
                onOpenTeamPicker()
            },
            onDismiss = { showEditSeasonSheet = false },
            onSave = { yr, wk ->
                onAdvanceWeekOrEditSeason(yr, wk)
                showEditSeasonSheet = false
            }
        )
    }
}

@Composable
private fun WelcomeTeamOnboardingCard(
    activeGame: GameTitle,
    savedCampaignCount: Int,
    onOpenTeamPicker: () -> Unit,
    onOpenCareerGames: () -> Unit
) {
    val palette = LocalSportsPalette.current
    val featuredTeams = remember(activeGame) {
        if (activeGame == GameTitle.CFB_27) {
            listOf("Delaware", "Ohio State", "Georgia", "Oregon", "Texas", "Notre Dame")
        } else {
            listOf("Philadelphia", "Kansas City", "Detroit", "Baltimore", "Buffalo", "San Francisco")
        }.map { TeamCatalog.resolveTeam(it, activeGame) }
    }

    SportsCard(contentPadding = 22.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "WELCOME TO SIDELINE IQ",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.teamAccent
                )
                Text(
                    text = "Pick Your School or NFL Franchise",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Text(
                    text = "Choose from all 138 FBS (+4 FCS) college programs and all 32 NFL franchises — or create a custom TeamBuilder school — to theme the app in your real team colors.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                featuredTeams.forEach { preset ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenTeamPicker() }
                            .padding(4.dp)
                    ) {
                        TeamCrestBadge(teamPreset = preset, size = 46.dp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = preset.abbr,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            Button(
                onClick = onOpenTeamPicker,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.teamAccent,
                    contentColor = palette.onTeamAccent
                )
            ) {
                Text("Choose My Team & Start Save", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            if (savedCampaignCount > 0) {
                TextButton(
                    onClick = onOpenCareerGames,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Or open your $savedCampaignCount saved games in Career ->", color = palette.teamAccent)
                }
            }
        }
    }
}

@Composable
private fun HeroGlassChip(
    label: String,
    value: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(textColor.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = 0.78f),
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LeaderStatRow(
    category: String,
    playerName: String,
    position: String,
    photoPath: String,
    primaryStat: String,
    secondaryStat: String
) {
    val palette = LocalSportsPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EditorialAthletePortrait(
            photoPath = photoPath,
            fallbackBadgeText = position,
            size = 42.dp,
            cornerRadius = 12.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.teamAccent
            )
            Text(
                text = "$playerName ($position)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = primaryStat,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary
            )
            Text(
                text = secondaryStat,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}

/**
 * Shared Top-Bar Save Switcher, Full 136+ FBS / 32-NFL Team Picker & [W015.4] Custom TeamBuilder Brand Studio.
 */
@Composable
fun TeamAndSavePickerSheet(
    activeGame: GameTitle,
    savedCampaigns: List<GamingCampaignEntity>,
    onDismiss: () -> Unit,
    onActivateExistingSave: (GamingCampaignEntity) -> Unit,
    onSelectTeamAndLaunchSave: (
        gameTitle: GameTitle,
        teamName: String,
        conferenceOrDiv: String,
        coachName: String,
        seasonYear: Int,
        customColorHex: Long,
        customSecondaryHex: Long,
        teamLogoPath: String?,
        wordmarkBannerPath: String?,
        stadiumBannerPath: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalSportsPalette.current
    var selectedGameIdx by rememberSaveable {
        mutableIntStateOf(if (activeGame == GameTitle.MADDEN_27) 1 else 0)
    }
    val chosenGame = if (selectedGameIdx == 1) GameTitle.MADDEN_27 else GameTitle.CFB_27

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedConf by rememberSaveable(selectedGameIdx) { mutableStateOf("All") }
    var isCustomBuilder by rememberSaveable { mutableStateOf(false) }

    var customTeamName by rememberSaveable { mutableStateOf("") }
    var customConference by rememberSaveable { mutableStateOf("") }
    var customSwatchHex by rememberSaveable { mutableLongStateOf(TeamCatalog.CUSTOM_COLOR_SWATCHES.first().second) }
    var customSecondaryHex by rememberSaveable { mutableLongStateOf(0xFFF8FAFCL) }
    var customPrimaryHexInput by rememberSaveable {
        mutableStateOf(TeamCatalog.formatHexRgb(TeamCatalog.CUSTOM_COLOR_SWATCHES.first().second))
    }
    var customSecondaryHexInput by rememberSaveable { mutableStateOf("#F8FAFC") }
    var customCrestPath by rememberSaveable { mutableStateOf("") }
    var customWordmarkPath by rememberSaveable { mutableStateOf("") }
    var customStadiumPath by rememberSaveable { mutableStateOf("") }

    var coachName by rememberSaveable { mutableStateOf("") }
    var yearInput by rememberSaveable { mutableStateOf("2027") }
    var stagedPreset by remember(selectedGameIdx) { mutableStateOf<SportsTeamPreset?>(null) }

    val customCrestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(
                    context = context,
                    sourceUri = uri,
                    prefix = "crest_teambuilder",
                    kind = MediaPhotoKind.PORTRAIT_OR_CREST
                )?.let { customCrestPath = it }
            }
        }
    }

    val customWordmarkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(
                    context = context,
                    sourceUri = uri,
                    prefix = "wordmark_teambuilder",
                    kind = MediaPhotoKind.PORTRAIT_OR_CREST
                )?.let { customWordmarkPath = it }
            }
        }
    }

    val customStadiumLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(
                    context = context,
                    sourceUri = uri,
                    prefix = "stadium_teambuilder",
                    kind = MediaPhotoKind.WIDE_BANNER_OR_HIGHLIGHT
                )?.let { customStadiumPath = it }
            }
        }
    }

    val dynastySaves = savedCampaigns.filter { it.linkedSidelineGameName.isNotBlank() }

    val conferences = if (chosenGame == GameTitle.MADDEN_27) {
        TeamCatalog.NFL_CONFERENCES
    } else {
        TeamCatalog.CFB_CONFERENCES
    }

    val filteredTeams = remember(chosenGame, selectedConf, searchQuery) {
        TeamCatalog.teamsForGame(chosenGame).filter { preset ->
            val confMatches = selectedConf == "All" ||
                preset.conferenceOrDivision.equals(selectedConf, ignoreCase = true)
            val queryMatches = searchQuery.isBlank() ||
                preset.name.contains(searchQuery, ignoreCase = true) ||
                preset.mascot.contains(searchQuery, ignoreCase = true) ||
                preset.abbr.contains(searchQuery, ignoreCase = true)
            confMatches && queryMatches
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dynasties & Team Picker",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                TextButton(onClick = onDismiss) {
                    Text("Close", color = palette.textSecondary)
                }
            }

            // Active Saves Switcher Strip (when user has multiple Dynasties / Franchises!)
            if (dynastySaves.isNotEmpty()) {
                Text(
                    text = "Your Saved Dynasties & Franchises",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dynastySaves.forEach { camp ->
                        val gTitle = if (camp.linkedSidelineGameName == GameTitle.MADDEN_27.name) {
                            GameTitle.MADDEN_27
                        } else {
                            GameTitle.CFB_27
                        }
                        val p = TeamCatalog.resolveTeam(camp.teamOrCharacterName, gTitle)
                        Surface(
                            onClick = {
                                onActivateExistingSave(camp)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceMuted,
                            border = BorderStroke(1.dp, palette.hairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TeamCrestBadge(teamPreset = p, size = 30.dp)
                                Column {
                                    Text(
                                        text = camp.teamOrCharacterName.ifBlank { camp.campaignTitle },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "${camp.currentSeasonYear} • ${gTitle.shortLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = palette.hairline)
            }

            DynastySegmentedPills(
                options = listOf("College Football 27", "Madden NFL 27"),
                selectedIndex = selectedGameIdx,
                onSelect = {
                    selectedGameIdx = it
                    isCustomBuilder = false
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SportsTextField(
                    value = coachName,
                    onValueChange = { coachName = it },
                    label = "Coach Name (Optional)",
                    modifier = Modifier.weight(1.3f)
                )
                SportsTextField(
                    value = yearInput,
                    onValueChange = { yearInput = it },
                    label = "Year",
                    isNumeric = true,
                    modifier = Modifier.weight(0.7f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isCustomBuilder) "Custom TeamBuilder Brand Studio" else "Select Real Team (${filteredTeams.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                TextButton(onClick = { isCustomBuilder = !isCustomBuilder }) {
                    Text(
                        text = if (isCustomBuilder) "Pick Real School/NFL Team" else "+ Custom TeamBuilder",
                        color = palette.teamAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (isCustomBuilder) {
                val previewPreset = remember(customTeamName, customConference, chosenGame, customSwatchHex, customSecondaryHex) {
                    TeamCatalog.resolveTeam(
                        rawName = customTeamName.ifBlank { "Custom Team" },
                        preferredGame = chosenGame,
                        customColorOverrideHex = customSwatchHex,
                        customSecondaryOverrideHex = customSecondaryHex
                    ).copy(conferenceOrDivision = customConference.trim())
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Live TeamBuilder Brand Preview Card
                    val prevBg = Color(customSwatchHex)
                    val prevOn = if (prevBg.luminance() > 0.62f) Color(0xFF0F172A) else Color.White
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        prevBg,
                                        Color(
                                            red = (prevBg.red * 0.62f).coerceIn(0f, 1f),
                                            green = (prevBg.green * 0.62f).coerceIn(0f, 1f),
                                            blue = (prevBg.blue * 0.62f).coerceIn(0f, 1f),
                                            alpha = 1f
                                        )
                                    )
                                )
                            )
                            .border(1.5.dp, Color(customSecondaryHex).copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeamCrestBadge(teamPreset = previewPreset, logoPath = customCrestPath, size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = customTeamName.ifBlank { "Your TeamBuilder School" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = prevOn,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOfNotNull(
                                    chosenGame.shortLabel,
                                    customConference.takeIf { it.isNotBlank() },
                                    if (customStadiumPath.isNotBlank()) "Stadium Photo Ready" else null
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = prevOn.copy(alpha = 0.85f)
                            )
                        }
                    }

                    SportsTextField(
                        value = customTeamName,
                        onValueChange = { customTeamName = it },
                        label = "School or Franchise Name"
                    )
                    SportsTextField(
                        value = customConference,
                        onValueChange = { customConference = it },
                        label = "Conference or Division (e.g. SEC, Big Ten, AFC West)"
                    )

                    // Brand Asset Uploads: Crest Logo, Wordmark, Stadium Hero Photo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                customCrestLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.hairline),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (customCrestPath.isNotBlank()) "✓ Crest" else "+ Crest",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (customCrestPath.isNotBlank()) palette.winGreen else palette.textPrimary
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                customWordmarkLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.hairline),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (customWordmarkPath.isNotBlank()) "✓ Wordmark" else "+ Wordmark",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (customWordmarkPath.isNotBlank()) palette.winGreen else palette.textPrimary
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                customStadiumLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.hairline),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (customStadiumPath.isNotBlank()) "✓ Stadium" else "+ Stadium",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (customStadiumPath.isNotBlank()) palette.winGreen else palette.textPrimary
                            )
                        }
                    }

                    // Primary + Secondary Hex Inputs & Swatches
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SportsTextField(
                            value = customPrimaryHexInput,
                            onValueChange = { raw ->
                                customPrimaryHexInput = raw
                                TeamCatalog.parseHexColorOrNull(raw)?.let { customSwatchHex = it }
                            },
                            label = "Primary #RRGGBB",
                            modifier = Modifier.weight(1f)
                        )
                        SportsTextField(
                            value = customSecondaryHexInput,
                            onValueChange = { raw ->
                                customSecondaryHexInput = raw
                                TeamCatalog.parseHexColorOrNull(raw)?.let { customSecondaryHex = it }
                            },
                            label = "Secondary #RRGGBB",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Primary Color Swatches", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TeamCatalog.CUSTOM_COLOR_SWATCHES.forEach { (_, hex) ->
                            val picked = customSwatchHex == hex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (picked) 2.5.dp else 1.dp,
                                        color = if (picked) palette.textPrimary else palette.hairline,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        customSwatchHex = hex
                                        customPrimaryHexInput = TeamCatalog.formatHexRgb(hex)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (picked) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text("Secondary Trim Swatches", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    val secondaryChoices = remember {
                        listOf(0xFFF8FAFCL to "White", 0xFFC5B783L to "Vegas Gold", 0xFFF59E0BL to "Amber Gold", 0xFF94A3B8L to "Silver", 0xFF111111L to "Onyx") +
                            TeamCatalog.CUSTOM_COLOR_SWATCHES.map { it.second to it.first }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        secondaryChoices.forEach { (hex, _) ->
                            val picked = customSecondaryHex == hex
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (picked) 2.5.dp else 1.dp,
                                        color = if (picked) palette.teamAccent else palette.hairline,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        customSecondaryHex = hex
                                        customSecondaryHexInput = TeamCatalog.formatHexRgb(hex)
                                    }
                            )
                        }
                    }

                    val launchBtnColor = Color(customSwatchHex)
                    val launchOnBtn = if (launchBtnColor.luminance() > 0.62f) Color(0xFF0F172A) else Color.White
                    Button(
                        onClick = {
                            if (customTeamName.isNotBlank()) {
                                onSelectTeamAndLaunchSave(
                                    chosenGame,
                                    customTeamName.trim(),
                                    customConference.trim(),
                                    coachName.trim(),
                                    yearInput.toIntOrNull() ?: 2027,
                                    customSwatchHex,
                                    customSecondaryHex,
                                    customCrestPath.ifBlank { null },
                                    customWordmarkPath.ifBlank { null },
                                    customStadiumPath.ifBlank { null }
                                )
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = launchBtnColor,
                            contentColor = launchOnBtn
                        )
                    ) {
                        Text("Launch Custom TeamBuilder Save", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                SportsTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Search school, city, mascot, or abbreviation..."
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    conferences.forEach { conf ->
                        FilterChip(
                            selected = selectedConf == conf,
                            onClick = { selectedConf = conf },
                            label = { Text(conf) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.teamAccent.copy(alpha = 0.15f),
                                selectedLabelColor = palette.teamAccent
                            )
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredTeams, key = { "${it.gameTitle.name}_${it.abbr}_${it.name}" }) { preset ->
                        val isPicked = stagedPreset == preset
                        Surface(
                            onClick = {
                                stagedPreset = preset
                                onSelectTeamAndLaunchSave(
                                    chosenGame,
                                    preset.name,
                                    preset.conferenceOrDivision,
                                    coachName.trim(),
                                    yearInput.toIntOrNull() ?: 2027,
                                    0L,
                                    0L,
                                    null,
                                    null,
                                    null
                                )
                                onDismiss()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isPicked) Color(preset.primaryHex).copy(alpha = 0.12f) else palette.surfaceMuted,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isPicked) Color(preset.primaryHex) else palette.hairline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    TeamCrestBadge(teamPreset = preset, size = 40.dp)
                                    Column {
                                        Text(
                                            text = preset.fullDisplayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = preset.conferenceOrDivision,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                                Text(
                                    text = "Select",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(preset.primaryHex)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun HomeQuickScoreSheet(
    activeGame: GameTitle,
    myTeamPreset: SportsTeamPreset,
    currentConference: String,
    weekNumber: Int,
    defaultOpponent: String,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, String, List<String>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalSportsPalette.current
    var opponent by rememberSaveable { mutableStateOf(defaultOpponent) }
    var myScore by rememberSaveable { mutableStateOf("") }
    var oppScore by rememberSaveable { mutableStateOf("") }
    var recapNote by rememberSaveable { mutableStateOf("") }
    var highlightPhotosEncoded by rememberSaveable { mutableStateOf("") }
    val highlightPhotos = remember(highlightPhotosEncoded) {
        SidelineMediaStore.decodePhotoPathList(highlightPhotosEncoded)
    }

    val multiHighlightLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = uris.mapNotNull { u ->
                    SidelineMediaStore.importPickerPhotoToInternalMedia(
                        context = context,
                        sourceUri = u,
                        prefix = "game_highlight",
                        kind = MediaPhotoKind.WIDE_BANNER_OR_HIGHLIGHT
                    )
                }
                highlightPhotosEncoded = SidelineMediaStore.encodePhotoPathList(highlightPhotos + imported)
            }
        }
    }

    val quickConferenceOpponents = remember(activeGame, currentConference, myTeamPreset.name) {
        val all = TeamCatalog.teamsForGame(activeGame).filter { !it.name.equals(myTeamPreset.name, ignoreCase = true) }
        val sameConf = all.filter { it.conferenceOrDivision.equals(currentConference, ignoreCase = true) }
        (sameConf + all).distinctBy { it.name }.take(12)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Log Week $weekNumber Game",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            SportsTextField(
                value = opponent,
                onValueChange = { opponent = it },
                label = "Opponent Team"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickConferenceOpponents.forEach { opp ->
                    FilterChip(
                        selected = opponent.equals(opp.name, ignoreCase = true),
                        onClick = { opponent = opp.name },
                        label = { Text(opp.name) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SportsTextField(
                    value = myScore,
                    onValueChange = { myScore = it },
                    label = "${myTeamPreset.name} Score",
                    isNumeric = true,
                    modifier = Modifier.weight(1f)
                )
                SportsTextField(
                    value = oppScore,
                    onValueChange = { oppScore = it },
                    label = "Opponent Score",
                    isNumeric = true,
                    modifier = Modifier.weight(1f)
                )
            }

            SportsTextField(
                value = recapNote,
                onValueChange = { recapNote = it },
                label = "Optional highlight note (e.g. OT thriller, 4 TD)"
            )

            EditorialHighlightPhotoStrip(
                photoPaths = highlightPhotos,
                onPhotoClick = { target ->
                    highlightPhotosEncoded = SidelineMediaStore.encodePhotoPathList(
                        highlightPhotos.filterNot { it == target }
                    )
                },
                onAddPhotoClick = {
                    multiHighlightLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )

            Button(
                onClick = {
                    onSave(
                        opponent.trim().ifBlank { "Opponent" },
                        myScore.toIntOrNull() ?: 0,
                        oppScore.toIntOrNull() ?: 0,
                        recapNote.trim(),
                        highlightPhotos
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.teamAccent,
                    contentColor = palette.onTeamAccent
                )
            ) {
                Text("Save Final Score & Advance Week", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun EditSeasonYearWeekSheet(
    teamName: String,
    currentYear: Int,
    currentWeek: Int,
    hasStadiumPhoto: Boolean,
    onClearStadiumPhoto: () -> Unit,
    onSwitchOrChangeTeam: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit
) {
    val palette = LocalSportsPalette.current
    var yearText by rememberSaveable { mutableStateOf(currentYear.toString()) }
    var weekText by rememberSaveable { mutableStateOf(currentWeek.toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = teamName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SportsTextField(
                    value = yearText,
                    onValueChange = { yearText = it },
                    label = "Season Year",
                    isNumeric = true,
                    modifier = Modifier.weight(1f)
                )
                SportsTextField(
                    value = weekText,
                    onValueChange = { weekText = it },
                    label = "Current Week",
                    isNumeric = true,
                    modifier = Modifier.weight(1f)
                )
            }
            if (hasStadiumPhoto) {
                TextButton(
                    onClick = {
                        onClearStadiumPhoto()
                        onDismiss()
                    }
                ) {
                    Text("Remove Stadium Banner Photo", color = palette.lossRed)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onSwitchOrChangeTeam,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.hairline)
                ) {
                    Text("Change Team", color = palette.textPrimary)
                }
                Button(
                    onClick = {
                        onSave(
                            yearText.toIntOrNull() ?: currentYear,
                            (weekText.toIntOrNull() ?: currentWeek).coerceIn(1, 25)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.teamAccent,
                        contentColor = palette.onTeamAccent
                    )
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
internal fun HeroMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalSportsPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceMuted)
            .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
