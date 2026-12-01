package edu.hitsz.aircraftwar.game.engine

import androidx.compose.runtime.Immutable
import edu.hitsz.aircraftwar.audio.AudioEventListener
import edu.hitsz.aircraftwar.game.factory.BossEnemyFactory
import edu.hitsz.aircraftwar.game.factory.EliteEnemyFactory
import edu.hitsz.aircraftwar.game.factory.ElitePlusFactory
import edu.hitsz.aircraftwar.game.factory.EliteProFactory
import edu.hitsz.aircraftwar.game.factory.MobEnemyFactory
import edu.hitsz.aircraftwar.game.factory.PropSimpleFactory
import edu.hitsz.aircraftwar.game.observer.DefaultPropObserver
import edu.hitsz.aircraftwar.model.AbstractAircraft
import edu.hitsz.aircraftwar.model.BaseBullet
import edu.hitsz.aircraftwar.model.BossEnemy
import edu.hitsz.aircraftwar.model.CustomGameConfig
import edu.hitsz.aircraftwar.model.DifficultyConfig
import edu.hitsz.aircraftwar.model.DifficultyRepository
import edu.hitsz.aircraftwar.model.EliteEnemy
import edu.hitsz.aircraftwar.model.ElitePlusEnemy
import edu.hitsz.aircraftwar.model.EliteProEnemy
import edu.hitsz.aircraftwar.model.Enemy
import edu.hitsz.aircraftwar.model.GameConstants
import edu.hitsz.aircraftwar.model.GameContextActions
import edu.hitsz.aircraftwar.model.HeroAircraft
import edu.hitsz.aircraftwar.model.MobEnemy
import edu.hitsz.aircraftwar.model.Prop
import edu.hitsz.aircraftwar.model.PropBomb
import edu.hitsz.aircraftwar.model.PropBullet
import edu.hitsz.aircraftwar.model.PropBulletPlus
import edu.hitsz.aircraftwar.model.PropFreeze
import edu.hitsz.aircraftwar.model.SpriteSize
import edu.hitsz.aircraftwar.model.SpriteType
import kotlin.random.Random

@Immutable
data class RenderSprite(
    val x: Float,
    val y: Float,
    val spriteType: SpriteType,
    val isFrozen: Boolean = false
)

enum class CombatEffectType(val durationTicks: Int) {
    ENEMY_HIT(7),
    HERO_HIT(9),
    ENEMY_DESTROYED(13),
    BOSS_DESTROYED(19)
}

@Immutable
data class RenderCombatEffect(
    val x: Float,
    val y: Float,
    val type: CombatEffectType,
    val ageTicks: Int = 0
)

@Immutable
data class GameUiState(
    val score: Int = 0,
    val hp: Int = GameConstants.DEFAULT_HERO_HP,
    val maxHp: Int = GameConstants.DEFAULT_HERO_HP,
    val difficulty: Int = 2,
    val backgroundOffsetY: Float = 0f,
    val hero: RenderSprite = RenderSprite(
        GameConstants.WORLD_WIDTH / 2f,
        GameConstants.WORLD_HEIGHT - 96f,
        SpriteType.HERO
    ),
    val enemyBullets: List<RenderSprite> = emptyList(),
    val heroBullets: List<RenderSprite> = emptyList(),
    val enemies: List<RenderSprite> = emptyList(),
    val props: List<RenderSprite> = emptyList(),
    val combatEffects: List<RenderCombatEffect> = emptyList(),
    val bossActive: Boolean = false,
    val bossHpRatio: Float = 0f,
    val buffRemainingTicks: Int = 0,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false
)

/**
 * 模板方法模式：对应原项目 GameTemplate.java
 * 定义游戏主循环每一帧的固定执行骨架
 */
abstract class GameTemplate {
    fun step() {
        observerAddAction()
        enemyCreateAction()
        timeAction()
        shootAction()
        bulletsMoveAction()
        musicPlay()
        aircraftsMoveAction()
        crashCheckAction()
        postProcessAction()
        checkResultAction()
    }

    protected abstract fun observerAddAction()
    protected abstract fun enemyCreateAction()
    protected abstract fun timeAction()
    protected abstract fun shootAction()
    protected abstract fun bulletsMoveAction()
    protected abstract fun musicPlay()
    protected abstract fun aircraftsMoveAction()
    protected abstract fun crashCheckAction()
    protected abstract fun postProcessAction()
    protected abstract fun checkResultAction()
}

class AircraftWarEngine(
    difficultyLevel: Int,
    private val spriteSizeProvider: (SpriteType) -> SpriteSize,
    private val audioListener: AudioEventListener,
    private val onGameOver: (finalScore: Int, difficulty: Int) -> Unit,
    private val customConfig: CustomGameConfig? = null
) : GameTemplate(), GameContextActions {

    private val config: DifficultyConfig =
        customConfig?.toDifficultyConfig() ?: DifficultyRepository.getByLevel(difficultyLevel)
    private val observer = DefaultPropObserver()

    private val hero: HeroAircraft = HeroAircraft
    private val enemies = mutableListOf<Enemy>()
    private val heroBullets = mutableListOf<BaseBullet>()
    private val enemyBullets = mutableListOf<BaseBullet>()
    private val props = mutableListOf<Prop>()
    private val propToAdd = mutableListOf<Prop>()
    private val combatEffects = mutableListOf<RenderCombatEffect>()

    private var enemySpawnCycle = config.enemySpawnCycle
    private var shootCycle = config.shootCycle
    private var enemySpeedY = 10f
    private var eliteEnemyHp = 30f

    private var enemySpawnCounter = 0
    private var shootCounter = 0
    private var bossNumber = 0
    private var nextBossScore = config.bossPoint

    private var score = 0
    private var backgroundOffsetY = 0f
    private var isPaused = false
    private var isGameOver = false

    private var mainMusicPlaying = false
    private var bossMusicPlaying = false

    init {
        hero.reset(customConfig?.heroHp ?: GameConstants.DEFAULT_HERO_HP)
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
    }

    fun moveHeroTo(worldX: Float, worldY: Float) {
        if (!isPaused && !isGameOver) {
            hero.setLocation(worldX, worldY)
        }
    }

    fun moveHeroBy(deltaX: Float, deltaY: Float) {
        if (!isPaused && !isGameOver) {
            hero.setLocation(hero.locationX + deltaX, hero.locationY + deltaY)
        }
    }

    fun tickFrame(): GameUiState {
        if (!isPaused) {
            combatEffects.removeAll { it.ageTicks + 1 >= it.type.durationTicks }
            combatEffects.replaceAll { it.copy(ageTicks = it.ageTicks + 1) }
            if (!isGameOver) {
                step()
                backgroundOffsetY = (backgroundOffsetY + 1.5f) % GameConstants.WORLD_HEIGHT
            }
        }
        return buildUiState()
    }

    fun buildUiState(): GameUiState {
        val boss = enemies.firstOrNull { it is BossEnemy && it.isValid }
        return GameUiState(
            score = score,
            hp = hero.hp,
            maxHp = hero.maxHp,
            difficulty = config.level,
            backgroundOffsetY = backgroundOffsetY,
            hero = RenderSprite(hero.locationX, hero.locationY, hero.spriteType),
            enemyBullets = enemyBullets.map { RenderSprite(it.locationX, it.locationY, it.spriteType, it.freezeTime > 0) },
            heroBullets = heroBullets.map { RenderSprite(it.locationX, it.locationY, it.spriteType) },
            enemies = enemies.map { RenderSprite(it.locationX, it.locationY, it.spriteType, it.freezeTime > 0) },
            props = props.map { RenderSprite(it.locationX, it.locationY, it.spriteType) },
            combatEffects = combatEffects.toList(),
            bossActive = boss != null,
            bossHpRatio = if (boss != null && boss.maxHp > 0) boss.hp.toFloat() / boss.maxHp else 0f,
            buffRemainingTicks = hero.bulletDuration,
            isPaused = isPaused,
            isGameOver = isGameOver
        )
    }

    override fun observerAddAction() {
        for (p in props) {
            if (p is PropBomb || p is PropFreeze) {
                p.addObserver(observer)
            }
        }
    }

    override fun enemyCreateAction() {
        enemySpawnCounter++
        if (enemySpawnCounter < enemySpawnCycle) return
        enemySpawnCounter = 0

        val hasBoss = enemies.any { it is BossEnemy && it.isValid }
        if (config.allowBoss && !hasBoss && score >= nextBossScore) {
            val bossSize = spriteSizeProvider(SpriteType.BOSS_ENEMY)
            val maxX = (GameConstants.WORLD_WIDTH - bossSize.width).coerceAtLeast(60f)
            enemies.add(
                BossEnemyFactory().createAircraft(
                    x = Random.nextFloat() * maxX + bossSize.width / 2f,
                    y = GameConstants.WORLD_HEIGHT * 0.12f,
                    speedX = 4f,
                    speedY = 0f,
                    hp = 200 + 100 * bossNumber
                )
            )
            if (config.allowBossHpUp) bossNumber++
            nextBossScore += config.bossPoint
        }

        val enemyCount = if (customConfig == null) enemies.size else enemies.count { it !is BossEnemy }
        if (enemyCount < config.enemyMaxNumber) {
            val rand = Random.nextDouble()
            val eliteSpeedX = Random.nextInt(-3, 4).toFloat()
            val mobWidth = spriteSizeProvider(SpriteType.MOB_ENEMY).width.toFloat()
            val spawnX = (Random.nextFloat() * (GameConstants.WORLD_WIDTH - mobWidth) + mobWidth / 2f)
                .coerceIn(32f, GameConstants.WORLD_WIDTH - 32f)
            val spawnY = Random.nextFloat() * (GameConstants.WORLD_HEIGHT * 0.05f) + 20f

            val enemy = when {
                rand < config.mobProb -> MobEnemyFactory().createAircraft(
                    spawnX, spawnY, 0f, enemySpeedY, 30
                )
                rand < config.mobProb + config.eliteProb -> EliteEnemyFactory().createAircraft(
                    spawnX, spawnY, 0f, enemySpeedY, eliteEnemyHp.toInt()
                )
                rand < config.mobProb + config.eliteProb + config.elitePlusProb -> ElitePlusFactory().createAircraft(
                    spawnX, spawnY, eliteSpeedX, enemySpeedY, eliteEnemyHp.toInt()
                )
                else -> EliteProFactory().createAircraft(
                    spawnX, spawnY, eliteSpeedX, enemySpeedY, eliteEnemyHp.toInt()
                )
            }
            enemies.add(enemy)
        }
    }

    override fun timeAction() {
        hero.decreaseBulletDuration(1)
        enemies.forEach { it.decreaseFreezeTime() }
        enemyBullets.forEach { it.decreaseFreezeTime() }

        when (config.level) {
            2 -> {
                if (customConfig == null && enemySpawnCycle >= 8.0) enemySpawnCycle -= 0.04
                enemySpeedY += 0.008f
                eliteEnemyHp += 0.04f
            }
            in 3..5 -> {
                if (customConfig == null && enemySpawnCycle >= 8.0) enemySpawnCycle -= 0.04
                enemySpeedY += 0.008f
                eliteEnemyHp += 0.04f
                if (shootCycle >= 8.0) shootCycle -= 0.04
            }
        }
    }

    override fun shootAction() {
        shootCounter++
        if (shootCounter >= shootCycle) {
            shootCounter = 0
            heroBullets.addAll(hero.shoot())
            for (e in enemies) {
                if (e.freezeTime == 0 || e is ElitePlusEnemy) {
                    enemyBullets.addAll(e.shoot())
                }
            }
        }
    }

    override fun bulletsMoveAction() {
        heroBullets.forEach { it.forward() }
        enemyBullets.forEach { it.forward() }
    }

    override fun musicPlay() {
        val bossExists = enemies.any { it is BossEnemy && it.isValid }
        if (!bossExists && !mainMusicPlaying) {
            audioListener.onStartMainBgm()
            mainMusicPlaying = true
            bossMusicPlaying = false
        } else if (bossExists && !bossMusicPlaying) {
            audioListener.onStartBossBgm()
            bossMusicPlaying = true
            mainMusicPlaying = false
        }
    }

    override fun aircraftsMoveAction() {
        enemies.forEach { it.forward() }
        props.forEach { it.forward() }
    }

    override fun crashCheckAction() {
        // 1. 敌机子弹击中英雄机
        for (bullet in enemyBullets) {
            if (bullet.notValid()) continue
            if (hero.crash(bullet, spriteSizeProvider)) {
                hero.decreaseHp(bullet.power)
                bullet.vanish()
                combatEffects.add(RenderCombatEffect(bullet.locationX, bullet.locationY, CombatEffectType.HERO_HIT))
                audioListener.onBulletHit()
            }
        }

        // 2. 英雄机子弹击中敌机 / 机身碰撞
        for (bullet in heroBullets) {
            if (bullet.notValid()) continue
            for (enemy in enemies) {
                if (enemy.notValid()) continue
                if (enemy.crash(bullet, spriteSizeProvider)) {
                    enemy.decreaseHp(bullet.power)
                    bullet.vanish()
                    audioListener.onBulletHit()

                    if (enemy.notValid()) {
                        addDestructionEffect(enemy)
                        spawnPropsForDestroyedEnemy(enemy)
                        score += if (enemy is BossEnemy) 50 else 10
                    } else {
                        combatEffects.add(RenderCombatEffect(bullet.locationX, bullet.locationY, CombatEffectType.ENEMY_HIT))
                    }
                    break
                }
            }
        }

        for (enemy in enemies) {
            if (enemy.notValid()) continue
            if (enemy.crash(hero, spriteSizeProvider) || hero.crash(enemy, spriteSizeProvider)) {
                enemy.vanish()
                addDestructionEffect(enemy)
                hero.decreaseHp(Int.MAX_VALUE)
            }
        }

        // 3. 英雄机拾取道具
        for (prop in props) {
            if (prop.notValid()) continue
            if (prop.crash(hero, spriteSizeProvider)) {
                prop.beUsed(hero, this)
                if (prop is PropBullet || prop is PropBulletPlus) {
                    hero.setBulletDuration(250)
                }
                if (prop is PropBomb) {
                    audioListener.onBombExplosion()
                } else {
                    audioListener.onGetSupply()
                }
                prop.vanish()
            }
        }
        if (propToAdd.isNotEmpty()) {
            props.addAll(propToAdd)
            propToAdd.clear()
        }
    }

    private fun addDestructionEffect(enemy: Enemy) {
        val type = if (enemy is BossEnemy) CombatEffectType.BOSS_DESTROYED else CombatEffectType.ENEMY_DESTROYED
        combatEffects.add(RenderCombatEffect(enemy.locationX, enemy.locationY, type))
    }

    private fun spawnPropsForDestroyedEnemy(enemy: Enemy) {
        if (enemy is BossEnemy) {
            repeat(3) { idx ->
                val p = PropSimpleFactory.createProp(
                    enemy.locationX + (idx - 1) * 24f,
                    enemy.locationY + 40f,
                    0f,
                    5f,
                    Random.nextInt(1, 6)
                )
                if (p != null) props.add(p)
            }
        } else if (enemy !is MobEnemy) {
            val select = Random.nextInt(1, 6)
            val p = PropSimpleFactory.createProp(enemy.locationX, enemy.locationY, 0f, 5f, select)
            if (p != null && !(enemy is ElitePlusEnemy && p is PropFreeze)) {
                props.add(p)
            }
        }
    }

    override fun postProcessAction() {
        enemyBullets.removeAll { it.notValid() }
        heroBullets.removeAll { it.notValid() }
        enemies.removeAll { it.notValid() }
        props.removeAll { it.notValid() }
    }

    override fun checkResultAction() {
        if (hero.hp <= 0 && !isGameOver) {
            isGameOver = true
            audioListener.onGameOver()
            onGameOver(score, config.level)
        }
    }

    // 观察者回调实现
    override fun onBombActivated() {
        for (enemy in enemies) {
            if (enemy.notValid()) continue
            when (enemy) {
                is BossEnemy -> Unit
                is ElitePlusEnemy -> enemy.decreaseHp(20)
                else -> enemy.vanish()
            }
            if (enemy.notValid() && enemy !is BossEnemy) {
                addDestructionEffect(enemy)
                spawnPropsToBuffer(enemy)
                score += 10
            }
        }
        enemyBullets.forEach { it.vanish() }
    }

    private fun spawnPropsToBuffer(enemy: Enemy) {
        if (enemy !is MobEnemy && enemy !is BossEnemy) {
            val select = Random.nextInt(1, 6)
            val p = PropSimpleFactory.createProp(enemy.locationX, enemy.locationY, 0f, 5f, select)
            if (p != null && !(enemy is ElitePlusEnemy && p is PropFreeze)) {
                propToAdd.add(p)
            }
        }
    }

    override fun onFreezeActivated() {
        for (e in enemies) {
            when (e) {
                is MobEnemy -> e.setFreezeTime(Int.MAX_VALUE)
                is EliteEnemy -> e.setFreezeTime(4 * 25)
                is EliteProEnemy -> e.setFreezeTime(3 * 25)
                is ElitePlusEnemy -> e.setFreezeTime(5 * 25)
                is BossEnemy -> Unit
            }
        }
        enemyBullets.forEach { it.setFreezeTime(5 * 25) }
    }
}
