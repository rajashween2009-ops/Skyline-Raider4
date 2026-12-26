package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.GameViewModel
import com.example.game.model.GamePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `coins collected in a standard level stay after player dies`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    app.getSharedPreferences("skyline_raider_progress", Context.MODE_PRIVATE).edit().clear().commit()
    val vm = GameViewModel(app)
    val startingCoins = vm.progress.value.coins

    vm.playLevel(1)
    val target = vm.engine.enemies.first()
    target.hp = 10
    vm.engine.player.specialCharge = 1f
    assertTrue(vm.engine.triggerSpecial())

    // Let EMP hit-stop expire before spawning the lethal enemy bolt
    repeat(3) { idx ->
      vm.stepFrame(0.03f, (idx + 1) * 30_000_000L)
    }
    val earned = vm.engine.coinsEarnedRun
    assertTrue("Expected coins earned during level", earned > 0)

    // Trigger lethal hit from an enemy bolt at the player's position
    vm.engine.player.hp = 1
    vm.engine.player.damageGraceTimer = 0f
    vm.engine.player.shieldTimer = 0f
    val bolt = vm.engine.projectilePool[0]
    bolt.active = true
    bolt.fromPlayer = false
    bolt.x = vm.engine.player.droneX
    bolt.y = vm.engine.player.droneY
    bolt.z = vm.engine.player.droneZ
    bolt.prevX = bolt.x
    bolt.prevY = bolt.y
    bolt.prevZ = bolt.z + 2f
    bolt.vx = 0f
    bolt.vy = 0f
    bolt.vz = 0f
    bolt.damage = 50
    bolt.life = 1f
    bolt.maxLife = 1f

    vm.stepFrame(0.016f, 120_000_000L)
    assertEquals(GamePhase.GAME_OVER, vm.engine.phase)
    assertEquals(startingCoins + earned, vm.progress.value.coins)
    assertEquals(earned, vm.hudState.value.starResult.coinsEarnedTotal)

    // Stepping again during GAME_OVER must not double-add coins or erase result chip
    vm.stepFrame(0.016f, 100_000_000L)
    assertEquals(startingCoins + earned, vm.progress.value.coins)
    assertEquals(earned, vm.hudState.value.starResult.coinsEarnedTotal)

    // Retrying must keep the banked coins
    vm.restartLevel()
    assertEquals(startingCoins + earned, vm.progress.value.coins)
    assertEquals(0, vm.engine.coinsEarnedRun)
  }
}
