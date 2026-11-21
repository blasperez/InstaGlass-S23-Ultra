package com.maciasdxv.igglass

import android.graphics.RectF
import android.view.View
import kotlin.math.floor

/**
 * Instagram 456+ pinta un fondo propio detrás de la pestaña seleccionada.
 * Con la píldora encima se ven dos indicadores (uno oscuro del tamaño de la
 * pestaña y la píldora dentro): mientras el cristal está activo se quita, y se
 * devuelve tal cual al desactivarlo.
 */
internal class TabBackgrounds(private val tabs: List<View>) {
    private val saved = HashMap<View, android.graphics.drawable.Drawable>()

    /** Llamar en cada frame: Instagram puede volver a ponerlo al cambiar de pestaña. */
    fun hide() {
        for (tab in tabs) {
            val bg = tab.background ?: continue
            if (tab !in saved) GlassLog.i("quito el fondo de ${LayoutGuard.nameOf(tab)} (${bg.javaClass.simpleName})")
            saved[tab] = bg
            tab.background = null
        }
    }

    fun restore() {
        for ((tab, bg) in saved) if (tab.background == null) tab.background = bg
        saved.clear()
    }
}

/** Lo que hace falta para dibujar la píldora en un instante. */
internal interface PillState {
    /** Dónde está, en pasos de pestaña. */
    val position: Float
    val liftX: Float
    val liftY: Float
    val deviation: Float
    val material: Float
    val glassPresence: Float
    /** Quieta y sin levantar: basta con la píldora en reposo. */
    val isFlat: Boolean
}

/**
 * Órdenes a la píldora. Las implementa [PillMotion] (física en el hilo
 * principal) y [OffThreadPill] (física y dibujo en un hilo propio).
 * Todos los métodos se llaman desde el hilo principal.
 */
internal interface PillControl {
    /** La pestaña a la que va (o en la que está) la píldora. */
    val index: Int
    /** Un dedo lleva la píldora. */
    val isDragging: Boolean
    /** Un paso de pestaña en dp; convierte la velocidad a dp/s para el estiramiento. */
    var stepDp: Float
    fun animateTo(next: Int)
    fun startDrag()
    fun dragTo(position: Float)
    fun release(next: Int)
    fun stop()
}

/**
 * Foto de la barra y sus pestañas, en px de la barra. Inmutable: se puede
 * pasar del hilo principal al de la píldora sin copiar nada más.
 */
internal class PillGeometry(
    val barWidth: Int,
    val barHeight: Int,
    private val left: FloatArray,
    private val top: FloatArray,
    private val width: FloatArray,
    private val height: FloatArray,
    val vertical: Boolean,
    val density: Float,
) {
    val count get() = left.size

    fun sameAs(other: PillGeometry?): Boolean =
        other != null && other.barWidth == barWidth && other.barHeight == barHeight &&
            other.vertical == vertical && other.left.contentEquals(left) && other.top.contentEquals(top) &&
            other.width.contentEquals(width) && other.height.contentEquals(height)

    /**
     * Coloca la píldora en [out] según [state]. Tamaño en reposo: la pestaña
     * menos los márgenes. Levantada: [GlassParams.PILL_LIFT_DP] más grande en
     * el eje transversal, con la misma proporción. Encima, la deformación por
     * velocidad a lo largo del viaje. En vertical (barra lateral) se cambian los ejes.
     */
    fun layout(out: RectF, state: PillState): Boolean {
        if (count == 0) return false
        val pos = state.position.coerceIn(0f, (count - 1).toFloat())
        val a = floor(pos).toInt()
        val b = minOf(a + 1, count - 1)
        val f = pos - a
        fun dp(v: Float) = v * density

        if (vertical) {
            val centerY = lerp(top[a] + height[a] / 2f, top[b] + height[b] / 2f, f)
            val tabHeight = lerp(height[a], height[b], f)
            val restH = tabHeight - 2 * dp(GlassParams.PILL_INSET_V_DP)
            val restW = barWidth - 2 * dp(GlassParams.RAIL_PILL_INSET_H_DP)
            if (restW <= 0f || restH <= 0f) return false
            val liftedW = restW + dp(GlassParams.PILL_LIFT_DP)
            val liftedH = liftedW * restH / restW
            // liftX / la deformación van en el eje de viaje (aquí Y).
            val h = (restH + (liftedH - restH) * state.liftX) * (1 + state.deviation)
            val w = (restW + (liftedW - restW) * state.liftY) * (1 - state.deviation)
            val centerX = barWidth / 2f
            out.set(centerX - w / 2f, centerY - h / 2f, centerX + w / 2f, centerY + h / 2f)
            return true
        }

        val centerX = lerp(left[a] + width[a] / 2f, left[b] + width[b] / 2f, f)
        val tabWidth = lerp(width[a], width[b], f)
        val restW = tabWidth - 2 * dp(GlassParams.PILL_INSET_H_DP)
        val restH = barHeight - 2 * dp(GlassParams.PILL_INSET_V_DP)
        if (restW <= 0f || restH <= 0f) return false
        val liftedH = restH + dp(GlassParams.PILL_LIFT_DP)
        val liftedW = liftedH * restW / restH
        val w = (restW + (liftedW - restW) * state.liftX) * (1 + state.deviation)
        val h = (restH + (liftedH - restH) * state.liftY) * (1 - state.deviation)
        val centerY = barHeight / 2f
        out.set(centerX - w / 2f, centerY - h / 2f, centerX + w / 2f, centerY + h / 2f)
        return true
    }

    companion object {
        fun of(bar: View, tabs: List<View>, vertical: Boolean) = PillGeometry(
            bar.width, bar.height,
            FloatArray(tabs.size) { tabs[it].left.toFloat() },
            FloatArray(tabs.size) { tabs[it].top.toFloat() },
            FloatArray(tabs.size) { tabs[it].width.toFloat() },
            FloatArray(tabs.size) { tabs[it].height.toFloat() },
            vertical,
            bar.resources.displayMetrics.density,
        )

        private fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f
    }
}
