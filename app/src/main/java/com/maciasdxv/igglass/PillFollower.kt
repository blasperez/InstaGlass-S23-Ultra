package com.maciasdxv.igglass

import android.os.SystemClock
import android.view.View

/**
 * Mantiene la píldora sobre la pestaña que Instagram marca como activa.
 *
 * Solo reacciona cuando Instagram *cambia* de pestaña. Si la píldora se movió
 * por su cuenta (al soltarla arrastrando, o al tocar otra pestaña con
 * [GlassParams.TAB_SWITCH_DELAY_MS]), Instagram la alcanza un rato después; en
 * ese hueco no hay que devolverla, o rebota. Si Instagram no llega a cambiar
 * (p. ej. la pestaña abre otra pantalla), la píldora vuelve tras
 * [SETTLE_TIMEOUT_MS].
 */
internal class PillFollower(
    /** Vista a redibujar para que el plazo se compruebe aunque nada más cambie. */
    private val view: View,
    private val motion: PillControl,
    /** La pestaña que Instagram marca como activa ahora mismo. */
    private val selected: () -> Int?,
    /** Nombre de la pestaña, para el log. */
    private val nameOf: (Int) -> String,
) {

    private var lastSelected: Int? = null

    /** Desde cuándo la píldora está en otra pestaña sin que Instagram cambie (0 = no lo está). */
    private var mismatchSince = 0L

    /** Llamar en cada frame. Devuelve true si mandó la píldora a otra pestaña. */
    fun update(): Boolean {
        if (motion.isDragging) return false
        val index = selected() ?: return false
        if (index != lastSelected) {
            lastSelected = index
            mismatchSince = 0L
            if (index == motion.index) return false
            GlassLog.i("píldora -> ${nameOf(index)}")
            motion.animateTo(index)
            return true
        }
        if (index == motion.index) {
            mismatchSince = 0L
            return false
        }
        val now = SystemClock.uptimeMillis()
        if (mismatchSince == 0L) {
            mismatchSince = now
            view.postDelayed({ view.invalidate() }, SETTLE_TIMEOUT_MS + 32)
            return false
        }
        if (now - mismatchSince < SETTLE_TIMEOUT_MS) return false
        mismatchSince = 0L
        GlassLog.i("Instagram no cambió a ${nameOf(motion.index)}: la píldora vuelve a ${nameOf(index)}")
        motion.animateTo(index)
        return true
    }

    private companion object {
        /**
         * Cuánto esperar a que Instagram cambie de pestaña. Holgado: la primera
         * vez que se abre una pestaña Instagram puede bloquearse ~650 ms, más
         * [GlassParams.TAB_SWITCH_DELAY_MS].
         */
        const val SETTLE_TIMEOUT_MS = 1500L
    }
}
