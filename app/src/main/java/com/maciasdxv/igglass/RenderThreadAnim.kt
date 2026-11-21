package com.maciasdxv.igglass

import android.animation.Animator
import android.animation.TimeInterpolator
import android.graphics.Matrix
import android.os.SystemClock
import android.view.View
import java.lang.reflect.Constructor
import java.lang.reflect.Method
import kotlin.math.abs

/**
 * Animaciones de propiedades de una View que corren en el RenderThread de
 * Android, no en el hilo principal: siguen moviéndose aunque Instagram tenga
 * su hilo bloqueado. Es el mecanismo del ripple y del circular reveal
 * (android.view.RenderNodeAnimator, oculto: se usa por reflexión).
 *
 * Al empezar, Android deja la propiedad de la View con el valor final; el
 * RenderThread anima lo que se ve desde el valor actual hasta ahí.
 */
internal object RenderThreadAnim {

    private val cls: Class<*>? = try {
        Class.forName("android.view.RenderNodeAnimator")
    } catch (t: Throwable) {
        null
    }

    private val ctor: Constructor<*>? = try {
        cls?.getDeclaredConstructor(Int::class.javaPrimitiveType, Float::class.javaPrimitiveType)
            ?.apply { isAccessible = true }
    } catch (t: Throwable) {
        null
    }

    private val setTarget: Method? = try {
        cls?.getMethod("setTarget", View::class.java)?.apply { isAccessible = true }
    } catch (t: Throwable) {
        null
    }

    private fun property(name: String): Int? = try {
        cls?.getField(name)?.getInt(null)
    } catch (t: Throwable) {
        null
    }

    val TRANSLATION_X = property("TRANSLATION_X")
    val TRANSLATION_Y = property("TRANSLATION_Y")
    val SCALE_X = property("SCALE_X")
    val SCALE_Y = property("SCALE_Y")

    val available: Boolean =
        (ctor != null && setTarget != null && TRANSLATION_X != null && TRANSLATION_Y != null &&
            SCALE_X != null && SCALE_Y != null).also {
            GlassLog.i("animación en RenderThread: ${if (it) "disponible" else "NO disponible"}")
        }

    /** Anima [property] de [view] hasta [finalValue] en el RenderThread. Llamar en el hilo principal. */
    fun start(view: View, property: Int, finalValue: Float, curve: SpringCurve): Animator {
        val animator = ctor!!.newInstance(property, finalValue) as Animator
        setTarget!!.invoke(animator, view)
        animator.duration = curve.durationMs
        animator.interpolator = curve
        animator.start()
        return animator
    }
}

/**
 * Un resorte (el mismo integrador que [BarPressEffect]) convertido en curva
 * de 0 a 1: progreso desde el valor inicial hasta el final, con su rebote.
 * Se simula una vez; como TimeInterpolator, Android lo pasa a tabla para el
 * RenderThread.
 */
internal class SpringCurve(stiffness: Double, damping: Double) : TimeInterpolator {

    private val samples: FloatArray
    val durationMs: Long

    init {
        val out = ArrayList<Float>()
        var x = 1.0 // distancia que falta, normalizada
        var v = 0.0
        var t = 0.0
        val h = 1 / 960.0
        var nextSample = 0.0
        while (t < MAX_SECONDS) {
            if (t >= nextSample) {
                out += (1.0 - x).toFloat()
                nextSample += SAMPLE
            }
            v += (-stiffness * x - damping * v) * h
            x += v * h
            t += h
            if (abs(x) < 0.001 && abs(v) < 0.01) break
        }
        out += 1f
        samples = out.toFloatArray()
        durationMs = ((samples.size - 1) * SAMPLE * 1000).toLong().coerceAtLeast(16)
    }

    override fun getInterpolation(input: Float): Float {
        val pos = input.coerceIn(0f, 1f) * (samples.size - 1)
        val i = pos.toInt().coerceAtMost(samples.size - 2)
        val f = pos - i
        return samples[i] + (samples[i + 1] - samples[i]) * f
    }

    /** Progreso a los [elapsedMs] de empezar. */
    fun at(elapsedMs: Long): Float = getInterpolation(elapsedMs.toFloat() / durationMs)

    private companion object {
        const val SAMPLE = 1 / 240.0
        const val MAX_SECONDS = 2.0
    }
}

/**
 * La vuelta de la barra a su sitio lanzada en el RenderThread, para que la
 * capa de la píldora ([OffThreadPill]) calcule la misma transformación en su
 * hilo sin preguntar al principal.
 */
internal class BarReleaseAnim(
    /** scaleX, scaleY, translationX, translationY al soltar. */
    private val from: FloatArray,
    /** Los mismos, en reposo. */
    private val to: FloatArray,
    private val pivotX: Float,
    private val pivotY: Float,
    private val scaleCurve: SpringCurve,
    private val shiftCurve: SpringCurve,
    private val startMs: Long = SystemClock.uptimeMillis(),
) {
    private val endMs = startMs + maxOf(scaleCurve.durationMs, shiftCurve.durationMs)

    fun isRunning(nowMs: Long) = nowMs < endMs

    /** La transformación de la barra en [nowMs], como View.getMatrix(). */
    fun matrixAt(nowMs: Long, out: Matrix) {
        val elapsed = nowMs - startMs
        val s = scaleCurve.at(elapsed)
        val m = shiftCurve.at(elapsed)
        val sx = from[0] + (to[0] - from[0]) * s
        val sy = from[1] + (to[1] - from[1]) * s
        val tx = from[2] + (to[2] - from[2]) * m
        val ty = from[3] + (to[3] - from[3]) * m
        out.setScale(sx, sy, pivotX, pivotY)
        out.postTranslate(tx, ty)
    }
}
