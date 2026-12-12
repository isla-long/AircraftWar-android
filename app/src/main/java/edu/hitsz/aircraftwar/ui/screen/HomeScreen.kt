package edu.hitsz.aircraftwar.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.hitsz.aircraftwar.R
import edu.hitsz.aircraftwar.model.DifficultyConfig
import edu.hitsz.aircraftwar.model.DifficultyRepository
import edu.hitsz.aircraftwar.ui.theme.MonoPalette

@Composable
fun HomeScreen(
    playerName: String,
    onPlayerNameChange: (String) -> Unit,
    selectedDifficulty: Int,
    onSelectDifficulty: (Int) -> Unit,
    musicEnabled: Boolean,
    onToggleMusic: (Boolean) -> Unit,
    onStartGame: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenCustomConfig: () -> Unit,
    onOpenOnline: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoPalette.PaperWhite)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 14.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                HomeHeader(onOpenLeaderboard)
                FlightPreview(selectedDifficulty)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = playerName,
                        onValueChange = onPlayerNameChange,
                        modifier = Modifier.weight(1f),
                        label = { Text("name") },
                        leadingIcon = { Icon(Icons.Default.PersonOutline, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        shape = MaterialTheme.shapes.medium,
                        colors = monoFieldColors()
                    )
                    val audioBackground by animateColorAsState(
                        if (musicEnabled) MonoPalette.InkBlack else MonoPalette.PureWhite,
                        label = "audio background"
                    )
                    val audioForeground by animateColorAsState(
                        if (musicEnabled) MonoPalette.PureWhite else MonoPalette.InkBlack,
                        label = "audio icon"
                    )
                    IconToggleButton(
                        checked = musicEnabled,
                        onCheckedChange = onToggleMusic,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(audioBackground)
                            .border(MonoBorder, CircleShape)
                            .semantics { stateDescription = if (musicEnabled) "已开启" else "已关闭" }
                    ) {
                        Icon(
                            if (musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                            contentDescription = "游戏音频",
                            tint = audioForeground
                        )
                    }
                }

                DifficultyPicker(selectedDifficulty, onSelectDifficulty)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCustomConfig,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        border = MonoBorder
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("自定义对局")
                    }
                    OutlinedButton(
                        onClick = onOpenOnline,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        border = MonoBorder
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("联机大厅")
                    }
                }
            }

            Surface(color = MonoPalette.PaperWhite) {
                MonoActionButton(
                    onClick = {
                        focusManager.clearFocus()
                        onStartGame()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp)
                        .heightIn(min = 60.dp)
                ) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("开始游戏", style = MaterialTheme.typography.titleMedium)
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(onOpenLeaderboard: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(38.dp).background(MonoPalette.InkBlack, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Flight, null, Modifier.size(21.dp), tint = MonoPalette.PureWhite)
        }
        Text(
            "AIRCRAFT WAR",
            modifier = Modifier.weight(1f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp
        )
        OutlinedButton(
            onClick = onOpenLeaderboard,
            modifier = Modifier.heightIn(min = 48.dp),
            border = MonoBorder
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("排行榜")
        }
    }
}

@Composable
private fun FlightPreview(difficulty: Int) {
    val hover by rememberInfiniteTransition(label = "aircraft preview").animateFloat(
        initialValue = -3f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(1900), RepeatMode.Reverse),
        label = "aircraft height"
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MonoPalette.InkBlack,
        contentColor = MonoPalette.PureWhite
    ) {
        Box {
            Crossfade(
                targetState = difficulty,
                modifier = Modifier.matchParentSize(),
                animationSpec = tween(300),
                label = "scene preview"
            ) { level ->
                Image(
                    painter = painterResource(sceneBackground(level)),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Canvas(Modifier.matchParentSize()) {
                val center = Offset(size.width * 0.76f, size.height * 0.48f)
                val radius = size.minDimension * 0.44f

                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color(0xDF11161D),
                        0.50f to Color(0xAA11161D),
                        1f to Color(0x1811161D)
                    )
                )
                for (ring in 1..3) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        radius = radius * ring / 3,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                drawArc(
                    color = Color.White.copy(alpha = 0.36f),
                    startAngle = 209f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = center - Offset(radius, radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 7f)))
                )
                drawLine(
                    Color.White.copy(alpha = 0.11f),
                    Offset(center.x, 0f),
                    Offset(center.x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    Color.White.copy(alpha = 0.11f),
                    Offset(center.x - radius * 1.15f, center.y),
                    Offset(size.width, center.y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 204.dp)
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "飞机大战",
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp)
                    )
                    Text(
                        "",
                        color = MonoPalette.BorderGray,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Image(
                    painter = painterResource(R.drawable.hero),
                    contentDescription = null,
                    modifier = Modifier
                        .weight(0.85f)
                        .height(124.dp)
                        .graphicsLayer {
                            translationY = hover.dp.toPx()
                            rotationZ = -12f
                        }
                )
            }
        }
    }
}

@Composable
internal fun DifficultyPicker(
    selectedDifficulty: Int,
    onSelectDifficulty: (Int) -> Unit,
    presetMode: Boolean = false
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MonoPalette.PureWhite,
        border = MonoBorder
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (presetMode) "难度预设" else "游戏难度",
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MonoPalette.SubtleGray, MaterialTheme.shapes.medium)
                    .padding(4.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                DifficultyRepository.configs.forEach { config ->
                    DifficultyOption(
                        config = config,
                        selected = config.level == selectedDifficulty,
                        onClick = { onSelectDifficulty(config.level) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (presetMode) {
                Text(
                    "切换预设会重置下方参数。",
                    color = MonoPalette.MutedGray,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                AnimatedContent(
                    targetState = DifficultyRepository.getByLevel(selectedDifficulty),
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(110)) },
                    label = "difficulty details"
                ) { config ->
                    Text(
                        text = config.subtitle,
                        modifier = Modifier.fillMaxWidth(),
                        color = MonoPalette.MutedGray,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun DifficultyOption(
    config: DifficultyConfig,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val background by animateColorAsState(
        if (selected) MonoPalette.InkBlack else MonoPalette.SubtleGray,
        label = "difficulty selection"
    )
    val foreground by animateColorAsState(
        if (selected) MonoPalette.PureWhite else MonoPalette.InkBlack,
        label = "difficulty text"
    )
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(background)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("LV.${config.level}", style = MaterialTheme.typography.labelSmall, color = foreground)
        Text(config.label, style = MaterialTheme.typography.labelLarge, color = foreground)
    }
}
