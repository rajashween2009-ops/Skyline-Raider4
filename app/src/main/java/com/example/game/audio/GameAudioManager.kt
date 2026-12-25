package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.game.assets.GameAssetIds
import com.example.game.assets.WorldId

/**
 * Offline SoundPool SFX + MediaPlayer looping background music manager.
 */
class GameAudioManager(context: Context) {

    private val appContext = context.applicationContext
    private val soundPool: SoundPool
    private val laserId: Int
    private val enemyHitId: Int
    private val enemyExplodeId: Int
    private val playerHitId: Int
    private val levelClearId: Int
    private val boostId: Int
    private val enemyChargeId: Int

    private var musicPlayer: MediaPlayer? = null

    @Volatile
    var isSfxEnabled: Boolean = true

    @Volatile
    var isMusicEnabled: Boolean = true
        set(value) {
            field = value
            syncMusicPlayback()
        }

    private var appInForeground: Boolean = true
    private var lastAppliedRate: Float = 1f

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(10)
            .setAudioAttributes(attrs)
            .build()

        laserId = soundPool.load(appContext, GameAssetIds.sfxLaserShot, 1)
        enemyHitId = soundPool.load(appContext, GameAssetIds.sfxEnemyHit, 1)
        enemyExplodeId = soundPool.load(appContext, GameAssetIds.sfxEnemyExplode, 1)
        playerHitId = soundPool.load(appContext, GameAssetIds.sfxPlayerHit, 1)
        levelClearId = soundPool.load(appContext, GameAssetIds.sfxLevelClear, 1)
        boostId = soundPool.load(appContext, GameAssetIds.sfxBoost, 1)
        enemyChargeId = soundPool.load(appContext, GameAssetIds.sfxEnemyCharge, 1)

        try {
            musicPlayer = MediaPlayer.create(appContext, GameAssetIds.bgmSkylinePulse)?.apply {
                isLooping = true
                setVolume(0.28f, 0.28f)
            }
        } catch (_: Throwable) {
            musicPlayer = null
        }
        syncMusicPlayback()
    }

    fun onForegroundChanged(inForeground: Boolean) {
        appInForeground = inForeground
        syncMusicPlayback()
    }

    private fun syncMusicPlayback() {
        val mp = musicPlayer ?: return
        try {
            if (isMusicEnabled && appInForeground) {
                if (!mp.isPlaying) mp.start()
            } else {
                if (mp.isPlaying) mp.pause()
            }
        } catch (_: Throwable) {
            // Safely ignore player state edge cases in tests/emulators
        }
    }

    fun playLaser() {
        if (!isSfxEnabled) return
        soundPool.play(laserId, 0.30f, 0.30f, 1, 0, 0.96f + (Math.random().toFloat() * 0.12f))
    }

    fun playEnemyHit() {
        if (!isSfxEnabled) return
        soundPool.play(enemyHitId, 0.38f, 0.38f, 1, 0, 0.95f + (Math.random().toFloat() * 0.16f))
    }

    fun playExplosion() {
        if (!isSfxEnabled) return
        soundPool.play(enemyExplodeId, 0.72f, 0.72f, 2, 0, 0.88f + (Math.random().toFloat() * 0.24f))
    }

    fun playPlayerHit() {
        if (!isSfxEnabled) return
        soundPool.play(playerHitId, 0.80f, 0.80f, 3, 0, 1.0f)
    }

    fun playLevelClear() {
        if (!isSfxEnabled) return
        soundPool.play(levelClearId, 0.68f, 0.68f, 3, 0, 1.0f)
    }

    fun playBoost() {
        if (!isSfxEnabled) return
        soundPool.play(boostId, 0.62f, 0.62f, 2, 0, 1.0f)
    }

    fun playEnemyCharge() {
        if (!isSfxEnabled) return
        soundPool.play(enemyChargeId, 0.24f, 0.24f, 1, 0, 0.98f + (Math.random().toFloat() * 0.08f))
    }

    fun playPowerUp() {
        if (!isSfxEnabled) return
        soundPool.play(levelClearId, 0.56f, 0.56f, 2, 0, 1.38f)
    }

    fun playEmpPulse() {
        if (!isSfxEnabled) return
        soundPool.play(boostId, 0.80f, 0.80f, 3, 0, 0.72f)
        soundPool.play(enemyExplodeId, 0.55f, 0.55f, 2, 0, 1.25f)
    }

    fun playBarrelRoll() {
        if (!isSfxEnabled) return
        soundPool.play(boostId, 0.48f, 0.48f, 2, 0, 1.38f)
    }

    fun playBossWarning() {
        if (!isSfxEnabled) return
        soundPool.play(enemyChargeId, 0.72f, 0.72f, 3, 0, 0.68f)
        soundPool.play(playerHitId, 0.44f, 0.44f, 2, 0, 0.78f)
    }

    fun playCritHit() {
        if (!isSfxEnabled) return
        soundPool.play(enemyHitId, 0.62f, 0.62f, 2, 0, 1.48f)
        soundPool.play(laserId, 0.25f, 0.25f, 1, 0, 1.55f)
    }

    fun setWorldAudioProfile(world: WorldId, isBoosting: Boolean) {
        val baseRate = when (world) {
            WorldId.DESERT_CANYON -> 1.00f
            WorldId.NEON_CITY -> 1.07f
            WorldId.SNOWY_MOUNTAINS -> 0.92f
            WorldId.ROADWAYS -> 1.03f
            WorldId.SPACE -> 0.88f
        }
        val targetRate = (if (isBoosting) baseRate + 0.09f else baseRate).coerceIn(0.75f, 1.35f)
        if (kotlin.math.abs(targetRate - lastAppliedRate) < 0.02f) return
        lastAppliedRate = targetRate
        val mp = musicPlayer ?: return
        try {
            if (isMusicEnabled && appInForeground && mp.isPlaying) {
                mp.playbackParams = mp.playbackParams.setSpeed(targetRate).setPitch(if (isBoosting) 1.05f else 1.0f)
            }
        } catch (_: Throwable) {
            // Safe fallback on devices without PlaybackParams support
        }
    }

    fun release() {
        try {
            musicPlayer?.stop()
            musicPlayer?.release()
        } catch (_: Throwable) {
        }
        musicPlayer = null
        soundPool.release()
    }
}
