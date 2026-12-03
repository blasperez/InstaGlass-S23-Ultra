package com.maciasdxv.igglass

import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.widget.LinearLayout
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import java.util.WeakHashMap
import kotlin.math.abs

/** Respeta la navegación del sistema sin cambiar la altura del visor de Historias. */
internal object StoryFooterInsets {
    private const val INSTAGRAM_PACKAGE = "com.instagram.android"
    private var footerId = View.NO_ID
    private val attached = WeakHashMap<View, Unit>()

    fun install() {
        val int = Int::class.javaPrimitiveType
        XposedHelpers.findAndHookMethod(
            LinearLayout::class.java, "onLayout", Boolean::class.javaPrimitiveType, int, int, int, int,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    safe("vigilar barra de Historias") { watch(param.thisObject as View) }
                }
            },
        )
    }

    private fun watch(view: View) {
        if (view.id == View.NO_ID || !view.isAttachedToWindow) return
        if (footerId == View.NO_ID) {
            footerId = view.resources.getIdentifier("reel_item_toolbar_footer_container", "id", INSTAGRAM_PACKAGE)
        }
        if (footerId <= 0 || view.id != footerId || attached.containsKey(view)) return
        attached[view] = Unit
        val observer = view.viewTreeObserver
        val position = FooterPosition(view)
        val listener = ViewTreeObserver.OnPreDrawListener {
            safe("margen de navegación en Historias") { position.update() }
            true
        }
        observer.addOnPreDrawListener(listener)
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit

            override fun onViewDetachedFromWindow(v: View) {
                if (observer.isAlive) observer.removeOnPreDrawListener(listener)
                else v.viewTreeObserver.removeOnPreDrawListener(listener)
                position.restore()
                attached.remove(v)
                v.removeOnAttachStateChangeListener(this)
            }
        })
    }

    private class FooterPosition(private val view: View) {
        private val footerLocation = IntArray(2)
        private val rootLocation = IntArray(2)
        private var nativeTranslation = 0f
        private var appliedTranslation: Float? = null

        fun update() {
            val previous = appliedTranslation
            val current = view.translationY
            val ownsTranslation = previous != null && abs(current - previous) < 0.5f
            if (!ownsTranslation) nativeTranslation = current

            val insets = view.rootWindowInsets
            if (Config.isOff || !view.isShown || insets == null || insets.isVisible(WindowInsets.Type.ime())) {
                restore()
                return
            }
            val navigation = insets.getInsets(WindowInsets.Type.navigationBars()).bottom
            if (navigation <= 0) {
                restore()
                return
            }

            val root = view.rootView
            root.getLocationInWindow(rootLocation)
            view.getLocationInWindow(footerLocation)
            val screenBottom = rootLocation[1] + root.height - navigation
            val nativeBottom = footerLocation[1] + view.height + nativeTranslation - current
            val overlap = (nativeBottom - screenBottom).coerceAtLeast(0f)
            if (overlap < 1f) {
                restore()
                return
            }
            val target = nativeTranslation - overlap
            if (abs(current - target) >= 0.5f) view.translationY = target
            appliedTranslation = target
        }

        fun restore() {
            val previous = appliedTranslation ?: return
            if (abs(view.translationY - previous) < 0.5f) view.translationY = nativeTranslation
            appliedTranslation = null
        }
    }
}
