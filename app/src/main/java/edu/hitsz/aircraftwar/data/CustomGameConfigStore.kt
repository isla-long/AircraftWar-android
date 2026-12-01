package edu.hitsz.aircraftwar.data

import android.content.Context
import androidx.core.content.edit
import edu.hitsz.aircraftwar.model.CustomGameConfig

internal class CustomGameConfigStore(context: Context) {
    private val preferences = context.getSharedPreferences("custom_game", Context.MODE_PRIVATE)

    fun load(): CustomGameConfig? {
        if (!preferences.contains("preset_level")) return null
        val defaults = CustomGameConfig.fromPreset(preferences.getInt("preset_level", 2))
        return defaults.copy(
            heroHp = preferences.getInt("hero_hp", defaults.heroHp)
                .coerceIn(CustomGameConfig.HERO_HP_RANGE),
            enemyLimit = preferences.getInt("enemy_limit", defaults.enemyLimit)
                .coerceIn(CustomGameConfig.ENEMY_LIMIT_RANGE),
            spawnIntervalTicks = preferences.getInt("spawn_ticks", defaults.spawnIntervalTicks)
                .coerceIn(CustomGameConfig.SPAWN_INTERVAL_RANGE),
            bossEnabled = preferences.getBoolean("boss_enabled", defaults.bossEnabled),
            bossScore = preferences.getInt("boss_score", defaults.bossScore)
                .coerceIn(CustomGameConfig.BOSS_SCORE_RANGE)
        )
    }

    fun save(config: CustomGameConfig) {
        preferences.edit {
            putInt("preset_level", config.presetLevel)
            putInt("hero_hp", config.heroHp)
            putInt("enemy_limit", config.enemyLimit)
            putInt("spawn_ticks", config.spawnIntervalTicks)
            putBoolean("boss_enabled", config.bossEnabled)
            putInt("boss_score", config.bossScore)
        }
    }
}
