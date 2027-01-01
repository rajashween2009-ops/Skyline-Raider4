package com.example.game.render3d

import android.app.ActivityManager
import android.content.Context
import android.opengl.GLSurfaceView
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.game.assets.DroneSkin
import com.example.game.engine.GameEngine
import com.example.game.model.GraphicsQuality
import com.example.game.ui.DronePreviewCanvas
import com.example.game.ui.GameCanvas

private fun supportsOpenGlEs2(context: Context): Boolean {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
    return am.deviceConfigurationInfo.reqGlEsVersion >= 0x20000
}

/**
 * Hardware-accelerated 3D gameplay viewport wrapping GLSurfaceView cleanly inside Compose.
 * Automatically handles Activity pause/resume lifecycle and gracefully falls back to the
 * 2D GameCanvas renderer if OpenGL ES 2.0 is unavailable or shader compilation fails.
 */
@Composable
fun Skyline3DView(
    engine: GameEngine,
    skinProvider: () -> DroneSkin,
    qualityProvider: () -> GraphicsQuality,
    fogEnabledProvider: () -> Boolean,
    frameTickProvider: () -> Long,
    viewportDescription: String,
    onStepFrame: (dtSec: Float, nowNanos: Long) -> Unit,
    onLockScreenPos: (nx: Float, ny: Float, locked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glCapable = remember(context) { supportsOpenGlEs2(context) }
    var forceFallback by remember { mutableStateOf(!glCapable) }
    val latestOnStepFrame by rememberUpdatedState(onStepFrame)

    if (forceFallback) {
        LaunchedEffect(engine) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { nowNanos ->
                    val dt = if (lastNanos == 0L) 1f / 60f else ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    lastNanos = nowNanos
                    latestOnStepFrame(dt, nowNanos)
                }
            }
        }
        GameCanvas(
            engine = engine,
            activeSkin = skinProvider(),
            frameTickProvider = frameTickProvider,
            viewportDescription = viewportDescription,
            modifier = modifier,
        )
        return
    }

    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val renderer = remember(engine) {
        SkylineGlRenderer(
            engine = engine,
            skinProvider = skinProvider,
            qualityProvider = qualityProvider,
            fogEnabledProvider = fogEnabledProvider,
            onStepFrame = onStepFrame,
            onLockScreenPos = onLockScreenPos,
            onRenderFallback = { mainHandler.post { forceFallback = true } },
        )
    }

    val glViewRef = remember { arrayOfNulls<GLSurfaceView>(1) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef[0]?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewRef[0]?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glViewRef[0]?.onPause()
            glViewRef[0] = null
        }
    }

    AndroidView(
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                contentDescription = viewportDescription
                glViewRef[0] = this
            }
        },
        update = { view ->
            view.contentDescription = viewportDescription
        },
        modifier = modifier,
    )
}

/**
 * Interactive 3D Garage turntable allowing players to drag-spin all 6 drones with spinning rotors
 * and glossy metallic PBR lighting. Falls back smoothly to DronePreviewCanvas on unsupported devices.
 */
@Composable
fun DronePreview3DView(
    skin: DroneSkin,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glCapable = remember(context) { supportsOpenGlEs2(context) }
    var dragYaw by remember { mutableFloatStateOf(0f) }
    val latestSkin = remember(skin) { skin }

    if (!glCapable) {
        DronePreviewCanvas(skin = skin, modifier = modifier)
        return
    }

    val skinHolder = remember { arrayOf(skin) }
    skinHolder[0] = latestSkin

    val renderer = remember {
        DroneTurntableRenderer(
            skinProvider = { skinHolder[0] },
            yawOffsetProvider = { dragYaw },
        )
    }
    val glViewRef = remember { arrayOfNulls<GLSurfaceView>(1) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef[0]?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewRef[0]?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glViewRef[0]?.onPause()
            glViewRef[0] = null
        }
    }

    AndroidView(
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                preserveEGLContextOnPause = true
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                glViewRef[0] = this
            }
        },
        modifier = modifier.pointerInput(Unit) {
            detectHorizontalDragGestures { _, dragAmount ->
                dragYaw += dragAmount * 0.65f
            }
        },
    )
}
