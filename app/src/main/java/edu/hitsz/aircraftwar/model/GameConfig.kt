package edu.hitsz.aircraftwar.model

/**
 * 对应原项目 src/edu/hitsz/application/difficulty-config
 * 逻辑坐标系保持 512 x 768，渲染时等比适配 Android 屏幕
 */
object GameConstants {
    const val WORLD_WIDTH = 512f
    const val WORLD_HEIGHT = 768f
    const val TICK_INTERVAL_MS = 40L
    const val DEFAULT_HERO_HP = 1000
}

data class DifficultyConfig(
    val level: Int,
    val label: String,
    val subtitle: String,
    val enemyMaxNumber: Int,
    val mobProb: Double,
    val eliteProb: Double,
    val elitePlusProb: Double,
    val eliteProProb: Double,
    val shootCycle: Double,
    val enemySpawnCycle: Double,
    val bossPoint: Int,
    val allowBoss: Boolean,
    val allowBossHpUp: Boolean
)

object DifficultyRepository {
    val configs: List<DifficultyConfig> = listOf(
        DifficultyConfig(
            level = 1,
            label = "简单",
            subtitle = "无 Boss · 节奏舒缓 · 适合入门",
            enemyMaxNumber = 3,
            mobProb = 0.70,
            eliteProb = 0.15,
            elitePlusProb = 0.10,
            eliteProProb = 0.05,
            shootCycle = 20.0,
            enemySpawnCycle = 20.0,
            bossPoint = 200,
            allowBoss = false,
            allowBossHpUp = false
        ),
        DifficultyConfig(
            level = 2,
            label = "普通",
            subtitle = "固定 Boss · 敌机随时间小幅加速",
            enemyMaxNumber = 5,
            mobProb = 0.60,
            eliteProb = 0.20,
            elitePlusProb = 0.15,
            eliteProProb = 0.05,
            shootCycle = 15.0,
            enemySpawnCycle = 15.0,
            bossPoint = 200,
            allowBoss = true,
            allowBossHpUp = false
        ),
        DifficultyConfig(
            level = 3,
            label = "困难",
            subtitle = "Boss 血量递增 · 弹幕与刷新持续加快",
            enemyMaxNumber = 5,
            mobProb = 0.50,
            eliteProb = 0.25,
            elitePlusProb = 0.15,
            eliteProProb = 0.10,
            shootCycle = 13.0,
            enemySpawnCycle = 13.0,
            bossPoint = 150,
            allowBoss = true,
            allowBossHpUp = true
        ),
        DifficultyConfig(
            level = 4,
            label = "专家",
            subtitle = "高密度敌机 · 更快 Boss 阈值",
            enemyMaxNumber = 6,
            mobProb = 0.50,
            eliteProb = 0.25,
            elitePlusProb = 0.15,
            eliteProProb = 0.10,
            shootCycle = 12.0,
            enemySpawnCycle = 12.0,
            bossPoint = 150,
            allowBoss = true,
            allowBossHpUp = true
        ),
        DifficultyConfig(
            level = 5,
            label = "炼狱",
            subtitle = "极限火力密度 · 20% 精英 Pro 占比",
            enemyMaxNumber = 6,
            mobProb = 0.40,
            eliteProb = 0.20,
            elitePlusProb = 0.20,
            eliteProProb = 0.20,
            shootCycle = 10.0,
            enemySpawnCycle = 10.0,
            bossPoint = 150,
            allowBoss = true,
            allowBossHpUp = true
        )
    )

    fun getByLevel(level: Int): DifficultyConfig =
        configs.firstOrNull { it.level == level } ?: configs[1]
}
