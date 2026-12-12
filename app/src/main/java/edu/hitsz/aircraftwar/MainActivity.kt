package edu.hitsz.aircraftwar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import edu.hitsz.aircraftwar.audio.GameAudioCoordinator
import edu.hitsz.aircraftwar.audio.MusicPlayerManager
import edu.hitsz.aircraftwar.audio.SoundPoolManager
import edu.hitsz.aircraftwar.data.CustomGameConfigStore
import edu.hitsz.aircraftwar.data.dao.GradeDao
import edu.hitsz.aircraftwar.data.dao.GradeDaoSqliteImpl
import edu.hitsz.aircraftwar.data.db.RankDbHelper
import edu.hitsz.aircraftwar.model.CustomGameConfig
import edu.hitsz.aircraftwar.network.CloudSubmission
import edu.hitsz.aircraftwar.network.NetworkEndpoint
import edu.hitsz.aircraftwar.ui.screen.BattleSessionScreen
import edu.hitsz.aircraftwar.ui.screen.CloudRankScreen
import edu.hitsz.aircraftwar.ui.screen.CustomGameScreen
import edu.hitsz.aircraftwar.ui.screen.GameScreen
import edu.hitsz.aircraftwar.ui.screen.HomeScreen
import edu.hitsz.aircraftwar.ui.screen.OnlineLobbyScreen
import edu.hitsz.aircraftwar.ui.screen.RankScreen
import edu.hitsz.aircraftwar.ui.theme.AircraftWarTheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private sealed interface AppScreen {
    data object Home : AppScreen
    data object CustomSetup : AppScreen
    data class Game(val difficulty: Int, val customConfig: CustomGameConfig? = null) : AppScreen
    data class Rank(val difficultyFilter: Int? = null) : AppScreen
    data object OnlineLobby : AppScreen
    data object Battle : AppScreen
    data class CloudRank(val submission: CloudSubmission? = null) : AppScreen
}

class MainActivity : ComponentActivity() {

    private lateinit var musicManager: MusicPlayerManager
    private lateinit var soundPoolManager: SoundPoolManager
    private lateinit var audioCoordinator: GameAudioCoordinator
    private lateinit var dbHelper: RankDbHelper
    private lateinit var gradeDao: GradeDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        musicManager = MusicPlayerManager(this)
        soundPoolManager = SoundPoolManager(this)
        audioCoordinator = GameAudioCoordinator(musicManager, soundPoolManager)
        dbHelper = RankDbHelper(this)
        gradeDao = GradeDaoSqliteImpl(dbHelper)
        val customConfigStore = CustomGameConfigStore(this)

        setContent {
            AircraftWarTheme {
                var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Home) }
                var playerName by remember { mutableStateOf("Player") }
                var selectedDifficulty by remember { mutableStateOf(2) }
                var musicEnabled by remember { mutableStateOf(true) }
                var customConfig by remember { mutableStateOf(customConfigStore.load()) }
                var endpoint by remember { mutableStateOf(NetworkEndpoint.load(this@MainActivity)) }

                fun updateAudio(enabled: Boolean) {
                    musicEnabled = enabled
                    audioCoordinator.setAudioEnabled(enabled)
                }

                fun useEndpoint(address: NetworkEndpoint, next: AppScreen) {
                    address.save(this@MainActivity)
                    endpoint = address
                    currentScreen = next
                }

                val lightBars = currentScreen !is AppScreen.Game && currentScreen != AppScreen.Battle
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = lightBars
                        isAppearanceLightNavigationBars = lightBars
                    }
                }

                when (val screen = currentScreen) {
                    is AppScreen.Home -> {
                        HomeScreen(
                            playerName = playerName,
                            onPlayerNameChange = { playerName = it },
                            selectedDifficulty = selectedDifficulty,
                            onSelectDifficulty = { selectedDifficulty = it },
                            musicEnabled = musicEnabled,
                            onToggleMusic = ::updateAudio,
                            onStartGame = {
                                currentScreen = AppScreen.Game(selectedDifficulty)
                            },
                            onOpenLeaderboard = {
                                currentScreen = AppScreen.Rank(null)
                            },
                            onOpenCustomConfig = {
                                currentScreen = AppScreen.CustomSetup
                            },
                            onOpenOnline = { currentScreen = AppScreen.OnlineLobby }
                        )
                    }

                    is AppScreen.CustomSetup -> {
                        val config = customConfig ?: CustomGameConfig.fromPreset(selectedDifficulty)

                        fun finishSetup(nextScreen: AppScreen) {
                            customConfigStore.save(config)
                            customConfig = config
                            currentScreen = nextScreen
                        }

                        CustomGameScreen(
                            config = config,
                            onConfigChange = { customConfig = it },
                            onBackHome = { finishSetup(AppScreen.Home) },
                            onStartGame = { finishSetup(AppScreen.Game(config.presetLevel, config)) }
                        )
                    }

                    is AppScreen.Game -> {
                        GameScreen(
                            difficulty = screen.difficulty,
                            customConfig = screen.customConfig,
                            initialPlayerName = playerName,
                            musicEnabled = musicEnabled,
                            onToggleMusic = ::updateAudio,
                            audioCoordinator = audioCoordinator,
                            musicManager = musicManager,
                            onSaveScoreAndGoRank = { name, score, diff ->
                                val now = LocalDateTime.now()
                                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                                val rankDifficulty =
                                    if (screen.customConfig == null) diff else CustomGameConfig.RANK_DIFFICULTY
                                gradeDao.addGrade(name, score, rankDifficulty, now)
                                currentScreen = AppScreen.Rank(rankDifficulty)
                            },
                            onExitToHome = {
                                currentScreen = AppScreen.Home
                            },
                            onOpenCloudRank = { name, score, diff ->
                                val rankDifficulty =
                                    if (screen.customConfig == null) diff else CustomGameConfig.RANK_DIFFICULTY
                                currentScreen = AppScreen.CloudRank(CloudSubmission(name.ifBlank { "Player" }, score, rankDifficulty))
                            }
                        )
                    }

                    is AppScreen.Rank -> {
                        RankScreen(
                            gradeDao = gradeDao,
                            initialDifficultyFilter = screen.difficultyFilter,
                            onBackHome = {
                                currentScreen = AppScreen.Home
                            }
                        )
                    }

                    AppScreen.OnlineLobby -> OnlineLobbyScreen(
                        endpoint = endpoint,
                        onBattle = { useEndpoint(it, AppScreen.Battle) },
                        onCloudRank = { useEndpoint(it, AppScreen.CloudRank()) },
                        onBack = { currentScreen = AppScreen.Home }
                    )

                    AppScreen.Battle -> BattleSessionScreen(
                        endpoint = endpoint,
                        name = playerName,
                        onExit = { currentScreen = AppScreen.OnlineLobby }
                    ) { match, reportProgress ->
                        GameScreen(
                            difficulty = match.difficulty,
                            initialPlayerName = playerName,
                            musicEnabled = musicEnabled,
                            onToggleMusic = ::updateAudio,
                            audioCoordinator = audioCoordinator,
                            musicManager = musicManager,
                            onExitToHome = { currentScreen = AppScreen.OnlineLobby },
                            battle = match,
                            reportBattleProgress = reportProgress,
                            onOpenCloudRank = { name, score, difficulty ->
                                currentScreen = AppScreen.CloudRank(
                                    CloudSubmission(name.ifBlank { "Player" }, score, difficulty)
                                )
                            }
                        )
                    }

                    is AppScreen.CloudRank -> CloudRankScreen(
                        endpoint = endpoint,
                        submission = screen.submission,
                        onBack = { currentScreen = AppScreen.OnlineLobby }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        musicManager.release()
        soundPoolManager.release()
        dbHelper.close()
    }
}
