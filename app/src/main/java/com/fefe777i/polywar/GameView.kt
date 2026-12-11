package com.fefe777i.polywar

import android.content.Context
import android.os.Build
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

class GameView(ctx: Context) : SurfaceView(ctx), SurfaceHolder.Callback, Runnable {
    private var thread: Thread? = null
    @Volatile private var running = false
    private val game = Game(ctx)

    init {
        holder.addCallback(this)
        isFocusable = true
    }

    override fun surfaceCreated(h: SurfaceHolder) { startLoop() }

    override fun surfaceChanged(h: SurfaceHolder, format: Int, w: Int, hh: Int) {
        synchronized(game) { game.resize(w.toFloat(), hh.toFloat()) }
    }

    override fun surfaceDestroyed(h: SurfaceHolder) { stopLoop() }

    private fun startLoop() {
        if (running) return
        running = true
        thread = Thread(this, "game-loop").also { it.start() }
    }

    private fun stopLoop() {
        running = false
        try { thread?.join(500) } catch (ex: InterruptedException) {}
        thread = null
    }

    fun pauseGame() { synchronized(game) { game.autoPause() } }

    fun onBack(): Boolean = synchronized(game) { game.back() }

    override fun run() {
        var last = System.nanoTime()
        while (running) {
            val now = System.nanoTime()
            var dt = (now - last) / 1e9f
            last = now
            if (dt > 0.05f) dt = 0.05f
            val c = try {
                if (Build.VERSION.SDK_INT >= 26) holder.lockHardwareCanvas() else holder.lockCanvas()
            } catch (e: Exception) { null }
            if (c != null) {
                try {
                    synchronized(game) {
                        game.update(dt)
                        game.draw(c)
                    }
                } finally {
                    holder.unlockCanvasAndPost(c)
                }
            }
            val spent = (System.nanoTime() - now) / 1_000_000L
            if (spent < 16L) {
                try { Thread.sleep(16L - spent) } catch (ex: InterruptedException) {}
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        synchronized(game) { game.touch(e) }
        return true
    }
}
