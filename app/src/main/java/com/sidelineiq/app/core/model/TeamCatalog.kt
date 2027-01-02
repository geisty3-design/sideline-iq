package com.sidelineiq.app.core.model

import androidx.compose.runtime.Immutable
import java.util.Locale

@Immutable
data class SportsTeamPreset(
    val name: String,
    val mascot: String,
    val abbr: String,
    val conferenceOrDivision: String,
    val gameTitle: GameTitle,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    val fullDisplayName: String
        get() = if (mascot.isBlank() || name.endsWith(mascot, ignoreCase = true)) name else "$name $mascot"
}

object TeamCatalog {

    val CUSTOM_COLOR_SWATCHES: List<Pair<String, Long>> = listOf(
        "Crimson" to 0xFF9E1B32L,
        "Scarlet" to 0xFFBB0000L,
        "Royal Blue" to 0xFF0051BAL,
        "Navy" to 0xFF0C2340L,
        "Forest Green" to 0xFF154733L,
        "Midnight Green" to 0xFF004C54L,
        "Burnt Orange" to 0xFFBF5700L,
        "Clemson Orange" to 0xFFF56600L,
        "Royal Purple" to 0xFF461D7CL,
        "Garnet" to 0xFF782F40L,
        "Gold" to 0xFFB38800L,
        "Obsidian" to 0xFF1F2937L
    )

    val CFB_CONFERENCES: List<String> = listOf(
        "All", "SEC", "Big Ten", "ACC", "Big 12", "Pac-12", "Mountain West", "AAC", "Sun Belt", "MAC / C-USA / Ind"
    )

    val NFL_CONFERENCES: List<String> = listOf(
        "All", "AFC East", "AFC North", "AFC South", "AFC West", "NFC East", "NFC North", "NFC South", "NFC West"
    )

    val CFB_TEAMS: List<SportsTeamPreset> = listOf(
        // SEC
        SportsTeamPreset("Alabama", "Crimson Tide", "ALA", "SEC", GameTitle.CFB_27, 0xFF9E1B32L, 0xFF828A8FL),
        SportsTeamPreset("Georgia", "Bulldogs", "UGA", "SEC", GameTitle.CFB_27, 0xFFBA0C2FL, 0xFF111111L),
        SportsTeamPreset("Texas", "Longhorns", "TEX", "SEC", GameTitle.CFB_27, 0xFFBF5700L, 0xFF333F48L),
        SportsTeamPreset("LSU", "Tigers", "LSU", "SEC", GameTitle.CFB_27, 0xFF461D7CL, 0xFFFDD023L),
        SportsTeamPreset("Tennessee", "Volunteers", "TENN", "SEC", GameTitle.CFB_27, 0xFFFF8200L, 0xFF58595BL),
        SportsTeamPreset("Ole Miss", "Rebels", "MISS", "SEC", GameTitle.CFB_27, 0xFF14213DL, 0xFFCE1126L),
        SportsTeamPreset("Texas A&M", "Aggies", "TAMU", "SEC", GameTitle.CFB_27, 0xFF500000L, 0xFF8F8F8FL),
        SportsTeamPreset("Oklahoma", "Sooners", "OU", "SEC", GameTitle.CFB_27, 0xFF841617L, 0xFFFDF9D8L),
        SportsTeamPreset("Florida", "Gators", "UF", "SEC", GameTitle.CFB_27, 0xFF0021A5L, 0xFFFA4616L),
        SportsTeamPreset("Auburn", "Tigers", "AUB", "SEC", GameTitle.CFB_27, 0xFF0C2340L, 0xFFE87722L),
        SportsTeamPreset("Missouri", "Tigers", "MIZ", "SEC", GameTitle.CFB_27, 0xFF111111L, 0xFFF1B82DL),
        SportsTeamPreset("South Carolina", "Gamecocks", "SCAR", "SEC", GameTitle.CFB_27, 0xFF73000AL, 0xFF111111L),
        SportsTeamPreset("Kentucky", "Wildcats", "UK", "SEC", GameTitle.CFB_27, 0xFF0033A0L, 0xFF94A3B8L),
        SportsTeamPreset("Arkansas", "Razorbacks", "ARK", "SEC", GameTitle.CFB_27, 0xFF9D2235L, 0xFF111111L),
        SportsTeamPreset("Mississippi State", "Bulldogs", "MSST", "SEC", GameTitle.CFB_27, 0xFF660000L, 0xFFCCCCCCL),
        SportsTeamPreset("Vanderbilt", "Commodores", "VAN", "SEC", GameTitle.CFB_27, 0xFF1F1F1FL, 0xFFCFAE70L),

        // Big Ten
        SportsTeamPreset("Ohio State", "Buckeyes", "OSU", "Big Ten", GameTitle.CFB_27, 0xFFBB0000L, 0xFF666666L),
        SportsTeamPreset("Oregon", "Ducks", "ORE", "Big Ten", GameTitle.CFB_27, 0xFF154733L, 0xFFFEE123L),
        SportsTeamPreset("Penn State", "Nittany Lions", "PSU", "Big Ten", GameTitle.CFB_27, 0xFF041E42L, 0xFF94A3B8L),
        SportsTeamPreset("Michigan", "Wolverines", "MICH", "Big Ten", GameTitle.CFB_27, 0xFF00274CL, 0xFFFFCB05L),
        SportsTeamPreset("USC", "Trojans", "USC", "Big Ten", GameTitle.CFB_27, 0xFF990000L, 0xFFFFCC00L),
        SportsTeamPreset("Iowa", "Hawkeyes", "IOWA", "Big Ten", GameTitle.CFB_27, 0xFF111111L, 0xFFFFCD00L),
        SportsTeamPreset("Washington", "Huskies", "UW", "Big Ten", GameTitle.CFB_27, 0xFF4B2E83L, 0xFFB7A57AL),
        SportsTeamPreset("Wisconsin", "Badgers", "WIS", "Big Ten", GameTitle.CFB_27, 0xFFC5050CL, 0xFF94A3B8L),
        SportsTeamPreset("Nebraska", "Cornhuskers", "NEB", "Big Ten", GameTitle.CFB_27, 0xFFE41C38L, 0xFF111111L),
        SportsTeamPreset("Michigan State", "Spartans", "MSU", "Big Ten", GameTitle.CFB_27, 0xFF18453BL, 0xFF94A3B8L),
        SportsTeamPreset("Indiana", "Hoosiers", "IND", "Big Ten", GameTitle.CFB_27, 0xFF990000L, 0xFFEDEBDEL),
        SportsTeamPreset("Illinois", "Fighting Illini", "ILL", "Big Ten", GameTitle.CFB_27, 0xFF13294BL, 0xFFE84A27L),
        SportsTeamPreset("UCLA", "Bruins", "UCLA", "Big Ten", GameTitle.CFB_27, 0xFF2D68C4L, 0xFFF2A900L),
        SportsTeamPreset("Minnesota", "Golden Gophers", "MINN", "Big Ten", GameTitle.CFB_27, 0xFF7A0019L, 0xFFFFCC33L),
        SportsTeamPreset("Maryland", "Terrapins", "MD", "Big Ten", GameTitle.CFB_27, 0xFFE03A3EL, 0xFFFFD520L),
        SportsTeamPreset("Rutgers", "Scarlet Knights", "RUTG", "Big Ten", GameTitle.CFB_27, 0xFFCC0033L, 0xFF5F6A72L),
        SportsTeamPreset("Northwestern", "Wildcats", "NW", "Big Ten", GameTitle.CFB_27, 0xFF4E2A84L, 0xFF94A3B8L),
        SportsTeamPreset("Purdue", "Boilermakers", "PUR", "Big Ten", GameTitle.CFB_27, 0xFF111111L, 0xFFCEB888L),

        // ACC
        SportsTeamPreset("Clemson", "Tigers", "CLEM", "ACC", GameTitle.CFB_27, 0xFFF56600L, 0xFF522D80L),
        SportsTeamPreset("Miami", "Hurricanes", "MIA", "ACC", GameTitle.CFB_27, 0xFF005030L, 0xFFF47321L),
        SportsTeamPreset("Florida State", "Seminoles", "FSU", "ACC", GameTitle.CFB_27, 0xFF782F40L, 0xFFCEB888L),
        SportsTeamPreset("Louisville", "Cardinals", "LOU", "ACC", GameTitle.CFB_27, 0xFFAD0000L, 0xFF111111L),
        SportsTeamPreset("North Carolina", "Tar Heels", "UNC", "ACC", GameTitle.CFB_27, 0xFF4B9CD3L, 0xFF13294BL),
        SportsTeamPreset("NC State", "Wolfpack", "NCST", "ACC", GameTitle.CFB_27, 0xFFCC0000L, 0xFF111111L),
        SportsTeamPreset("SMU", "Mustangs", "SMU", "ACC", GameTitle.CFB_27, 0xFF0033A0L, 0xFFCC0035L),
        SportsTeamPreset("Virginia Tech", "Hokies", "VT", "ACC", GameTitle.CFB_27, 0xFF630031L, 0xFFCF4420L),
        SportsTeamPreset("Pitt", "Panthers", "PITT", "ACC", GameTitle.CFB_27, 0xFF003594L, 0xFFFFB81CL),
        SportsTeamPreset("Georgia Tech", "Yellow Jackets", "GT", "ACC", GameTitle.CFB_27, 0xFFB3A369L, 0xFF003057L),
        SportsTeamPreset("Duke", "Blue Devils", "DUKE", "ACC", GameTitle.CFB_27, 0xFF003087L, 0xFF94A3B8L),
        SportsTeamPreset("Syracuse", "Orange", "SYR", "ACC", GameTitle.CFB_27, 0xFFF76900L, 0xFF000E54L),
        SportsTeamPreset("Cal", "Golden Bears", "CAL", "ACC", GameTitle.CFB_27, 0xFF003262L, 0xFFFDB515L),
        SportsTeamPreset("Stanford", "Cardinal", "STAN", "ACC", GameTitle.CFB_27, 0xFF8C1515L, 0xFF4D4F53L),
        SportsTeamPreset("Boston College", "Eagles", "BC", "ACC", GameTitle.CFB_27, 0xFF8B2232L, 0xFFB29D6CL),
        SportsTeamPreset("Virginia", "Cavaliers", "UVA", "ACC", GameTitle.CFB_27, 0xFF232D4BL, 0xFFF84C1EL),
        SportsTeamPreset("Wake Forest", "Demon Deacons", "WAKE", "ACC", GameTitle.CFB_27, 0xFF111111L, 0xFF9E7E38L),

        // Big 12
        SportsTeamPreset("Utah", "Utes", "UTAH", "Big 12", GameTitle.CFB_27, 0xFFCC0000L, 0xFF111111L),
        SportsTeamPreset("Kansas State", "Wildcats", "KSU", "Big 12", GameTitle.CFB_27, 0xFF512888L, 0xFFD1D5DBL),
        SportsTeamPreset("Iowa State", "Cyclones", "ISU", "Big 12", GameTitle.CFB_27, 0xFFC8102EL, 0xFFF1BE48L),
        SportsTeamPreset("Colorado", "Buffaloes", "COLO", "Big 12", GameTitle.CFB_27, 0xFF111111L, 0xFFCFB87CL),
        SportsTeamPreset("Arizona State", "Sun Devils", "ASU", "Big 12", GameTitle.CFB_27, 0xFF8C1D40L, 0xFFFFC627L),
        SportsTeamPreset("BYU", "Cougars", "BYU", "Big 12", GameTitle.CFB_27, 0xFF002E5DL, 0xFF94A3B8L),
        SportsTeamPreset("TCU", "Horned Frogs", "TCU", "Big 12", GameTitle.CFB_27, 0xFF4D1979L, 0xFFA3A9ACL),
        SportsTeamPreset("Baylor", "Bears", "BAY", "Big 12", GameTitle.CFB_27, 0xFF154734L, 0xFFFFB81CL),
        SportsTeamPreset("Texas Tech", "Red Raiders", "TTU", "Big 12", GameTitle.CFB_27, 0xFFCC0000L, 0xFF111111L),
        SportsTeamPreset("Oklahoma State", "Cowboys", "OKST", "Big 12", GameTitle.CFB_27, 0xFFFF7300L, 0xFF111111L),
        SportsTeamPreset("West Virginia", "Mountaineers", "WVU", "Big 12", GameTitle.CFB_27, 0xFF002855L, 0xFFEAAA00L),
        SportsTeamPreset("Kansas", "Jayhawks", "KU", "Big 12", GameTitle.CFB_27, 0xFF0051BAL, 0xFFE8000DL),
        SportsTeamPreset("Arizona", "Wildcats", "ARIZ", "Big 12", GameTitle.CFB_27, 0xFFCC0033L, 0xFF003366L),
        SportsTeamPreset("UCF", "Knights", "UCF", "Big 12", GameTitle.CFB_27, 0xFF111111L, 0xFFBA9B37L),
        SportsTeamPreset("Cincinnati", "Bearcats", "CIN", "Big 12", GameTitle.CFB_27, 0xFFE00122L, 0xFF111111L),
        SportsTeamPreset("Houston", "Cougars", "HOU", "Big 12", GameTitle.CFB_27, 0xFFC8102EL, 0xFF94A3B8L),

        // Pac-12, Mountain West, AAC, Sun Belt & Independents
        SportsTeamPreset("Notre Dame", "Fighting Irish", "ND", "MAC / C-USA / Ind", GameTitle.CFB_27, 0xFF0C2340L, 0xFFC99700L),
        SportsTeamPreset("Boise State", "Broncos", "BSU", "Pac-12", GameTitle.CFB_27, 0xFF0033A0L, 0xFFD64309L),
        SportsTeamPreset("Oregon State", "Beavers", "ORST", "Pac-12", GameTitle.CFB_27, 0xFFDC4405L, 0xFF111111L),
        SportsTeamPreset("Washington State", "Cougars", "WSU", "Pac-12", GameTitle.CFB_27, 0xFF981E32L, 0xFF5E6A71L),
        SportsTeamPreset("Fresno State", "Bulldogs", "FRES", "Pac-12", GameTitle.CFB_27, 0xFFDB0032L, 0xFF002E6DL),
        SportsTeamPreset("San Diego State", "Aztecs", "SDSU", "Pac-12", GameTitle.CFB_27, 0xFFA6192EL, 0xFF111111L),
        SportsTeamPreset("Colorado State", "Rams", "CSU", "Pac-12", GameTitle.CFB_27, 0xFF1E4D2BL, 0xFFC8C372L),
        SportsTeamPreset("UNLV", "Rebels", "UNLV", "Mountain West", GameTitle.CFB_27, 0xFFCF0A2CL, 0xFF666666L),
        SportsTeamPreset("Air Force", "Falcons", "AF", "Mountain West", GameTitle.CFB_27, 0xFF003087L, 0xFF8A8D8FL),
        SportsTeamPreset("Wyoming", "Cowboys", "WYO", "Mountain West", GameTitle.CFB_27, 0xFF492F24L, 0xFFFFC425L),
        SportsTeamPreset("Tulane", "Green Wave", "TULN", "AAC", GameTitle.CFB_27, 0xFF006747L, 0xFF418FDEL),
        SportsTeamPreset("Memphis", "Tigers", "MEM", "AAC", GameTitle.CFB_27, 0xFF003087L, 0xFF898D8DL),
        SportsTeamPreset("Army", "Black Knights", "ARMY", "AAC", GameTitle.CFB_27, 0xFF1F1F1FL, 0xFFD4BF91L),
        SportsTeamPreset("Navy", "Midshipmen", "NAVY", "AAC", GameTitle.CFB_27, 0xFF00205BL, 0xFFC5B783L),
        SportsTeamPreset("USF", "Bulls", "USF", "AAC", GameTitle.CFB_27, 0xFF006747L, 0xFFCFC493L),
        SportsTeamPreset("UTSA", "Roadrunners", "UTSA", "AAC", GameTitle.CFB_27, 0xFF0C2340L, 0xFFF15A22L),
        SportsTeamPreset("East Carolina", "Pirates", "ECU", "AAC", GameTitle.CFB_27, 0xFF592A8AL, 0xFFFDC82FL),
        SportsTeamPreset("Appalachian State", "Mountaineers", "APP", "Sun Belt", GameTitle.CFB_27, 0xFF111111L, 0xFFFFCC00L),
        SportsTeamPreset("James Madison", "Dukes", "JMU", "Sun Belt", GameTitle.CFB_27, 0xFF450084L, 0xFFCBB677L),
        SportsTeamPreset("Coastal Carolina", "Chanticleers", "CCU", "Sun Belt", GameTitle.CFB_27, 0xFF006F71L, 0xFFA27752L),
        SportsTeamPreset("Marshall", "Thundering Herd", "MRSH", "Sun Belt", GameTitle.CFB_27, 0xFF00B140L, 0xFF111111L),
        SportsTeamPreset("Liberty", "Flames", "LIB", "MAC / C-USA / Ind", GameTitle.CFB_27, 0xFF002D62L, 0xFFC41230L),
        SportsTeamPreset("Toledo", "Rockets", "TOL", "MAC / C-USA / Ind", GameTitle.CFB_27, 0xFF15397FL, 0xFFFFDA00L),
        SportsTeamPreset("Miami (OH)", "RedHawks", "M-OH", "MAC / C-USA / Ind", GameTitle.CFB_27, 0xFFB61E2EL, 0xFF111111L)
    )

    val NFL_TEAMS: List<SportsTeamPreset> = listOf(
        // AFC East
        SportsTeamPreset("Buffalo", "Bills", "BUF", "AFC East", GameTitle.MADDEN_27, 0xFF00338DL, 0xFFC60C30L),
        SportsTeamPreset("Miami", "Dolphins", "MIA", "AFC East", GameTitle.MADDEN_27, 0xFF008E97L, 0xFFFC4C02L),
        SportsTeamPreset("New England", "Patriots", "NE", "AFC East", GameTitle.MADDEN_27, 0xFF002244L, 0xFFC60C30L),
        SportsTeamPreset("New York", "Jets", "NYJ", "AFC East", GameTitle.MADDEN_27, 0xFF125740L, 0xFF111111L),
        // AFC North
        SportsTeamPreset("Baltimore", "Ravens", "BAL", "AFC North", GameTitle.MADDEN_27, 0xFF241773L, 0xFF9E7C0CL),
        SportsTeamPreset("Cincinnati", "Bengals", "CIN", "AFC North", GameTitle.MADDEN_27, 0xFFFB4F14L, 0xFF111111L),
        SportsTeamPreset("Cleveland", "Browns", "CLE", "AFC North", GameTitle.MADDEN_27, 0xFF311D00L, 0xFFFF3C00L),
        SportsTeamPreset("Pittsburgh", "Steelers", "PIT", "AFC North", GameTitle.MADDEN_27, 0xFF101820L, 0xFFFFB612L),
        // AFC South
        SportsTeamPreset("Houston", "Texans", "HOU", "AFC South", GameTitle.MADDEN_27, 0xFF03202FL, 0xFFA71930L),
        SportsTeamPreset("Indianapolis", "Colts", "IND", "AFC South", GameTitle.MADDEN_27, 0xFF002C5FL, 0xFFA2AAADL),
        SportsTeamPreset("Jacksonville", "Jaguars", "JAX", "AFC South", GameTitle.MADDEN_27, 0xFF006778L, 0xFFD7A22AL),
        SportsTeamPreset("Tennessee", "Titans", "TEN", "AFC South", GameTitle.MADDEN_27, 0xFF0C2340L, 0xFF4B92DBL),
        // AFC West
        SportsTeamPreset("Denver", "Broncos", "DEN", "AFC West", GameTitle.MADDEN_27, 0xFFFB4F14L, 0xFF002244L),
        SportsTeamPreset("Kansas City", "Chiefs", "KC", "AFC West", GameTitle.MADDEN_27, 0xFFE31837L, 0xFFFFB81CL),
        SportsTeamPreset("Las Vegas", "Raiders", "LV", "AFC West", GameTitle.MADDEN_27, 0xFF111111L, 0xFFA5ACAFL),
        SportsTeamPreset("Los Angeles", "Chargers", "LAC", "AFC West", GameTitle.MADDEN_27, 0xFF0080C6L, 0xFFFFC20EL),
        // NFC East
        SportsTeamPreset("Dallas", "Cowboys", "DAL", "NFC East", GameTitle.MADDEN_27, 0xFF041E42L, 0xFF869397L),
        SportsTeamPreset("New York", "Giants", "NYG", "NFC East", GameTitle.MADDEN_27, 0xFF0B2265L, 0xFFA71930L),
        SportsTeamPreset("Philadelphia", "Eagles", "PHI", "NFC East", GameTitle.MADDEN_27, 0xFF004C54L, 0xFFA5ACAFL),
        SportsTeamPreset("Washington", "Commanders", "WAS", "NFC East", GameTitle.MADDEN_27, 0xFF5A1414L, 0xFFFFB612L),
        // NFC North
        SportsTeamPreset("Chicago", "Bears", "CHI", "NFC North", GameTitle.MADDEN_27, 0xFF0B162AL, 0xFFC83803L),
        SportsTeamPreset("Detroit", "Lions", "DET", "NFC North", GameTitle.MADDEN_27, 0xFF0076B6L, 0xFFB0B7BCL),
        SportsTeamPreset("Green Bay", "Packers", "GB", "NFC North", GameTitle.MADDEN_27, 0xFF203731L, 0xFFFFB612L),
        SportsTeamPreset("Minnesota", "Vikings", "MIN", "NFC North", GameTitle.MADDEN_27, 0xFF4F2683L, 0xFFFFC62FL),
        // NFC South
        SportsTeamPreset("Atlanta", "Falcons", "ATL", "NFC South", GameTitle.MADDEN_27, 0xFFA71930L, 0xFF111111L),
        SportsTeamPreset("Carolina", "Panthers", "CAR", "NFC South", GameTitle.MADDEN_27, 0xFF0085CAL, 0xFF101820L),
        SportsTeamPreset("New Orleans", "Saints", "NO", "NFC South", GameTitle.MADDEN_27, 0xFF101820L, 0xFFD3BC8DL),
        SportsTeamPreset("Tampa Bay", "Buccaneers", "TB", "NFC South", GameTitle.MADDEN_27, 0xFFD50A0AL, 0xFF34302BL),
        // NFC West
        SportsTeamPreset("Arizona", "Cardinals", "ARI", "NFC West", GameTitle.MADDEN_27, 0xFF97233FL, 0xFF111111L),
        SportsTeamPreset("Los Angeles", "Rams", "LAR", "NFC West", GameTitle.MADDEN_27, 0xFF003594L, 0xFFFFA300L),
        SportsTeamPreset("San Francisco", "49ers", "SF", "NFC West", GameTitle.MADDEN_27, 0xFFAA0000L, 0xFFB3995DL),
        SportsTeamPreset("Seattle", "Seahawks", "SEA", "NFC West", GameTitle.MADDEN_27, 0xFF002244L, 0xFF69BE28L)
    )

    fun teamsForGame(gameTitle: GameTitle): List<SportsTeamPreset> =
        if (gameTitle == GameTitle.MADDEN_27) NFL_TEAMS else CFB_TEAMS

    /**
     * Resolves a school or NFL franchise name (even with ranking prefixes like "#3 Ohio State" or "@ Eagles")
     * into authentic team colors, abbreviation, and conference/division.
     */
    fun resolveTeam(
        rawName: String?,
        preferredGame: GameTitle = GameTitle.CFB_27,
        customColorOverrideHex: Long = 0L
    ): SportsTeamPreset {
        val cleaned = rawName.orEmpty()
            .replace(Regex("^(#|No\\.?\\s*)\\d+\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^(vs\\.?|@)\\s*", RegexOption.IGNORE_CASE), "")
            .trim()

        if (cleaned.isBlank() || cleaned.equals("My Team", ignoreCase = true)) {
            val fallbackColor = if (customColorOverrideHex != 0L) {
                customColorOverrideHex
            } else if (preferredGame == GameTitle.MADDEN_27) {
                0xFF1D4ED8L
            } else {
                0xFF1E3A8AL
            }
            return SportsTeamPreset(
                name = cleaned.ifBlank { "Your Team" },
                mascot = "",
                abbr = if (preferredGame == GameTitle.MADDEN_27) "NFL" else "CFB",
                conferenceOrDivision = "",
                gameTitle = preferredGame,
                primaryHex = fallbackColor,
                secondaryHex = 0xFF64748BL
            )
        }

        val primaryPool = teamsForGame(preferredGame)
        val secondaryPool = teamsForGame(
            if (preferredGame == GameTitle.CFB_27) GameTitle.MADDEN_27 else GameTitle.CFB_27
        )
        val lower = cleaned.lowercase(Locale.US)

        val match = findInPool(lower, primaryPool) ?: findInPool(lower, secondaryPool)
        if (match != null) {
            return if (customColorOverrideHex != 0L) {
                match.copy(primaryHex = customColorOverrideHex)
            } else {
                match
            }
        }

        // Clean deterministic fallback for custom TeamBuilder schools/franchises
        val words = cleaned.split(" ").filter { it.isNotBlank() }
        val abbr = when {
            words.size >= 2 -> words.take(3).joinToString("") { it.first().uppercase() }
            else -> cleaned.take(3).uppercase(Locale.US)
        }
        val paletteHex = if (customColorOverrideHex != 0L) {
            customColorOverrideHex
        } else {
            val idx = (cleaned.hashCode() and 0x7FFFFFFF) % CUSTOM_COLOR_SWATCHES.size
            CUSTOM_COLOR_SWATCHES[idx].second
        }
        return SportsTeamPreset(
            name = cleaned,
            mascot = "",
            abbr = abbr,
            conferenceOrDivision = "",
            gameTitle = preferredGame,
            primaryHex = paletteHex,
            secondaryHex = 0xFF64748BL
        )
    }

    private fun findInPool(lower: String, pool: List<SportsTeamPreset>): SportsTeamPreset? {
        pool.firstOrNull {
            it.name.equals(lower, ignoreCase = true) ||
                it.fullDisplayName.equals(lower, ignoreCase = true) ||
                it.abbr.equals(lower, ignoreCase = true) ||
                (it.mascot.isNotBlank() && it.mascot.equals(lower, ignoreCase = true))
        }?.let { return it }

        return pool.firstOrNull {
            lower.contains(it.name.lowercase(Locale.US)) ||
                (it.mascot.length >= 4 && lower.contains(it.mascot.lowercase(Locale.US)))
        }
    }
}
