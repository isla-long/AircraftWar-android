package edu.hitsz.aircraftwar.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import edu.hitsz.aircraftwar.R

interface AudioEventListener {
    fun onStartMainBgm()
    fun onStartBossBgm()
    fun onBulletHit()
    fun onBombExplosion()
    fun onGetSupply()
    fun onGameOver()
}

/**
 * 低耦合背景音乐管理类（基于 MediaPlayer，对应实验三 MyMediaPlayer）
 */
class MusicPlayerManager(context: Context) {
    private val appContext = context.applicationContext
    private var bgmPlayer: MediaPlayer? = null
    private var bossPlayer: MediaPlayer? = null
    private var currentMode: BgmMode = BgmMode.NONE
    var isEnabled: Boolean = true
        private set

    enum class BgmMode { NONE, MAIN, BOSS }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        if (!enabled) {
            pauseAll()
        } else {
            resumeCurrent()
        }
    }

    fun playMainBgm() {
        currentMode = BgmMode.MAIN
        if (!isEnabled) return
        stopBossBgm()
        if (bgmPlayer == null) {
            bgmPlayer = MediaPlayer.create(appContext, R.raw.bgm)?.apply {
                isLooping = true
            }
        }
        bgmPlayer?.let {
            if (!it.isPlaying) it.start()
        }
    }

    fun playBossBgm() {
        currentMode = BgmMode.BOSS
        if (!isEnabled) return
        pauseMainBgm()
        if (bossPlayer == null) {
            bossPlayer = MediaPlayer.create(appContext, R.raw.bgm_boss)?.apply {
                isLooping = true
            }
        }
        bossPlayer?.let {
            if (!it.isPlaying) it.start()
        }
    }

    private fun pauseMainBgm() {
        bgmPlayer?.let { if (it.isPlaying) it.pause() }
    }

    private fun stopBossBgm() {
        bossPlayer?.let {
            if (it.isPlaying) it.pause()
            it.seekTo(0)
        }
    }

    fun pauseAll() {
        bgmPlayer?.let { if (it.isPlaying) it.pause() }
        bossPlayer?.let { if (it.isPlaying) it.pause() }
    }

    fun resumeCurrent() {
        if (!isEnabled) return
        when (currentMode) {
            BgmMode.MAIN -> playMainBgm()
            BgmMode.BOSS -> playBossBgm()
            BgmMode.NONE -> Unit
        }
    }

    fun stopAll() {
        currentMode = BgmMode.NONE
        pauseAll()
        bgmPlayer?.seekTo(0)
        bossPlayer?.seekTo(0)
    }

    fun release() {
        bgmPlayer?.release()
        bossPlayer?.release()
        bgmPlayer = null
        bossPlayer = null
    }
}

/**
 * 低耦合短音效管理类（基于 SoundPool，对应实验三 MySoundPool）
 */
class SoundPoolManager(context: Context) {
    private val soundPool: SoundPool
    private val bulletHitId: Int
    private val bombExplosionId: Int
    private val getSupplyId: Int
    private val gameOverId: Int

    var isEnabled: Boolean = true

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        val appCtx = context.applicationContext
        bulletHitId = soundPool.load(appCtx, R.raw.bullet_hit, 1)
        bombExplosionId = soundPool.load(appCtx, R.raw.bomb_explosion, 1)
        getSupplyId = soundPool.load(appCtx, R.raw.get_supply, 1)
        gameOverId = soundPool.load(appCtx, R.raw.game_over, 1)
    }

    fun playBulletHit() {
        if (isEnabled) soundPool.play(bulletHitId, 0.45f, 0.45f, 1, 0, 1f)
    }

    fun playBombExplosion() {
        if (isEnabled) soundPool.play(bombExplosionId, 0.9f, 0.9f, 2, 0, 1f)
    }

    fun playGetSupply() {
        if (isEnabled) soundPool.play(getSupplyId, 0.8f, 0.8f, 1, 0, 1f)
    }

    fun playGameOver() {
        if (isEnabled) soundPool.play(gameOverId, 0.9f, 0.9f, 2, 0, 1f)
    }

    fun release() {
        soundPool.release()
    }
}

class GameAudioCoordinator(
    private val musicManager: MusicPlayerManager,
    private val soundPoolManager: SoundPoolManager
) : AudioEventListener {

    fun setAudioEnabled(enabled: Boolean) {
        musicManager.setEnabled(enabled)
        soundPoolManager.isEnabled = enabled
    }

    override fun onStartMainBgm() = musicManager.playMainBgm()
    override fun onStartBossBgm() = musicManager.playBossBgm()
    override fun onBulletHit() = soundPoolManager.playBulletHit()
    override fun onBombExplosion() = soundPoolManager.playBombExplosion()
    override fun onGetSupply() = soundPoolManager.playGetSupply()
    override fun onGameOver() {
        musicManager.stopAll()
        soundPoolManager.playGameOver()
    }
}
