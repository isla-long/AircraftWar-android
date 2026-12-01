package edu.hitsz.aircraftwar.model

import edu.hitsz.aircraftwar.game.observer.PropObserver
import edu.hitsz.aircraftwar.game.strategy.CircleStrategy
import edu.hitsz.aircraftwar.game.strategy.DoubleStrategy
import edu.hitsz.aircraftwar.game.strategy.SectorStrategy
import edu.hitsz.aircraftwar.game.strategy.ShootStrategy
import edu.hitsz.aircraftwar.game.strategy.SingleStrategy
import edu.hitsz.aircraftwar.game.strategy.ZeroStrategy

enum class SpriteType {
    HERO,
    MOB_ENEMY,
    ELITE_ENEMY,
    ELITE_PLUS_ENEMY,
    ELITE_PRO_ENEMY,
    BOSS_ENEMY,
    HERO_BULLET,
    ENEMY_BULLET,
    PROP_BLOOD,
    PROP_BOMB,
    PROP_BULLET,
    PROP_BULLET_PLUS,
    PROP_FREEZE
}

data class SpriteSize(val width: Int, val height: Int)

interface GameContextActions {
    fun onBombActivated()
    fun onFreezeActivated()
}

abstract class AbstractFlyingObject(
    var locationX: Float,
    var locationY: Float,
    var speedX: Float,
    var speedY: Float,
    val spriteType: SpriteType
) {
    var isValid: Boolean = true
        protected set
    var freezeTime: Int = 0
        private set

    protected val movementFactor: Float
        get() = when {
            freezeTime == 0 -> 1f
            this is ElitePlusEnemy -> 0.5f
            else -> 0f
        }

    fun setFreezeTime(time: Int) {
        freezeTime = time
    }

    fun decreaseFreezeTime() {
        if (freezeTime > 0) freezeTime--
    }

    open fun forward() {
        // Apply the freeze to movement without overwriting the object's velocity.
        val factor = movementFactor
        if (factor == 0f) return
        locationX += speedX * factor
        locationY += speedY * factor
        if (locationX <= 0f || locationX >= GameConstants.WORLD_WIDTH) {
            speedX = -speedX
            locationX = locationX.coerceIn(0f, GameConstants.WORLD_WIDTH)
        }
    }

    fun crash(other: AbstractFlyingObject, sizeProvider: (SpriteType) -> SpriteSize): Boolean {
        val factor = if (this is AbstractAircraft) 2f else 1f
        val fFactor = if (other is AbstractAircraft) 2f else 1f

        val mySize = sizeProvider(this.spriteType)
        val otherSize = sizeProvider(other.spriteType)

        val x = other.locationX
        val y = other.locationY

        return x + (otherSize.width + mySize.width) / 2f > locationX &&
            x - (otherSize.width + mySize.width) / 2f < locationX &&
            y + (otherSize.height / fFactor + mySize.height / factor) / 2f > locationY &&
            y - (otherSize.height / fFactor + mySize.height / factor) / 2f < locationY
    }

    fun setLocation(x: Float, y: Float) {
        locationX = x.coerceIn(24f, GameConstants.WORLD_WIDTH - 24f)
        locationY = y.coerceIn(24f, GameConstants.WORLD_HEIGHT - 24f)
    }

    fun vanish() {
        isValid = false
    }

    fun notValid(): Boolean = !isValid
}

abstract class AbstractAircraft(
    locationX: Float,
    locationY: Float,
    speedX: Float,
    speedY: Float,
    var hp: Int,
    spriteType: SpriteType
) : AbstractFlyingObject(locationX, locationY, speedX, speedY, spriteType) {

    var maxHp: Int = hp
        protected set
    var shootStrategy: ShootStrategy = ZeroStrategy()

    fun decreaseHp(decrease: Int) {
        hp -= decrease
        if (hp <= 0) {
            hp = 0
            vanish()
        }
    }

    fun increaseHp(delta: Int) {
        hp = (hp + delta).coerceAtMost(maxHp)
    }

    abstract fun shoot(): List<BaseBullet>
}

/**
 * 英雄机（单例模式，移植自 HeroAircraft.java）
 */
object HeroAircraft : AbstractAircraft(
    locationX = GameConstants.WORLD_WIDTH / 2f,
    locationY = GameConstants.WORLD_HEIGHT - 96f,
    speedX = 0f,
    speedY = 0f,
    hp = GameConstants.DEFAULT_HERO_HP,
    spriteType = SpriteType.HERO
) {
    private const val POWER = 30
    private const val DIRECTION = -1
    var bulletDuration: Int = 0
        private set

    init {
        shootStrategy = SingleStrategy()
    }

    fun setBulletDuration(duration: Int) {
        bulletDuration = duration
    }

    fun decreaseBulletDuration(step: Int = 1) {
        bulletDuration = if (bulletDuration < step) 0 else bulletDuration - step
        if (bulletDuration == 0) {
            shootStrategy = SingleStrategy()
        }
    }

    override fun forward() {
        // 英雄机由触屏拖拽控制，不通过 forward 自动移动
    }

    override fun shoot(): List<BaseBullet> =
        shootStrategy.makeBullets(locationX, locationY, 2f * DIRECTION, 10f * DIRECTION, POWER, this)

    fun reset(startingHp: Int = GameConstants.DEFAULT_HERO_HP) {
        maxHp = startingHp
        hp = maxHp
        isValid = true
        bulletDuration = 0
        shootStrategy = SingleStrategy()
        locationX = GameConstants.WORLD_WIDTH / 2f
        locationY = GameConstants.WORLD_HEIGHT - 96f
    }
}

sealed class Enemy(
    locationX: Float,
    locationY: Float,
    speedX: Float,
    speedY: Float,
    hp: Int,
    spriteType: SpriteType
) : AbstractAircraft(locationX, locationY, speedX, speedY, hp, spriteType) {
    override fun forward() {
        super.forward()
        if (locationY >= GameConstants.WORLD_HEIGHT) {
            vanish()
        }
    }
}

class MobEnemy(x: Float, y: Float, speedX: Float, speedY: Float, hp: Int) :
    Enemy(x, y, speedX, speedY, hp, SpriteType.MOB_ENEMY) {
    override fun shoot(): List<BaseBullet> = emptyList()
}

class EliteEnemy(x: Float, y: Float, speedX: Float, speedY: Float, hp: Int) :
    Enemy(x, y, speedX, speedY, hp, SpriteType.ELITE_ENEMY) {
    init {
        shootStrategy = SingleStrategy()
    }
    override fun shoot(): List<BaseBullet> =
        shootStrategy.makeBullets(locationX, locationY, 2f, speedY + 5f, 30, this)
}

class ElitePlusEnemy(x: Float, y: Float, speedX: Float, speedY: Float, hp: Int) :
    Enemy(x, y, speedX, speedY, hp, SpriteType.ELITE_PLUS_ENEMY) {
    init {
        shootStrategy = DoubleStrategy()
    }
    override fun shoot(): List<BaseBullet> =
        shootStrategy.makeBullets(locationX, locationY, 2f, speedY * movementFactor + 5f, 30, this)
}

class EliteProEnemy(x: Float, y: Float, speedX: Float, speedY: Float, hp: Int) :
    Enemy(x, y, speedX, speedY, hp, SpriteType.ELITE_PRO_ENEMY) {
    init {
        shootStrategy = SectorStrategy()
    }
    override fun shoot(): List<BaseBullet> =
        shootStrategy.makeBullets(locationX, locationY, 2f, speedY + 5f, 30, this)
}

class BossEnemy(x: Float, y: Float, speedX: Float, speedY: Float, hp: Int) :
    Enemy(x, y, speedX, speedY, hp, SpriteType.BOSS_ENEMY) {
    init {
        shootStrategy = CircleStrategy()
    }
    override fun shoot(): List<BaseBullet> =
        shootStrategy.makeBullets(locationX, locationY, 2f, 10f, 30, this)
}

sealed class BaseBullet(
    locationX: Float,
    locationY: Float,
    speedX: Float,
    speedY: Float,
    val power: Int,
    spriteType: SpriteType
) : AbstractFlyingObject(locationX, locationY, speedX, speedY, spriteType) {
    override fun forward() {
        super.forward()
        if (locationX <= 0f || locationX >= GameConstants.WORLD_WIDTH ||
            locationY <= 0f || locationY >= GameConstants.WORLD_HEIGHT
        ) {
            vanish()
        }
    }
}

class HeroBullet(x: Float, y: Float, speedX: Float, speedY: Float, power: Int) :
    BaseBullet(x, y, speedX, speedY, power, SpriteType.HERO_BULLET)

class EnemyBullet(x: Float, y: Float, speedX: Float, speedY: Float, power: Int) :
    BaseBullet(x, y, speedX, speedY, power, SpriteType.ENEMY_BULLET)

sealed class Prop(
    locationX: Float,
    locationY: Float,
    speedX: Float,
    speedY: Float,
    spriteType: SpriteType
) : AbstractFlyingObject(locationX, locationY, speedX, speedY, spriteType) {
    private val observers = mutableListOf<PropObserver>()

    fun addObserver(observer: PropObserver) {
        if (!observers.contains(observer)) {
            observers.add(observer)
        }
    }

    protected fun getObservers(): List<PropObserver> = observers

    override fun forward() {
        super.forward()
        if (locationY >= GameConstants.WORLD_HEIGHT) {
            vanish()
        }
    }

    abstract fun beUsed(aircraft: AbstractAircraft, actions: GameContextActions)
}

class PropBlood(x: Float, y: Float, speedX: Float, speedY: Float) :
    Prop(x, y, speedX, speedY, SpriteType.PROP_BLOOD) {
    override fun beUsed(aircraft: AbstractAircraft, actions: GameContextActions) {
        aircraft.increaseHp(200)
    }
}

class PropBullet(x: Float, y: Float, speedX: Float, speedY: Float) :
    Prop(x, y, speedX, speedY, SpriteType.PROP_BULLET) {
    override fun beUsed(aircraft: AbstractAircraft, actions: GameContextActions) {
        aircraft.shootStrategy = SectorStrategy()
    }
}

class PropBulletPlus(x: Float, y: Float, speedX: Float, speedY: Float) :
    Prop(x, y, speedX, speedY, SpriteType.PROP_BULLET_PLUS) {
    override fun beUsed(aircraft: AbstractAircraft, actions: GameContextActions) {
        aircraft.shootStrategy = CircleStrategy()
    }
}

class PropBomb(x: Float, y: Float, speedX: Float, speedY: Float) :
    Prop(x, y, speedX, speedY, SpriteType.PROP_BOMB) {
    override fun beUsed(aircraft: AbstractAircraft, actions: GameContextActions) {
        getObservers().forEach { it.onBomb(actions) }
    }
}

class PropFreeze(x: Float, y: Float, speedX: Float, speedY: Float) :
    Prop(x, y, speedX, speedY, SpriteType.PROP_FREEZE) {
    override fun beUsed(aircraft: AbstractAircraft, actions: GameContextActions) {
        getObservers().forEach { it.onFreeze(actions) }
    }
}
