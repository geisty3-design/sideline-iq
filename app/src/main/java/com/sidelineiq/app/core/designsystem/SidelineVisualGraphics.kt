package com.sidelineiq.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.WindVectorAxis
import kotlin.math.abs

/**
 * [W006.4] Live 100-Yard OLED Football Turf Visualizer for the Top 40% Read-Only HUD.
 * Renders mowed turf bands, college wide hashes vs NFL narrow hashes, team end zones,
 * Line of Scrimmage, glowing gold 1st-Down laser, Kicker Max FG Range Arc, Wind Vector arrow,
 * and a 3D-styled Football marker on the exact Left / Middle / Right hash!
 */
@Composable
fun SidelineFieldCanvas(
    gameTitle: GameTitle,
    yardLineFromOwnGoal: Int,
    yardsToGain: Int,
    hashMark: HashMark,
    maxFgRangeYards: Int,
    windMph: Int,
    windAxis: WindVectorAxis,
    driveStartYardLine: Int? = null,
    driveBadgeText: String? = null,
    modifier: Modifier = Modifier
) {
    val clampedSpot = yardLineFromOwnGoal.coerceIn(1, 99)
    val firstDownSpot = (clampedSpot + yardsToGain.coerceIn(1, 30)).coerceAtMost(100)
    // FG distance = (100 - spot) + 17 => FG threshold yardLine = 117 - maxFgRangeYards
    val fgThresholdYardLine = (117 - maxFgRangeYards).coerceIn(30, 99)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF062115),
        border = BorderStroke(1.2.dp, CfbEmerald.copy(alpha = 0.55f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val endZoneW = size.width * 0.08f
                val fieldW = size.width - (endZoneW * 2f)
                val h = size.height

                // Left End Zone (Own Goal) & Right End Zone (Opponent Goal)
                drawRect(
                    color = MaddenElectricBlue.copy(alpha = 0.28f),
                    topLeft = Offset(0f, 0f),
                    size = Size(endZoneW, h)
                )
                drawRect(
                    color = AlertCrimson.copy(alpha = 0.30f),
                    topLeft = Offset(size.width - endZoneW, 0f),
                    size = Size(endZoneW, h)
                )

                // Alternating 10-yard mowed turf bands
                for (band in 0 until 10) {
                    val x = endZoneW + (band / 10f) * fieldW
                    val bandW = fieldW / 10f
                    drawRect(
                        color = if (band % 2 == 0) Color(0xFF082B1B) else Color(0xFF062014),
                        topLeft = Offset(x, 0f),
                        size = Size(bandW, h)
                    )
                    // White 10-yard lines (Midfield 50 slightly thicker)
                    drawLine(
                        color = Color.White.copy(alpha = if (band == 5) 0.55f else 0.24f),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = if (band == 5) 3f else 1.4f
                    )
                }
                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(size.width - endZoneW, 0f),
                    end = Offset(size.width - endZoneW, h),
                    strokeWidth = 2f
                )

                // College Wide Hashes (CFB 27) vs Narrow NFL Hashes (Madden 27)
                val topHashY = if (gameTitle == GameTitle.CFB_27) h * 0.30f else h * 0.40f
                val botHashY = if (gameTitle == GameTitle.CFB_27) h * 0.70f else h * 0.60f
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 8f), 0f)
                drawLine(
                    color = Color.White.copy(alpha = 0.25f),
                    start = Offset(endZoneW, topHashY),
                    end = Offset(size.width - endZoneW, topHashY),
                    strokeWidth = 1.5f,
                    pathEffect = dashEffect
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.25f),
                    start = Offset(endZoneW, botHashY),
                    end = Offset(size.width - endZoneW, botHashY),
                    strokeWidth = 1.5f,
                    pathEffect = dashEffect
                )

                // Kicker Max Effective FG Target Zone Arc
                val fgLineX = endZoneW + (fgThresholdYardLine / 100f) * fieldW
                drawArc(
                    color = TacticalAmber.copy(alpha = 0.55f),
                    startAngle = 140f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(fgLineX - 10f, -h * 0.15f),
                    size = Size(38f, h * 1.3f),
                    style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f)))
                )

                // Blue Line of Scrimmage
                val ballX = endZoneW + (clampedSpot / 100f) * fieldW
                val ballY = when (hashMark) {
                    HashMark.LEFT -> topHashY
                    HashMark.MIDDLE -> h * 0.5f
                    HashMark.RIGHT -> botHashY
                }

                // [W011.1] & [W011.6] Drive-Chart Progress Trail from Drive Start Yard Line to Current Ball Spot!
                if (driveStartYardLine != null) {
                    val startX = endZoneW + (driveStartYardLine.coerceIn(1, 99) / 100f) * fieldW
                    if (abs(ballX - startX) > 3f) {
                        drawLine(
                            color = CfbEmerald.copy(alpha = 0.55f),
                            start = Offset(startX, ballY),
                            end = Offset(ballX, ballY),
                            strokeWidth = 6f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = CfbEmerald,
                            radius = 4.2f,
                            center = Offset(startX, ballY)
                        )
                    }
                }

                drawLine(
                    color = MaddenElectricBlue,
                    start = Offset(ballX, 0f),
                    end = Offset(ballX, h),
                    strokeWidth = 3.2f
                )

                // Glowing Gold 1st-Down Line-to-Gain Laser
                val firstDownX = endZoneW + (firstDownSpot / 100f) * fieldW
                drawLine(
                    color = TacticalAmber,
                    start = Offset(firstDownX, 0f),
                    end = Offset(firstDownX, h),
                    strokeWidth = 3.8f
                )

                // Drive direction arrow from ball to 1st-down marker
                drawLine(
                    color = CfbEmerald,
                    start = Offset(ballX, ballY),
                    end = Offset((firstDownX + 6f).coerceAtMost(size.width - 6f), ballY),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )

                // 3D Football Marker + White Laces at exact ball spot & hash
                drawOval(
                    color = Color(0xFFB45309),
                    topLeft = Offset(ballX - 10f, ballY - 6.5f),
                    size = Size(20f, 13f)
                )
                drawOval(
                    color = Color.White,
                    topLeft = Offset(ballX - 10f, ballY - 6.5f),
                    size = Size(20f, 13f),
                    style = Stroke(width = 1.8f)
                )
                drawLine(
                    color = Color.White,
                    start = Offset(ballX - 4f, ballY),
                    end = Offset(ballX + 4f, ballY),
                    strokeWidth = 1.8f
                )
            }

            // Compact Overlay Legend Badges (Own -> Opp + Drive Momentum + Wind Vector)
            val spotLabel = if (clampedSpot > 50) "OPP ${100 - clampedSpot}" else "OWN $clampedSpot"
            val windArrow = when {
                windMph == 0 -> "CALM"
                windAxis == WindVectorAxis.CROSSWIND -> "↕ ${abs(windMph)}mph CROSS"
                windMph > 0 -> "→ +${windMph}mph TAIL"
                else -> "← ${windMph}mph HEAD"
            }
            Text(
                text = buildString {
                    append("BALL @ $spotLabel")
                    if (!driveBadgeText.isNullOrBlank()) append(" • $driveBadgeText")
                    else append(" • FG OPP ${100 - fgThresholdYardLine}")
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.90f),
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .background(Color.Black.copy(alpha = 0.52f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
            Text(
                text = windArrow,
                style = MaterialTheme.typography.labelSmall,
                color = TacticalAmber,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .background(Color.Black.copy(alpha = 0.60f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
    }
}

/**
 * [W006.5] Radial Circular Progress Gauge Ring replacing plain percentage text with broadcast graphics.
 */
@Composable
fun VisualGaugeRing(
    valueText: String,
    caption: String,
    progressFraction: Float,
    ringColor: Color,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val clamped = progressFraction.coerceIn(0.02f, 1.0f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 5.5.dp.toPx()
                drawArc(
                    color = ringColor.copy(alpha = 0.18f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = HudMutedText,
            maxLines = 1
        )
    }
}

/**
 * [W006.5] Visual Horizontal Stat / Cap / NIL Progress Bar for Player Trading Cards & Dynasty Budgets.
 */
@Composable
fun VisualStatBar(
    label: String,
    valueLabel: String,
    fraction: Float,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0.03f, 1.0f)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = HudMutedText)
            Text(text = valueLabel, style = MaterialTheme.typography.labelSmall, color = barColor, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.10f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
    }
}

/**
 * [W006.5] Miniature X's & O's Defensive Coverage Shell Diagram rendered directly inside each Shell tile
 * so the coach visually recognizes 2-High Domes, 1-High Cover 3, Quarters, and Cover 0 Blitz Arrows at a glance!
 */
@Composable
fun CoverageShellDiagramCanvas(
    shell: CoverageShell,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val deepZoneColor = if (isSelected) MaddenElectricBlue else MaddenElectricBlue.copy(alpha = 0.72f)
    val underZoneColor = TacticalAmber.copy(alpha = 0.75f)
    val blitzColor = AlertCrimson

    Canvas(
        modifier = modifier
            .size(width = 58.dp, height = 34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF071A12))
    ) {
        val w = size.width
        val h = size.height
        // Line of Scrimmage near bottom
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = Offset(4f, h * 0.80f),
            end = Offset(w - 4f, h * 0.80f),
            strokeWidth = 1.5f
        )

        fun drawDeepDome(cx: Float, cy: Float, rx: Float, ry: Float, col: Color = deepZoneColor) {
            drawOval(
                color = col.copy(alpha = 0.35f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f)
            )
            drawOval(
                color = col,
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 1.8f)
            )
        }

        fun drawUnderDot(cx: Float, cy: Float, col: Color = underZoneColor) {
            drawCircle(color = col, radius = 3.2f, center = Offset(cx, cy))
        }

        fun drawBlitzArrow(x: Float) {
            drawLine(
                color = blitzColor,
                start = Offset(x, h * 0.42f),
                end = Offset(x, h * 0.90f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            drawCircle(color = blitzColor, radius = 3.2f, center = Offset(x, h * 0.90f))
        }

        when (shell) {
            CoverageShell.COVER_2 -> {
                drawDeepDome(w * 0.27f, h * 0.26f, w * 0.21f, h * 0.18f)
                drawDeepDome(w * 0.73f, h * 0.26f, w * 0.21f, h * 0.18f)
                listOf(0.14f, 0.32f, 0.50f, 0.68f, 0.86f).forEach { drawUnderDot(w * it, h * 0.58f) }
            }
            CoverageShell.COVER_3_SKY -> {
                drawDeepDome(w * 0.20f, h * 0.25f, w * 0.15f, h * 0.17f)
                drawDeepDome(w * 0.50f, h * 0.22f, w * 0.16f, h * 0.18f)
                drawDeepDome(w * 0.80f, h * 0.25f, w * 0.15f, h * 0.17f)
                listOf(0.18f, 0.40f, 0.60f, 0.82f).forEach { drawUnderDot(w * it, h * 0.58f) }
            }
            CoverageShell.COVER_4_QUARTERS -> {
                listOf(0.16f, 0.39f, 0.61f, 0.84f).forEach {
                    drawDeepDome(w * it, h * 0.25f, w * 0.10f, h * 0.17f)
                }
                listOf(0.28f, 0.50f, 0.72f).forEach { drawUnderDot(w * it, h * 0.58f) }
            }
            CoverageShell.MATCH_PALMS -> {
                drawDeepDome(w * 0.28f, h * 0.25f, w * 0.18f, h * 0.16f, CfbEmerald)
                drawDeepDome(w * 0.72f, h * 0.25f, w * 0.18f, h * 0.16f, CfbEmerald)
                listOf(0.16f, 0.38f, 0.62f, 0.84f).forEach {
                    drawRoundRect(
                        color = CfbEmerald,
                        topLeft = Offset(w * it - 3f, h * 0.52f),
                        size = Size(6f, 6f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
            CoverageShell.MAN_COVER_1 -> {
                drawDeepDome(w * 0.50f, h * 0.22f, w * 0.22f, h * 0.17f)
                listOf(0.15f, 0.32f, 0.50f, 0.68f, 0.85f).forEach { fx ->
                    drawLine(
                        color = TacticalAmber,
                        start = Offset(w * fx, h * 0.48f),
                        end = Offset(w * fx, h * 0.76f),
                        strokeWidth = 2f
                    )
                }
            }
            CoverageShell.COVER_0_BLITZ -> {
                listOf(0.20f, 0.38f, 0.50f, 0.62f, 0.80f).forEach { drawBlitzArrow(w * it) }
            }
            CoverageShell.ZONE_FIRE_BLITZ -> {
                drawDeepDome(w * 0.22f, h * 0.25f, w * 0.14f, h * 0.16f)
                drawDeepDome(w * 0.50f, h * 0.22f, w * 0.15f, h * 0.17f)
                drawDeepDome(w * 0.78f, h * 0.25f, w * 0.14f, h * 0.16f)
                drawBlitzArrow(w * 0.18f)
                drawBlitzArrow(w * 0.44f)
                drawUnderDot(w * 0.66f, h * 0.58f)
            }
            CoverageShell.RED_ZONE_BRACKET -> {
                listOf(0.22f, 0.50f, 0.78f).forEach { fx ->
                    drawRoundRect(
                        color = AlertCrimson.copy(alpha = 0.35f),
                        topLeft = Offset(w * fx - 8f, h * 0.32f),
                        size = Size(16f, 16f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        color = AlertCrimson,
                        topLeft = Offset(w * fx - 8f, h * 0.32f),
                        size = Size(16f, 16f),
                        cornerRadius = CornerRadius(3f, 3f),
                        style = Stroke(width = 1.6f)
                    )
                }
            }
        }
    }
}
