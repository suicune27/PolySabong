package com.example.game.render

import android.content.Context
import android.opengl.GLSurfaceView
import com.example.game.GameEngine
import com.example.game.HudSnapshot

class ArenaGLSurfaceView(
    context: Context,
    engine: GameEngine,
    onHudTick: (HudSnapshot) -> Unit
) : GLSurfaceView(context) {
    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(ArenaRenderer(engine, onHudTick))
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}
