package edu.hitsz.aircraftwar.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import edu.hitsz.aircraftwar.model.DifficultyRepository
import edu.hitsz.aircraftwar.network.BattleState

@Composable
internal fun GameHud(
    score: Int,
    hp: Int,
    maxHp: Int,
    difficulty: Int,
    isCustomGame: Boolean,
    bossHealth: Float?,
    musicEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onPause: () -> Unit,
    battle: BattleState.Match? = null
) {
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.align(Alignment.TopCenter)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    HudText(if (battle == null) "分数" else "我的分数", MaterialTheme.typography.labelSmall)
                    HudText(score.toString(), MaterialTheme.typography.headlineMedium)
                }
                Column(Modifier.widthIn(max = 180.dp), horizontalAlignment = Alignment.End) {
                    if (battle == null) {
                        HudText(if (isCustomGame) "自定义" else "LV.$difficulty", MaterialTheme.typography.titleMedium)
                        HudText(DifficultyRepository.getByLevel(difficulty).label, MaterialTheme.typography.labelSmall)
                    } else {
                        val label = if (battle.opponentDead) "对手已结束" else "对手"
                        HudText("$label · ${battle.opponentName}", MaterialTheme.typography.labelSmall, maxLines = 1)
                        HudText(battle.opponentScore.toString(), MaterialTheme.typography.headlineMedium)
                    }
                }
            }

            AnimatedVisibility(visible = bossHealth != null, enter = fadeIn(), exit = fadeOut()) {
                BossHealthBar(bossHealth ?: 0f)
            }
        }

        Row(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier.padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HudText("生命 $hp / $maxHp", MaterialTheme.typography.labelMedium)
                PlayerHealthBar(hp.toFloat() / maxHp.coerceAtLeast(1))
            }
            Row {
                HudIcon(
                    if (musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                    if (musicEnabled) "关闭音频" else "开启音频",
                    onToggleMusic
                )
                HudIcon(Icons.Default.Pause, "暂停游戏", onPause)
            }
        }
    }
}

@Composable
internal fun hudTextStyle(style: TextStyle): TextStyle = with(LocalDensity.current) {
    style.copy(
        color = Color.White,
        shadow = Shadow(Color.Black, Offset(0f, 1.dp.toPx()), 3.dp.toPx())
    )
}

@Composable
internal fun HudText(text: String, style: TextStyle, maxLines: Int = Int.MAX_VALUE) {
    Text(text, style = hudTextStyle(style), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun HudIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Box {
            Icon(icon, null, Modifier.size(25.dp).offset(x = 1.dp, y = 1.dp), tint = Color.Black)
            Icon(icon, description, Modifier.size(25.dp), tint = Color.White)
        }
    }
}

@Composable
private fun PlayerHealthBar(health: Float) {
    val target = health.coerceIn(0f, 1f)
    val fill by animateFloatAsState(target, tween(180), label = "player health")

    Canvas(
        Modifier.width(110.dp).height(6.dp).semantics {
            contentDescription = "生命值"
            progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f)
        }
    ) {
        val radius = CornerRadius(size.height / 2)
        val strokeWidth = 1.dp.toPx()
        val inset = Offset(strokeWidth, strokeWidth)
        drawRoundRect(Color.Black.copy(alpha = 0.8f), cornerRadius = radius, style = Stroke(strokeWidth * 2))
        drawRoundRect(Color.White, cornerRadius = radius, style = Stroke(strokeWidth))
        drawRoundRect(
            Color.White,
            topLeft = inset,
            size = Size((size.width - 2 * strokeWidth) * fill, size.height - 2 * strokeWidth),
            cornerRadius = radius
        )
    }
}

@Composable
private fun BossHealthBar(health: Float) {
    val target = health.coerceIn(0f, 1f)
    val fill by animateFloatAsState(target, tween(150), label = "boss health")
    val damageTrail by animateFloatAsState(target, tween(560, delayMillis = 140), label = "boss damage trail")

    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(0.94f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            HudText("首领战机", MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Canvas(
                Modifier.fillMaxWidth().height(10.dp).semantics {
                    contentDescription = "首领生命值"
                    progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f)
                }
            ) {
                val edge = Color(0xFFF6DFB6)
                val outline = Color(0xFF30201B)
                val tip = size.height * 0.7f
                val middle = size.height / 2
                val frame = Path().apply {
                    moveTo(0f, middle)
                    lineTo(tip, 0f)
                    lineTo(size.width - tip, 0f)
                    lineTo(size.width, middle)
                    lineTo(size.width - tip, size.height)
                    lineTo(tip, size.height)
                    close()
                }
                drawPath(frame, outline, style = Stroke(2.5.dp.toPx()))
                drawPath(frame, edge, style = Stroke(1.dp.toPx()))

                val barPosition = Offset(tip, 2.dp.toPx())
                val barSize = Size(size.width - 2 * tip, size.height - 4.dp.toPx())
                drawRect(Color(0xFFDEBCA3), barPosition, Size(barSize.width * damageTrail, barSize.height))
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFF6A56), Color(0xFFC72932)),
                        startY = barPosition.y,
                        endY = barPosition.y + barSize.height
                    ),
                    barPosition,
                    Size(barSize.width * fill, barSize.height)
                )
            }
        }
    }
}
