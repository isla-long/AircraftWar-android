package edu.hitsz.aircraftwar.model

data class CustomGameConfig(
    val presetLevel: Int,
    val heroHp: Int,
    val enemyLimit: Int,
    val spawnIntervalTicks: Int,
    val bossEnabled: Boolean,
    val bossScore: Int
) {
    fun toDifficultyConfig(): DifficultyConfig =
        DifficultyRepository.getByLevel(presetLevel).copy(
            enemyMaxNumber = enemyLimit,
            enemySpawnCycle = spawnIntervalTicks.toDouble(),
            allowBoss = bossEnabled,
            bossPoint = bossScore
        )

    companion object {
        const val RANK_DIFFICULTY = 6

        val HERO_HP_RANGE = 200..2000
        val ENEMY_LIMIT_RANGE = 1..12
        val SPAWN_INTERVAL_RANGE = 6..40
        val BOSS_SCORE_RANGE = 50..600

        fun fromPreset(level: Int): CustomGameConfig {
            val preset = DifficultyRepository.getByLevel(level)
            return CustomGameConfig(
                presetLevel = preset.level,
                heroHp = GameConstants.DEFAULT_HERO_HP,
                enemyLimit = preset.enemyMaxNumber,
                spawnIntervalTicks = preset.enemySpawnCycle.toInt(),
                bossEnabled = preset.allowBoss,
                bossScore = preset.bossPoint
            )
        }
    }
}
