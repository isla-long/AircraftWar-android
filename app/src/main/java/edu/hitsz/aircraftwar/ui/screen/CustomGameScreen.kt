package edu.hitsz.aircraftwar.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import edu.hitsz.aircraftwar.model.CustomGameConfig
import edu.hitsz.aircraftwar.model.GameConstants
import edu.hitsz.aircraftwar.ui.theme.MonoPalette
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun CustomGameScreen(
    config: CustomGameConfig,
    onConfigChange: (CustomGameConfig) -> Unit,
    onBackHome: () -> Unit,
    onStartGame: () -> Unit
) {
    BackHandler(onBack = onBackHome)

    Surface(modifier = Modifier.fillMaxSize(), color = MonoPalette.PaperWhite) {
        Box(modifier = Modifier.safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxSize().padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedIconButton(onClick = onBackHome, border = MonoBorder) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "保存并返回首页")
                    }
                    TextButton(onClick = { onConfigChange(CustomGameConfig.fromPreset(config.presetLevel)) }) {
                        Text("恢复预设")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("自定义对局", style = MaterialTheme.typography.headlineLarge)

                    DifficultyPicker(
                        selectedDifficulty = config.presetLevel,
                        onSelectDifficulty = { level ->
                            if (config.presetLevel != level) {
                                onConfigChange(CustomGameConfig.fromPreset(level))
                            }
                        },
                        presetMode = true
                    )

                    ConfigCard("玩家战机") {
                        ConfigSlider(
                            label = "初始生命",
                            value = config.heroHp,
                            range = CustomGameConfig.HERO_HP_RANGE,
                            increment = 100,
                            onChange = { onConfigChange(config.copy(heroHp = it)) }
                        )
                    }

                    ConfigCard("敌机") {
                        ConfigSlider(
                            label = "普通敌机上限",
                            value = config.enemyLimit,
                            range = CustomGameConfig.ENEMY_LIMIT_RANGE,
                            displayedValue = "${config.enemyLimit} 架",
                            onChange = { onConfigChange(config.copy(enemyLimit = it)) }
                        )
                        HorizontalDivider(color = MonoPalette.SubtleGray)
                        ConfigSlider(
                            label = "刷新间隔",
                            value = config.spawnIntervalTicks,
                            range = CustomGameConfig.SPAWN_INTERVAL_RANGE,
                            displayedValue = String.format(
                                Locale.ROOT,
                                "%.2f 秒",
                                config.spawnIntervalTicks * GameConstants.TICK_INTERVAL_MS / 1000.0
                            ),
                            onChange = { onConfigChange(config.copy(spawnIntervalTicks = it)) }
                        )
                    }

                    ConfigCard("首领战机") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("启用首领", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = config.bossEnabled,
                                onCheckedChange = { onConfigChange(config.copy(bossEnabled = it)) },
                                modifier = Modifier.semantics { contentDescription = "启用首领" }
                            )
                        }
                        AnimatedVisibility(visible = config.bossEnabled) {
                            Column {
                                ConfigSlider(
                                    label = "出现分数间隔",
                                    value = config.bossScore,
                                    range = CustomGameConfig.BOSS_SCORE_RANGE,
                                    increment = 50,
                                    displayedValue = "${config.bossScore} 分",
                                    onChange = { onConfigChange(config.copy(bossScore = it)) }
                                )
                                Text(
                                    "每达到一次分数间隔，即可触发一架首领战机。",
                                    color = MonoPalette.MutedGray,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                MonoActionButton(
                    onClick = onStartGame,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp).heightIn(min = 60.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("开始自定义对局", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun ConfigCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MonoPalette.PureWhite,
        border = MonoBorder
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ConfigSlider(
    label: String,
    value: Int,
    range: IntRange,
    increment: Int = 1,
    displayedValue: String = value.toString(),
    onChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                displayedValue,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.labelLarge
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { proposed ->
                val next = range.first + ((proposed - range.first) / increment).roundToInt() * increment
                if (next != value) onChange(next)
            },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first) / increment - 1,
            colors = SliderDefaults.colors(
                inactiveTrackColor = MonoPalette.SubtleGray,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                stateDescription = displayedValue
            }
        )
    }
}
