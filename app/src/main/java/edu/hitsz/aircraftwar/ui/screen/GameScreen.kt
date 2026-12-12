package edu.hitsz.aircraftwar.ui.screen

import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import edu.hitsz.aircraftwar.R
import edu.hitsz.aircraftwar.audio.GameAudioCoordinator
import edu.hitsz.aircraftwar.audio.MusicPlayerManager
import edu.hitsz.aircraftwar.game.engine.AircraftWarEngine
import edu.hitsz.aircraftwar.model.CustomGameConfig
import edu.hitsz.aircraftwar.model.GameConstants
import edu.hitsz.aircraftwar.model.SpriteSize
import edu.hitsz.aircraftwar.model.SpriteType
import edu.hitsz.aircraftwar.network.BattleOutcome
import edu.hitsz.aircraftwar.network.BattleState
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val FrozenSpriteTint = ColorFilter.tint(Color(0x83B8EDFF), BlendMode.SrcAtop)

private class SpriteAssetCache(context: Context, difficulty: Int) {
    private val opts = BitmapFactory.Options().apply { inScaled = false }

    val background: ImageBitmap
    val sprites: Map<SpriteType, ImageBitmap>
    val sizes: Map<SpriteType, SpriteSize>

    init {
        val res = context.resources
        background = BitmapFactory.decodeResource(res, sceneBackground(difficulty), opts).asImageBitmap()

        val rawMap = mapOf(
            SpriteType.HERO to R.drawable.hero,
            SpriteType.MOB_ENEMY to R.drawable.mob,
            SpriteType.ELITE_ENEMY to R.drawable.elite,
            SpriteType.ELITE_PLUS_ENEMY to R.drawable.elite_plus,
            SpriteType.ELITE_PRO_ENEMY to R.drawable.elite_pro,
            SpriteType.BOSS_ENEMY to R.drawable.boss,
            SpriteType.HERO_BULLET to R.drawable.bullet_hero,
            SpriteType.ENEMY_BULLET to R.drawable.bullet_enemy,
            SpriteType.PROP_BLOOD to R.drawable.prop_blood,
            SpriteType.PROP_BOMB to R.drawable.prop_bomb,
            SpriteType.PROP_BULLET to R.drawable.prop_bullet,
            SpriteType.PROP_BULLET_PLUS to R.drawable.prop_bullet_plus,
            SpriteType.PROP_FREEZE to R.drawable.prop_freeze
        )

        val spriteMutable = mutableMapOf<SpriteType, ImageBitmap>()
        val sizeMutable = mutableMapOf<SpriteType, SpriteSize>()
        rawMap.forEach { (type, resId) ->
            val bmp = BitmapFactory.decodeResource(res, resId, opts)
            spriteMutable[type] = bmp.asImageBitmap()
            sizeMutable[type] = SpriteSize(bmp.width, bmp.height)
        }
        sprites = spriteMutable
        sizes = sizeMutable
    }

    fun sizeOf(type: SpriteType): SpriteSize = sizes[type] ?: SpriteSize(48, 48)
}

@Composable
internal fun GameScreen(
    difficulty: Int,
    initialPlayerName: String,
    musicEnabled: Boolean,
    onToggleMusic: (Boolean) -> Unit,
    audioCoordinator: GameAudioCoordinator,
    musicManager: MusicPlayerManager,
    onExitToHome: () -> Unit,
    onSaveScoreAndGoRank: ((name: String, score: Int, difficulty: Int) -> Unit)? = null,
    customConfig: CustomGameConfig? = null,
    battle: BattleState.Match? = null,
    reportBattleProgress: ((Int, Boolean) -> Unit)? = null,
    onOpenCloudRank: ((String, Int, Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val assets = remember(difficulty) { SpriteAssetCache(context, difficulty) }

    var gameSessionKey by remember { mutableStateOf(0) }
    var playerName by remember { mutableStateOf(initialPlayerName) }
    var manualPaused by remember { mutableStateOf(false) }

    val engine = remember(difficulty, gameSessionKey, customConfig) {
        AircraftWarEngine(
            difficultyLevel = difficulty,
            spriteSizeProvider = assets::sizeOf,
            audioListener = audioCoordinator,
            onGameOver = { _, _ -> },
            customConfig = customConfig
        )
    }
    var uiState by remember(engine) { mutableStateOf(engine.buildUiState()) }

    LaunchedEffect(uiState.score, uiState.isGameOver) {
        reportBattleProgress?.invoke(uiState.score, uiState.isGameOver)
    }

    fun setManualPause(paused: Boolean) {
        manualPaused = paused
        engine.setPaused(paused)
        if (paused) musicManager.pauseAll() else musicManager.resumeCurrent()
    }

    BackHandler(enabled = !manualPaused && !uiState.isGameOver) {
        setManualPause(true)
    }

    DisposableEffect(lifecycleOwner, engine) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    engine.setPaused(true)
                    musicManager.pauseAll()
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (!manualPaused && !uiState.isGameOver) {
                        engine.setPaused(false)
                        musicManager.resumeCurrent()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            musicManager.stopAll()
        }
    }

    LaunchedEffect(engine) {
        while (isActive) {
            uiState = engine.tickFrame()
            if (uiState.isGameOver && uiState.combatEffects.isEmpty()) break
            delay(GameConstants.TICK_INTERVAL_MS)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(engine) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val scaleX = GameConstants.WORLD_WIDTH / size.width.toFloat()
                        val scaleY = GameConstants.WORLD_HEIGHT / size.height.toFloat()
                        engine.moveHeroBy(dragAmount.x * scaleX, dragAmount.y * scaleY)
                    }
                }
        ) {
            val scaleX = size.width / GameConstants.WORLD_WIDTH
            val scaleY = size.height / GameConstants.WORLD_HEIGHT
            val backgroundOffset = (uiState.backgroundOffsetY * scaleY).roundToInt()
            val canvasSize = IntSize(size.width.roundToInt(), size.height.roundToInt())

            drawImage(
                image = assets.background,
                dstOffset = IntOffset(0, backgroundOffset - canvasSize.height),
                dstSize = canvasSize
            )
            drawImage(
                image = assets.background,
                dstOffset = IntOffset(0, backgroundOffset),
                dstSize = canvasSize
            )

            fun drawSprite(x: Float, y: Float, type: SpriteType, frozen: Boolean = false) {
                val image = assets.sprites[type] ?: return
                val spriteSize = assets.sizeOf(type)
                val width = (spriteSize.width * scaleX).roundToInt().coerceAtLeast(1)
                val height = (spriteSize.height * scaleY).roundToInt().coerceAtLeast(1)
                val left = (x * scaleX - width / 2f).roundToInt()
                val top = (y * scaleY - height / 2f).roundToInt()

                drawImage(
                    image = image,
                    dstOffset = IntOffset(left, top),
                    dstSize = IntSize(width, height),
                    colorFilter = if (frozen) FrozenSpriteTint else null
                )
            }

            uiState.enemyBullets.forEach { drawSprite(it.x, it.y, it.spriteType, it.isFrozen) }
            uiState.heroBullets.forEach { drawSprite(it.x, it.y, it.spriteType) }
            uiState.enemies.forEach { drawSprite(it.x, it.y, it.spriteType, it.isFrozen) }
            uiState.props.forEach { drawSprite(it.x, it.y, it.spriteType) }
            drawSprite(uiState.hero.x, uiState.hero.y, uiState.hero.spriteType)
            uiState.combatEffects.forEach { drawCombatEffect(it, scaleX, scaleY) }
        }

        GameHud(
            score = uiState.score,
            hp = uiState.hp,
            maxHp = uiState.maxHp,
            difficulty = difficulty,
            isCustomGame = customConfig != null,
            bossHealth = uiState.bossHpRatio.takeIf { uiState.bossActive },
            musicEnabled = musicEnabled,
            onToggleMusic = { onToggleMusic(!musicEnabled) },
            onPause = { setManualPause(true) },
            battle = battle
        )
    }

    if (uiState.isGameOver && battle != null) {
        GameDialog(onDismiss = onExitToHome) {
            val result = when (battle.outcome) {
                BattleOutcome.WIN -> "对战获胜"
                BattleOutcome.LOSE -> "对战落败"
                BattleOutcome.DRAW -> "对战平局"
                null -> "等待对手结束"
            }
            HudText(result, MaterialTheme.typography.headlineMedium)
            HudText(
                "我的分数 ${if (battle.outcome == null) uiState.score else battle.yourScore}",
                MaterialTheme.typography.titleMedium
            )
            HudText("${battle.opponentName}  ${battle.opponentScore} 分", MaterialTheme.typography.titleMedium)
            if (battle.outcome != null && onOpenCloudRank != null) {
                GameAction("上传云榜") { onOpenCloudRank(initialPlayerName, battle.yourScore, difficulty) }
            }
            GameAction(if (battle.outcome == null) "退出对战" else "返回联机大厅", onExitToHome)
        }
    } else if (uiState.isGameOver) {
        GameDialog(onDismiss = onExitToHome) {
            HudText("游戏结束", MaterialTheme.typography.titleMedium)
            HudText("${uiState.score} 分", MaterialTheme.typography.headlineLarge)
            TextField(
                value = playerName,
                onValueChange = { playerName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { HudText("排行榜代号", MaterialTheme.typography.labelMedium) },
                singleLine = true,
                textStyle = hudTextStyle(MaterialTheme.typography.bodyLarge),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedIndicatorColor = Color.White,
                    unfocusedIndicatorColor = Color.White.copy(alpha = 0.72f),
                    cursorColor = Color.White
                )
            )
            if (onSaveScoreAndGoRank != null) {
                GameAction("保存并查看排行") {
                    onSaveScoreAndGoRank(playerName.ifBlank { "Player" }, uiState.score, difficulty)
                }
            }
            if (onOpenCloudRank != null) {
                GameAction("上传云榜") { onOpenCloudRank(playerName, uiState.score, difficulty) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                GameAction("再玩一次") {
                    manualPaused = false
                    gameSessionKey++
                }
                GameAction("返回首页", onExitToHome)
            }
        }
    } else if (manualPaused) {
        GameDialog(onDismiss = { setManualPause(false) }) {
            HudText("游戏暂停", MaterialTheme.typography.headlineLarge)
            GameAction("继续游戏") { setManualPause(false) }
            GameAction(if (battle == null) "返回首页" else "退出对战", onExitToHome)
        }
    }
}

@Composable
internal fun GameAction(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(
            text,
            style = hudTextStyle(MaterialTheme.typography.titleMedium),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GameDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
        }

        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}
