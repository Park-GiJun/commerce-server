package com.gijun.commerce.client.web.app

import kotlin.math.abs
import kotlinx.browser.document
import kotlinx.browser.window

object ScrollRestore {
    private const val KEY = "scrollY"
    private const val MANUAL = "manual"
    private const val SAVE_DELAY_MILLIS = 150
    private const val GIVE_UP_MILLIS = 3000.0
    private const val SETTLED_FRAMES = 20
    private const val TOLERANCE = 1.0
    private val USER_MOVES = listOf("wheel", "touchstart", "keydown", "pointerdown")

    private var target: Double? = null
    private var chasing = false
    private var chase = 0
    private var saveTimer = 0

    val pending: Double? get() = target

    fun start() {
        window.history.asDynamic().scrollRestoration = MANUAL
        window.addEventListener("scroll", { scheduleSave() })
        window.addEventListener("pagehide", { save() })
        USER_MOVES.forEach { name -> window.addEventListener(name, { forget() }) }
        arrive()
    }

    fun leave() {
        forget()
        save()
    }

    fun forget() {
        target = null
        chasing = false
        chase++
    }

    fun arrive() {
        forget()
        val saved = savedTop()
        if (saved == null || saved <= TOLERANCE) {
            window.scrollTo(0.0, 0.0)
            return
        }
        target = saved
        chasing = true
        follow(chase, window.performance.now(), 0)
    }

    fun settle() {
        val top = target ?: return
        forget()
        window.scrollTo(0.0, top)
    }

    private fun follow(
        mine: Int,
        startedAt: Double,
        still: Int,
    ) {
        window.requestAnimationFrame {
            val top = target
            if (mine != chase || top == null) return@requestAnimationFrame
            val reachable = (document.documentElement?.scrollHeight ?: 0) - window.innerHeight + TOLERANCE >= top
            val there = abs(window.scrollY - top) <= TOLERANCE
            if (reachable && !there) window.scrollTo(0.0, top)
            val stillNow = if (reachable && there) still + 1 else 0
            when {
                stillNow >= SETTLED_FRAMES -> forget()
                window.performance.now() - startedAt > GIVE_UP_MILLIS -> chasing = false
                else -> follow(mine, startedAt, stillNow)
            }
        }
    }

    private fun savedTop(): Double? {
        val state: dynamic = window.history.state ?: return null
        val top = state[KEY].unsafeCast<Double?>() ?: return null
        return top.takeUnless { it.isNaN() }
    }

    private fun scheduleSave() {
        if (chasing) return
        window.clearTimeout(saveTimer)
        saveTimer = window.setTimeout({ save() }, SAVE_DELAY_MILLIS)
    }

    private fun save() {
        if (chasing) return
        try {
            val state: dynamic = js("({})")
            state[KEY] = window.scrollY
            window.history.replaceState(state, "")
        } catch (_: Throwable) {
        }
    }
}
