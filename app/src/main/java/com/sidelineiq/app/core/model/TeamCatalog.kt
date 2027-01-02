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
    val secondaryHex: Long,
    val alternateHex: Long = secondaryHex
) {
    val fullDisplayName: String
        get() = if (mascot.isBlank() || name.endsWith(mascot, ignoreCase = true)) name else "$name $mascot"
}

/**
 * [W015.1] Complete 138-FBS (+ 4 Generic FCS) College Football + 32-NFL Franchise Identity Catalog
 * with authentic primary, secondary, and alternate team color palettes.
 */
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
        "Athletic Gold" to 0xFFD97706L,
        "Silver Gray" to 0xFF64748BL,
        "Powder Blue" to 0xFF38BDF8L,
        "Obsidian" to 0xFF1F2937L
    )

    val CFB_CONFERENCES: List<String> = listOf(
        "All", "SEC", "Big Ten", "ACC", "Big 12", "Pac-12", "Mountain West", "AAC", "Sun Belt", "MAC", "C-USA", "Independent", "FCS"
    )

    val NFL_CONFERENCES: List<String> = listOf(
        "All", "AFC East", "AFC North", "AFC South", "AFC West", "NFC East", "NFC North", "NFC South", "NFC West"
    )

    // All 138 FBS Programs + 4 Generic FCS Opponent Slots (142 total CFB 27 entries):
    // SEC (16) + Big Ten (18) + ACC (17) + Big 12 (16) + Pac-12 (8) + Mountain West (10) +
    // AAC (14) + Sun Belt (13) + MAC (13) + C-USA (11) + Independent (2) = 138 FBS + FCS (4) = 142
    val CFB_TEAMS: List<SportsTeamPreset> = listOf(
        // ==================== SEC (16) ====================
        SportsTeamPreset("Alabama", "Crimson Tide", "ALA", "SEC", GameTitle.CFB_27, 0xFF9E1B32L, 0xFF828A8FL, 0xFFFFFFFFL),
        SportsTeamPreset("Arkansas", "Razorbacks", "ARK", "SEC", GameTitle.CFB_27, 0xFF9D2235L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Auburn", "Tigers", "AUB", "SEC", GameTitle.CFB_27, 0xFF0C2340L, 0xFFE87722L, 0xFFFFFFFFL),
        SportsTeamPreset("Florida", "Gators", "UF", "SEC", GameTitle.CFB_27, 0xFF0021A5L, 0xFFFA4616L, 0xFFFFFFFFL),
        SportsTeamPreset("Georgia", "Bulldogs", "UGA", "SEC", GameTitle.CFB_27, 0xFFBA0C2FL, 0xFF111111L, 0xFF9EA2A2L),
        SportsTeamPreset("Kentucky", "Wildcats", "UK", "SEC", GameTitle.CFB_27, 0xFF0033A0L, 0xFF94A3B8L, 0xFFFFFFFFL),
        SportsTeamPreset("LSU", "Tigers", "LSU", "SEC", GameTitle.CFB_27, 0xFF461D7CL, 0xFFFDD023L, 0xFFFFFFFFL),
        SportsTeamPreset("Mississippi State", "Bulldogs", "MSST", "SEC", GameTitle.CFB_27, 0xFF660000L, 0xFFCCCCCCL, 0xFF111111L),
        SportsTeamPreset("Missouri", "Tigers", "MIZ", "SEC", GameTitle.CFB_27, 0xFF111111L, 0xFFF1B82DL, 0xFFFFFFFFL),
        SportsTeamPreset("Oklahoma", "Sooners", "OU", "SEC", GameTitle.CFB_27, 0xFF841617L, 0xFFFDF9D8L, 0xFF111111L),
        SportsTeamPreset("Ole Miss", "Rebels", "MISS", "SEC", GameTitle.CFB_27, 0xFF14213DL, 0xFFCE1126L, 0xFF67A7E2L),
        SportsTeamPreset("South Carolina", "Gamecocks", "SCAR", "SEC", GameTitle.CFB_27, 0xFF73000AL, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Tennessee", "Volunteers", "TENN", "SEC", GameTitle.CFB_27, 0xFFFF8200L, 0xFF58595BL, 0xFFFFFFFFL),
        SportsTeamPreset("Texas", "Longhorns", "TEX", "SEC", GameTitle.CFB_27, 0xFFBF5700L, 0xFF333F48L, 0xFFFFFFFFL),
        SportsTeamPreset("Texas A&M", "Aggies", "TAMU", "SEC", GameTitle.CFB_27, 0xFF500000L, 0xFF8F8F8FL, 0xFFFFFFFFL),
        SportsTeamPreset("Vanderbilt", "Commodores", "VAN", "SEC", GameTitle.CFB_27, 0xFF1F1F1FL, 0xFFCFAE70L, 0xFFFFFFFFL),

        // ==================== BIG TEN (18) ====================
        SportsTeamPreset("Illinois", "Fighting Illini", "ILL", "Big Ten", GameTitle.CFB_27, 0xFF13294BL, 0xFFE84A27L, 0xFFFFFFFFL),
        SportsTeamPreset("Indiana", "Hoosiers", "IND", "Big Ten", GameTitle.CFB_27, 0xFF990000L, 0xFFEDEBDEL, 0xFF111111L),
        SportsTeamPreset("Iowa", "Hawkeyes", "IOWA", "Big Ten", GameTitle.CFB_27, 0xFF111111L, 0xFFFFCD00L, 0xFFFFFFFFL),
        SportsTeamPreset("Maryland", "Terrapins", "MD", "Big Ten", GameTitle.CFB_27, 0xFFE03A3EL, 0xFFFFD520L, 0xFF111111L),
        SportsTeamPreset("Michigan", "Wolverines", "MICH", "Big Ten", GameTitle.CFB_27, 0xFF00274CL, 0xFFFFCB05L, 0xFFFFFFFFL),
        SportsTeamPreset("Michigan State", "Spartans", "MSU", "Big Ten", GameTitle.CFB_27, 0xFF18453BL, 0xFF94A3B8L, 0xFFFFFFFFL),
        SportsTeamPreset("Minnesota", "Golden Gophers", "MINN", "Big Ten", GameTitle.CFB_27, 0xFF7A0019L, 0xFFFFCC33L, 0xFFFFFFFFL),
        SportsTeamPreset("Nebraska", "Cornhuskers", "NEB", "Big Ten", GameTitle.CFB_27, 0xFFE41C38L, 0xFF111111L, 0xFFF5F1E7L),
        SportsTeamPreset("Northwestern", "Wildcats", "NW", "Big Ten", GameTitle.CFB_27, 0xFF4E2A84L, 0xFF94A3B8L, 0xFF111111L),
        SportsTeamPreset("Ohio State", "Buckeyes", "OSU", "Big Ten", GameTitle.CFB_27, 0xFFBB0000L, 0xFF666666L, 0xFFFFFFFFL),
        SportsTeamPreset("Oregon", "Ducks", "ORE", "Big Ten", GameTitle.CFB_27, 0xFF154733L, 0xFFFEE123L, 0xFF111111L),
        SportsTeamPreset("Penn State", "Nittany Lions", "PSU", "Big Ten", GameTitle.CFB_27, 0xFF041E42L, 0xFF94A3B8L, 0xFFFFFFFFL),
        SportsTeamPreset("Purdue", "Boilermakers", "PUR", "Big Ten", GameTitle.CFB_27, 0xFF111111L, 0xFFCEB888L, 0xFFFFFFFFL),
        SportsTeamPreset("Rutgers", "Scarlet Knights", "RUTG", "Big Ten", GameTitle.CFB_27, 0xFFCC0033L, 0xFF5F6A72L, 0xFF111111L),
        SportsTeamPreset("UCLA", "Bruins", "UCLA", "Big Ten", GameTitle.CFB_27, 0xFF2D68C4L, 0xFFF2A900L, 0xFFFFFFFFL),
        SportsTeamPreset("USC", "Trojans", "USC", "Big Ten", GameTitle.CFB_27, 0xFF990000L, 0xFFFFCC00L, 0xFFFFFFFFL),
        SportsTeamPreset("Washington", "Huskies", "UW", "Big Ten", GameTitle.CFB_27, 0xFF4B2E83L, 0xFFB7A57AL, 0xFFFFFFFFL),
        SportsTeamPreset("Wisconsin", "Badgers", "WIS", "Big Ten", GameTitle.CFB_27, 0xFFC5050CL, 0xFF94A3B8L, 0xFFFFFFFFL),

        // ==================== ACC (17) ====================
        SportsTeamPreset("Boston College", "Eagles", "BC", "ACC", GameTitle.CFB_27, 0xFF8B2232L, 0xFFB29D6CL, 0xFF111111L),
        SportsTeamPreset("Cal", "Golden Bears", "CAL", "ACC", GameTitle.CFB_27, 0xFF003262L, 0xFFFDB515L, 0xFFFFFFFFL),
        SportsTeamPreset("Clemson", "Tigers", "CLEM", "ACC", GameTitle.CFB_27, 0xFFF56600L, 0xFF522D80L, 0xFFFFFFFFL),
        SportsTeamPreset("Duke", "Blue Devils", "DUKE", "ACC", GameTitle.CFB_27, 0xFF003087L, 0xFF94A3B8L, 0xFF111111L),
        SportsTeamPreset("Florida State", "Seminoles", "FSU", "ACC", GameTitle.CFB_27, 0xFF782F40L, 0xFFCEB888L, 0xFF111111L),
        SportsTeamPreset("Georgia Tech", "Yellow Jackets", "GT", "ACC", GameTitle.CFB_27, 0xFFB3A369L, 0xFF003057L, 0xFFFFFFFFL),
        SportsTeamPreset("Louisville", "Cardinals", "LOU", "ACC", GameTitle.CFB_27, 0xFFAD0000L, 0xFF111111L, 0xFFFDB913L),
        SportsTeamPreset("Miami", "Hurricanes", "MIA", "ACC", GameTitle.CFB_27, 0xFF005030L, 0xFFF47321L, 0xFFFFFFFFL),
        SportsTeamPreset("NC State", "Wolfpack", "NCST", "ACC", GameTitle.CFB_27, 0xFFCC0000L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("North Carolina", "Tar Heels", "UNC", "ACC", GameTitle.CFB_27, 0xFF4B9CD3L, 0xFF13294BL, 0xFFFFFFFFL),
        SportsTeamPreset("Pitt", "Panthers", "PITT", "ACC", GameTitle.CFB_27, 0xFF003594L, 0xFFFFB81CL, 0xFFFFFFFFL),
        SportsTeamPreset("SMU", "Mustangs", "SMU", "ACC", GameTitle.CFB_27, 0xFF0033A0L, 0xFFCC0035L, 0xFFFFFFFFL),
        SportsTeamPreset("Stanford", "Cardinal", "STAN", "ACC", GameTitle.CFB_27, 0xFF8C1515L, 0xFF4D4F53L, 0xFFFFFFFFL),
        SportsTeamPreset("Syracuse", "Orange", "SYR", "ACC", GameTitle.CFB_27, 0xFFF76900L, 0xFF000E54L, 0xFFFFFFFFL),
        SportsTeamPreset("Virginia", "Cavaliers", "UVA", "ACC", GameTitle.CFB_27, 0xFF232D4BL, 0xFFF84C1EL, 0xFFFFFFFFL),
        SportsTeamPreset("Virginia Tech", "Hokies", "VT", "ACC", GameTitle.CFB_27, 0xFF630031L, 0xFFCF4420L, 0xFFFFFFFFL),
        SportsTeamPreset("Wake Forest", "Demon Deacons", "WAKE", "ACC", GameTitle.CFB_27, 0xFF111111L, 0xFF9E7E38L, 0xFFFFFFFFL),

        // ==================== BIG 12 (16) ====================
        SportsTeamPreset("Arizona", "Wildcats", "ARIZ", "Big 12", GameTitle.CFB_27, 0xFFCC0033L, 0xFF003366L, 0xFFFFFFFFL),
        SportsTeamPreset("Arizona State", "Sun Devils", "ASU", "Big 12", GameTitle.CFB_27, 0xFF8C1D40L, 0xFFFFC627L, 0xFF111111L),
        SportsTeamPreset("Baylor", "Bears", "BAY", "Big 12", GameTitle.CFB_27, 0xFF154734L, 0xFFFFB81CL, 0xFFFFFFFFL),
        SportsTeamPreset("BYU", "Cougars", "BYU", "Big 12", GameTitle.CFB_27, 0xFF002E5DL, 0xFF94A3B8L, 0xFF0062B8L),
        SportsTeamPreset("Cincinnati", "Bearcats", "CIN", "Big 12", GameTitle.CFB_27, 0xFFE00122L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Colorado", "Buffaloes", "COLO", "Big 12", GameTitle.CFB_27, 0xFF111111L, 0xFFCFB87CL, 0xFF565A5CL),
        SportsTeamPreset("Houston", "Cougars", "HOU", "Big 12", GameTitle.CFB_27, 0xFFC8102EL, 0xFF94A3B8L, 0xFFFFFFFFL),
        SportsTeamPreset("Iowa State", "Cyclones", "ISU", "Big 12", GameTitle.CFB_27, 0xFFC8102EL, 0xFFF1BE48L, 0xFF111111L),
        SportsTeamPreset("Kansas", "Jayhawks", "KU", "Big 12", GameTitle.CFB_27, 0xFF0051BAL, 0xFFE8000DL, 0xFFFFC82DL),
        SportsTeamPreset("Kansas State", "Wildcats", "KSU", "Big 12", GameTitle.CFB_27, 0xFF512888L, 0xFFD1D5DBL, 0xFFFFFFFFL),
        SportsTeamPreset("Oklahoma State", "Cowboys", "OKST", "Big 12", GameTitle.CFB_27, 0xFFFF7300L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("TCU", "Horned Frogs", "TCU", "Big 12", GameTitle.CFB_27, 0xFF4D1979L, 0xFFA3A9ACL, 0xFF111111L),
        SportsTeamPreset("Texas Tech", "Red Raiders", "TTU", "Big 12", GameTitle.CFB_27, 0xFFCC0000L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("UCF", "Knights", "UCF", "Big 12", GameTitle.CFB_27, 0xFF111111L, 0xFFBA9B37L, 0xFFFFFFFFL),
        SportsTeamPreset("Utah", "Utes", "UTAH", "Big 12", GameTitle.CFB_27, 0xFFCC0000L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("West Virginia", "Mountaineers", "WVU", "Big 12", GameTitle.CFB_27, 0xFF002855L, 0xFFEAAA00L, 0xFFFFFFFFL),

        // ==================== PAC-12 (8) ====================
        SportsTeamPreset("Boise State", "Broncos", "BSU", "Pac-12", GameTitle.CFB_27, 0xFF0033A0L, 0xFFD64309L, 0xFFFFFFFFL),
        SportsTeamPreset("Colorado State", "Rams", "CSU", "Pac-12", GameTitle.CFB_27, 0xFF1E4D2BL, 0xFFC8C372L, 0xFFFFFFFFL),
        SportsTeamPreset("Fresno State", "Bulldogs", "FRES", "Pac-12", GameTitle.CFB_27, 0xFFDB0032L, 0xFF002E6DL, 0xFFFFFFFFL),
        SportsTeamPreset("Oregon State", "Beavers", "ORST", "Pac-12", GameTitle.CFB_27, 0xFFDC4405L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("San Diego State", "Aztecs", "SDSU", "Pac-12", GameTitle.CFB_27, 0xFFA6192EL, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Texas State", "Bobcats", "TXST", "Pac-12", GameTitle.CFB_27, 0xFF501214L, 0xFF8D734AL, 0xFFFFFFFFL),
        SportsTeamPreset("Utah State", "Aggies", "USU", "Pac-12", GameTitle.CFB_27, 0xFF0F2439L, 0xFF8A8D8FL, 0xFFFFFFFFL),
        SportsTeamPreset("Washington State", "Cougars", "WSU", "Pac-12", GameTitle.CFB_27, 0xFF981E32L, 0xFF5E6A71L, 0xFFFFFFFFL),

        // ==================== MOUNTAIN WEST (10) ====================
        SportsTeamPreset("Air Force", "Falcons", "AF", "Mountain West", GameTitle.CFB_27, 0xFF003087L, 0xFF8A8D8FL, 0xFFFFFFFFL),
        SportsTeamPreset("Hawaii", "Rainbow Warriors", "HAW", "Mountain West", GameTitle.CFB_27, 0xFF024731L, 0xFF111111L, 0xFFC8C8C8L),
        SportsTeamPreset("Nevada", "Wolf Pack", "NEV", "Mountain West", GameTitle.CFB_27, 0xFF003366L, 0xFF807F84L, 0xFFFFFFFFL),
        SportsTeamPreset("New Mexico", "Lobos", "UNM", "Mountain West", GameTitle.CFB_27, 0xFFBA0C2FL, 0xFF63666AL, 0xFFFFFFFFL),
        SportsTeamPreset("North Dakota State", "Bison", "NDSU", "Mountain West", GameTitle.CFB_27, 0xFF0A5640L, 0xFFFFC72CL, 0xFFFFFFFFL),
        SportsTeamPreset("Northern Illinois", "Huskies", "NIU", "Mountain West", GameTitle.CFB_27, 0xFFBA0C2FL, 0xFF111111L, 0xFF8A8D8FL),
        SportsTeamPreset("San Jose State", "Spartans", "SJSU", "Mountain West", GameTitle.CFB_27, 0xFF0055A2L, 0xFFE5A823L, 0xFFFFFFFFL),
        SportsTeamPreset("UNLV", "Rebels", "UNLV", "Mountain West", GameTitle.CFB_27, 0xFFCF0A2CL, 0xFF666666L, 0xFF111111L),
        SportsTeamPreset("UTEP", "Miners", "UTEP", "Mountain West", GameTitle.CFB_27, 0xFF041E42L, 0xFFFF8200L, 0xFFFFFFFFL),
        SportsTeamPreset("Wyoming", "Cowboys", "WYO", "Mountain West", GameTitle.CFB_27, 0xFF492F24L, 0xFFFFC425L, 0xFFFFFFFFL),

        // ==================== AAC (14) ====================
        SportsTeamPreset("Army", "Black Knights", "ARMY", "AAC", GameTitle.CFB_27, 0xFF1F1F1FL, 0xFFD4BF91L, 0xFF8A8D8FL),
        SportsTeamPreset("Charlotte", "49ers", "CLT", "AAC", GameTitle.CFB_27, 0xFF005035L, 0xFFA49665L, 0xFFFFFFFFL),
        SportsTeamPreset("East Carolina", "Pirates", "ECU", "AAC", GameTitle.CFB_27, 0xFF592A8AL, 0xFFFDC82FL, 0xFF111111L),
        SportsTeamPreset("FAU", "Owls", "FAU", "AAC", GameTitle.CFB_27, 0xFF003366L, 0xFFCC0000L, 0xFFFFFFFFL),
        SportsTeamPreset("Memphis", "Tigers", "MEM", "AAC", GameTitle.CFB_27, 0xFF003087L, 0xFF898D8DL, 0xFFFFFFFFL),
        SportsTeamPreset("Navy", "Midshipmen", "NAVY", "AAC", GameTitle.CFB_27, 0xFF00205BL, 0xFFC5B783L, 0xFFFFFFFFL),
        SportsTeamPreset("North Texas", "Mean Green", "UNT", "AAC", GameTitle.CFB_27, 0xFF00853EL, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Rice", "Owls", "RICE", "AAC", GameTitle.CFB_27, 0xFF00205BL, 0xFFC1C6C8L, 0xFFFFFFFFL),
        SportsTeamPreset("Temple", "Owls", "TEM", "AAC", GameTitle.CFB_27, 0xFF9D2235L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Tulane", "Green Wave", "TULN", "AAC", GameTitle.CFB_27, 0xFF006747L, 0xFF418FDEL, 0xFFFFFFFFL),
        SportsTeamPreset("Tulsa", "Golden Hurricane", "TLSA", "AAC", GameTitle.CFB_27, 0xFF002D72L, 0xFFC8102EL, 0xFFC5B783L),
        SportsTeamPreset("UAB", "Blazers", "UAB", "AAC", GameTitle.CFB_27, 0xFF1E6B52L, 0xFFF4C300L, 0xFF111111L),
        SportsTeamPreset("USF", "Bulls", "USF", "AAC", GameTitle.CFB_27, 0xFF006747L, 0xFFCFC493L, 0xFF111111L),
        SportsTeamPreset("UTSA", "Roadrunners", "UTSA", "AAC", GameTitle.CFB_27, 0xFF0C2340L, 0xFFF15A22L, 0xFFFFFFFFL),

        // ==================== SUN BELT (13) ====================
        SportsTeamPreset("Appalachian State", "Mountaineers", "APP", "Sun Belt", GameTitle.CFB_27, 0xFF111111L, 0xFFFFCC00L, 0xFFFFFFFFL),
        SportsTeamPreset("Arkansas State", "Red Wolves", "ARST", "Sun Belt", GameTitle.CFB_27, 0xFFCC092FL, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Coastal Carolina", "Chanticleers", "CCU", "Sun Belt", GameTitle.CFB_27, 0xFF006F71L, 0xFFA27752L, 0xFF111111L),
        SportsTeamPreset("Georgia Southern", "Eagles", "GASO", "Sun Belt", GameTitle.CFB_27, 0xFF041E42L, 0xFFA99260L, 0xFFFFFFFFL),
        SportsTeamPreset("Georgia State", "Panthers", "GAST", "Sun Belt", GameTitle.CFB_27, 0xFF0039A6L, 0xFFCC0000L, 0xFFFFFFFFL),
        SportsTeamPreset("James Madison", "Dukes", "JMU", "Sun Belt", GameTitle.CFB_27, 0xFF450084L, 0xFFCBB677L, 0xFFFFFFFFL),
        SportsTeamPreset("Louisiana", "Ragin' Cajuns", "ULL", "Sun Belt", GameTitle.CFB_27, 0xFFCE181EL, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Marshall", "Thundering Herd", "MRSH", "Sun Belt", GameTitle.CFB_27, 0xFF00B140L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Old Dominion", "Monarchs", "ODU", "Sun Belt", GameTitle.CFB_27, 0xFF003057L, 0xFF7C878EL, 0xFF92C1E9L),
        SportsTeamPreset("South Alabama", "Jaguars", "USA", "Sun Belt", GameTitle.CFB_27, 0xFF00205BL, 0xFFBF0D3EL, 0xFFFFFFFFL),
        SportsTeamPreset("Southern Miss", "Golden Eagles", "USM", "Sun Belt", GameTitle.CFB_27, 0xFF111111L, 0xFFFFAB00L, 0xFFFFFFFFL),
        SportsTeamPreset("Troy", "Trojans", "TROY", "Sun Belt", GameTitle.CFB_27, 0xFF8A2432L, 0xFFB3B5B8L, 0xFF111111L),
        SportsTeamPreset("UL Monroe", "Warhawks", "ULM", "Sun Belt", GameTitle.CFB_27, 0xFF840029L, 0xFFFDB913L, 0xFFFFFFFFL),

        // ==================== MAC (13) ====================
        SportsTeamPreset("Akron", "Zips", "AKR", "MAC", GameTitle.CFB_27, 0xFF041E42L, 0xFFA89968L, 0xFFFFFFFFL),
        SportsTeamPreset("Ball State", "Cardinals", "BALL", "MAC", GameTitle.CFB_27, 0xFFBA0C2FL, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Bowling Green", "Falcons", "BGSU", "MAC", GameTitle.CFB_27, 0xFFFE5000L, 0xFF4F2C1DL, 0xFFFFFFFFL),
        SportsTeamPreset("Buffalo", "Bulls", "UB", "MAC", GameTitle.CFB_27, 0xFF005BBBL, 0xFF94A3B8L, 0xFFFFFFFFL),
        SportsTeamPreset("Central Michigan", "Chippewas", "CMU", "MAC", GameTitle.CFB_27, 0xFF6A0032L, 0xFFFFC82EL, 0xFFFFFFFFL),
        SportsTeamPreset("Eastern Michigan", "Eagles", "EMU", "MAC", GameTitle.CFB_27, 0xFF006633L, 0xFF94A3B8L, 0xFFFFFFFFL),
        SportsTeamPreset("Kent State", "Golden Flashes", "KENT", "MAC", GameTitle.CFB_27, 0xFF002664L, 0xFFEAAB00L, 0xFFFFFFFFL),
        SportsTeamPreset("Miami (OH)", "RedHawks", "M-OH", "MAC", GameTitle.CFB_27, 0xFFB61E2EL, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Ohio", "Bobcats", "OHIO", "MAC", GameTitle.CFB_27, 0xFF00694EL, 0xFF94A3B8L, 0xFFFFFFFFL),
        SportsTeamPreset("Toledo", "Rockets", "TOL", "MAC", GameTitle.CFB_27, 0xFF15397FL, 0xFFFFDA00L, 0xFFFFFFFFL),
        SportsTeamPreset("UMass", "Minutemen", "MASS", "MAC", GameTitle.CFB_27, 0xFF881C1CL, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Western Michigan", "Broncos", "WMU", "MAC", GameTitle.CFB_27, 0xFF6C4023L, 0xFFB5A167L, 0xFF111111L),
        SportsTeamPreset("Sacramento State", "Hornets", "SAC", "MAC", GameTitle.CFB_27, 0xFF043927L, 0xFFC4B581L, 0xFFFFFFFFL),

        // ==================== CONFERENCE USA (11) ====================
        SportsTeamPreset("Delaware", "Fightin' Blue Hens", "DEL", "C-USA", GameTitle.CFB_27, 0xFF00539FL, 0xFFFFD200L, 0xFFFFFFFFL),
        SportsTeamPreset("FIU", "Panthers", "FIU", "C-USA", GameTitle.CFB_27, 0xFF081E3FL, 0xFFB6862CL, 0xFFFFFFFFL),
        SportsTeamPreset("Jacksonville State", "Gamecocks", "JVST", "C-USA", GameTitle.CFB_27, 0xFFCC0000L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Kennesaw State", "Owls", "KENN", "C-USA", GameTitle.CFB_27, 0xFF111111L, 0xFFFDBB30L, 0xFFFFFFFFL),
        SportsTeamPreset("Liberty", "Flames", "LIB", "C-USA", GameTitle.CFB_27, 0xFF002D62L, 0xFFC41230L, 0xFFFFFFFFL),
        SportsTeamPreset("Louisiana Tech", "Bulldogs", "LT", "C-USA", GameTitle.CFB_27, 0xFF002F8BL, 0xFFE31B23L, 0xFFFFFFFFL),
        SportsTeamPreset("Middle Tennessee", "Blue Raiders", "MTSU", "C-USA", GameTitle.CFB_27, 0xFF0066CCL, 0xFF94A3B8L, 0xFF111111L),
        SportsTeamPreset("Missouri State", "Bears", "MOST", "C-USA", GameTitle.CFB_27, 0xFF5E0009L, 0xFF94A3B8L, 0xFFFFFFFFL),
        SportsTeamPreset("New Mexico State", "Aggies", "NMSU", "C-USA", GameTitle.CFB_27, 0xFF861F41L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Sam Houston", "Bearkats", "SHSU", "C-USA", GameTitle.CFB_27, 0xFFFE5100L, 0xFF0038A8L, 0xFFFFFFFFL),
        SportsTeamPreset("Western Kentucky", "Hilltoppers", "WKU", "C-USA", GameTitle.CFB_27, 0xFFC60C30L, 0xFF111111L, 0xFFFFFFFFL),

        // ==================== INDEPENDENTS (2) ====================
        SportsTeamPreset("Notre Dame", "Fighting Irish", "ND", "Independent", GameTitle.CFB_27, 0xFF0C2340L, 0xFFC99700L, 0xFF00843DL),
        SportsTeamPreset("UConn", "Huskies", "CONN", "Independent", GameTitle.CFB_27, 0xFF000E2FL, 0xFFE4002BL, 0xFFFFFFFFL),

        // ==================== GENERIC FCS OPPONENT SLOTS (4) ====================
        SportsTeamPreset("FCS East", "Judicials", "FCSE", "FCS", GameTitle.CFB_27, 0xFF1E3A8AL, 0xFFD97706L, 0xFFFFFFFFL),
        SportsTeamPreset("FCS West", "Titans", "FCSW", "FCS", GameTitle.CFB_27, 0xFF7C2D12L, 0xFFF59E0BL, 0xFFFFFFFFL),
        SportsTeamPreset("FCS Midwest", "Pioneers", "FCSM", "FCS", GameTitle.CFB_27, 0xFF14532DL, 0xFFEAB308L, 0xFFFFFFFFL),
        SportsTeamPreset("FCS Southeast", "Pirates", "FCSS", "FCS", GameTitle.CFB_27, 0xFF312E81L, 0xFF94A3B8L, 0xFFFFFFFFL)
    )

    // All 32 NFL Franchises
    val NFL_TEAMS: List<SportsTeamPreset> = listOf(
        // AFC East
        SportsTeamPreset("Buffalo", "Bills", "BUF", "AFC East", GameTitle.MADDEN_27, 0xFF00338DL, 0xFFC60C30L, 0xFFFFFFFFL),
        SportsTeamPreset("Miami", "Dolphins", "MIA", "AFC East", GameTitle.MADDEN_27, 0xFF008E97L, 0xFFFC4C02L, 0xFF005778L),
        SportsTeamPreset("New England", "Patriots", "NE", "AFC East", GameTitle.MADDEN_27, 0xFF002244L, 0xFFC60C30L, 0xFFB0B7BCL),
        SportsTeamPreset("New York", "Jets", "NYJ", "AFC East", GameTitle.MADDEN_27, 0xFF125740L, 0xFF111111L, 0xFFFFFFFFL),
        // AFC North
        SportsTeamPreset("Baltimore", "Ravens", "BAL", "AFC North", GameTitle.MADDEN_27, 0xFF241773L, 0xFF9E7C0CL, 0xFF111111L),
        SportsTeamPreset("Cincinnati", "Bengals", "CIN", "AFC North", GameTitle.MADDEN_27, 0xFFFB4F14L, 0xFF111111L, 0xFFFFFFFFL),
        SportsTeamPreset("Cleveland", "Browns", "CLE", "AFC North", GameTitle.MADDEN_27, 0xFF311D00L, 0xFFFF3C00L, 0xFFFFFFFFL),
        SportsTeamPreset("Pittsburgh", "Steelers", "PIT", "AFC North", GameTitle.MADDEN_27, 0xFF101820L, 0xFFFFB612L, 0xFFC60C30L),
        // AFC South
        SportsTeamPreset("Houston", "Texans", "HOU", "AFC South", GameTitle.MADDEN_27, 0xFF03202FL, 0xFFA71930L, 0xFFFFFFFFL),
        SportsTeamPreset("Indianapolis", "Colts", "IND", "AFC South", GameTitle.MADDEN_27, 0xFF002C5FL, 0xFFA2AAADL, 0xFFFFFFFFL),
        SportsTeamPreset("Jacksonville", "Jaguars", "JAX", "AFC South", GameTitle.MADDEN_27, 0xFF006778L, 0xFFD7A22AL, 0xFF101820L),
        SportsTeamPreset("Tennessee", "Titans", "TEN", "AFC South", GameTitle.MADDEN_27, 0xFF0C2340L, 0xFF4B92DBL, 0xFFC8102EL),
        // AFC West
        SportsTeamPreset("Denver", "Broncos", "DEN", "AFC West", GameTitle.MADDEN_27, 0xFFFB4F14L, 0xFF002244L, 0xFFFFFFFFL),
        SportsTeamPreset("Kansas City", "Chiefs", "KC", "AFC West", GameTitle.MADDEN_27, 0xFFE31837L, 0xFFFFB81CL, 0xFFFFFFFFL),
        SportsTeamPreset("Las Vegas", "Raiders", "LV", "AFC West", GameTitle.MADDEN_27, 0xFF111111L, 0xFFA5ACAFL, 0xFFFFFFFFL),
        SportsTeamPreset("Los Angeles", "Chargers", "LAC", "AFC West", GameTitle.MADDEN_27, 0xFF0080C6L, 0xFFFFC20EL, 0xFF002A5EL),
        // NFC East
        SportsTeamPreset("Dallas", "Cowboys", "DAL", "NFC East", GameTitle.MADDEN_27, 0xFF041E42L, 0xFF869397L, 0xFF003594L),
        SportsTeamPreset("New York", "Giants", "NYG", "NFC East", GameTitle.MADDEN_27, 0xFF0B2265L, 0xFFA71930L, 0xFFA5ACAFL),
        SportsTeamPreset("Philadelphia", "Eagles", "PHI", "NFC East", GameTitle.MADDEN_27, 0xFF004C54L, 0xFFA5ACAFL, 0xFF111111L),
        SportsTeamPreset("Washington", "Commanders", "WAS", "NFC East", GameTitle.MADDEN_27, 0xFF5A1414L, 0xFFFFB612L, 0xFF111111L),
        // NFC North
        SportsTeamPreset("Chicago", "Bears", "CHI", "NFC North", GameTitle.MADDEN_27, 0xFF0B162AL, 0xFFC83803L, 0xFFFFFFFFL),
        SportsTeamPreset("Detroit", "Lions", "DET", "NFC North", GameTitle.MADDEN_27, 0xFF0076B6L, 0xFFB0B7BCL, 0xFF111111L),
        SportsTeamPreset("Green Bay", "Packers", "GB", "NFC North", GameTitle.MADDEN_27, 0xFF203731L, 0xFFFFB612L, 0xFFFFFFFFL),
        SportsTeamPreset("Minnesota", "Vikings", "MIN", "NFC North", GameTitle.MADDEN_27, 0xFF4F2683L, 0xFFFFC62FL, 0xFFFFFFFFL),
        // NFC South
        SportsTeamPreset("Atlanta", "Falcons", "ATL", "NFC South", GameTitle.MADDEN_27, 0xFFA71930L, 0xFF111111L, 0xFFA5ACAFL),
        SportsTeamPreset("Carolina", "Panthers", "CAR", "NFC South", GameTitle.MADDEN_27, 0xFF0085CAL, 0xFF101820L, 0xFFBFC0BFL),
        SportsTeamPreset("New Orleans", "Saints", "NO", "NFC South", GameTitle.MADDEN_27, 0xFF101820L, 0xFFD3BC8DL, 0xFFFFFFFFL),
        SportsTeamPreset("Tampa Bay", "Buccaneers", "TB", "NFC South", GameTitle.MADDEN_27, 0xFFD50A0AL, 0xFF34302BL, 0xFFFF7900L),
        // NFC West
        SportsTeamPreset("Arizona", "Cardinals", "ARI", "NFC West", GameTitle.MADDEN_27, 0xFF97233FL, 0xFF111111L, 0xFFFFB612L),
        SportsTeamPreset("Los Angeles", "Rams", "LAR", "NFC West", GameTitle.MADDEN_27, 0xFF003594L, 0xFFFFA300L, 0xFFFFFFFFL),
        SportsTeamPreset("San Francisco", "49ers", "SF", "NFC West", GameTitle.MADDEN_27, 0xFFAA0000L, 0xFFB3995DL, 0xFFFFFFFFL),
        SportsTeamPreset("Seattle", "Seahawks", "SEA", "NFC West", GameTitle.MADDEN_27, 0xFF002244L, 0xFF69BE28L, 0xFFA5ACAFL)
    )

    fun teamsForGame(gameTitle: GameTitle): List<SportsTeamPreset> =
        if (gameTitle == GameTitle.MADDEN_27) NFL_TEAMS else CFB_TEAMS

    /**
     * Parses a user-entered 6-digit hex string (e.g. "#BB0000" or "004C54") into an opaque ARGB Long (`0xFFRRGGBB`).
     */
    fun parseHexColorOrNull(rawHex: String): Long? {
        val clean = rawHex.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        return when (clean.length) {
            6 -> clean.toLongOrNull(16)?.let { 0xFF000000L or it }
            8 -> clean.toLongOrNull(16)
            else -> null
        }
    }

    fun formatHexRgb(colorHex: Long): String =
        "#%06X".format(Locale.US, colorHex and 0xFFFFFFL)

    /**
     * Resolves a school or NFL franchise name (even with ranking prefixes like "#3 Ohio State" or "@ Eagles")
     * into authentic team colors, abbreviation, and conference/division.
     */
    fun resolveTeam(
        rawName: String?,
        preferredGame: GameTitle = GameTitle.CFB_27,
        customColorOverrideHex: Long = 0L,
        customSecondaryOverrideHex: Long = 0L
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
            val fallbackSecondary = if (customSecondaryOverrideHex != 0L) customSecondaryOverrideHex else 0xFF64748BL
            return SportsTeamPreset(
                name = cleaned.ifBlank { "Your Team" },
                mascot = "",
                abbr = if (preferredGame == GameTitle.MADDEN_27) "NFL" else "CFB",
                conferenceOrDivision = "",
                gameTitle = preferredGame,
                primaryHex = fallbackColor,
                secondaryHex = fallbackSecondary,
                alternateHex = fallbackSecondary
            )
        }

        val primaryPool = teamsForGame(preferredGame)
        val secondaryPool = teamsForGame(
            if (preferredGame == GameTitle.CFB_27) GameTitle.MADDEN_27 else GameTitle.CFB_27
        )
        val lower = cleaned.lowercase(Locale.US)

        val match = findInPool(lower, primaryPool) ?: findInPool(lower, secondaryPool)
        if (match != null) {
            return match.copy(
                primaryHex = if (customColorOverrideHex != 0L) customColorOverrideHex else match.primaryHex,
                secondaryHex = if (customSecondaryOverrideHex != 0L) customSecondaryOverrideHex else match.secondaryHex
            )
        }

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
        val secHex = if (customSecondaryOverrideHex != 0L) customSecondaryOverrideHex else 0xFF64748BL
        return SportsTeamPreset(
            name = cleaned,
            mascot = "",
            abbr = abbr,
            conferenceOrDivision = "",
            gameTitle = preferredGame,
            primaryHex = paletteHex,
            secondaryHex = secHex,
            alternateHex = secHex
        )
    }

    private fun findInPool(lower: String, pool: List<SportsTeamPreset>): SportsTeamPreset? {
        pool.firstOrNull {
            it.name.equals(lower, ignoreCase = true) ||
                it.fullDisplayName.equals(lower, ignoreCase = true) ||
                it.abbr.equals(lower, ignoreCase = true) ||
                (it.mascot.isNotBlank() && it.mascot.equals(lower, ignoreCase = true))
        }?.let { return it }

        return pool.sortedByDescending { it.name.length }.firstOrNull {
            lower.contains(it.name.lowercase(Locale.US)) ||
                (it.mascot.length >= 5 && lower.contains(it.mascot.lowercase(Locale.US)))
        }
    }
}
