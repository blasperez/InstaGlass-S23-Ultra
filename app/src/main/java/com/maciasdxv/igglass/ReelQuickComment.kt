package com.maciasdxv.igglass

import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import java.util.WeakHashMap

/** El panel que abre el botón de comentarios vive fuera de este pie de Reel. */
internal object ReelQuickComment {
    private const val INSTAGRAM_PACKAGE = "com.instagram.android"
    private var footerId = View.NO_ID
    private var composerId = View.NO_ID
    private var sheetContentId = View.NO_ID
    private var pagerId = View.NO_ID
    private var viewerId = View.NO_ID
    private var tabsId = View.NO_ID
    private val panelPadding = WeakHashMap<View, Pair<Int, Int>>()
    private val viewerPadding = WeakHashMap<View, Pair<Int, Int>>()

    fun install() {
        val int = Int::class.javaPrimitiveType
        XposedHelpers.findAndHookMethod(
            LinearLayout::class.java, "onMeasure", int, int,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val footer = param.thisObject as LinearLayout
                    safe("medir pie de Reel") { hideComposer(footer) }
                }
            },
        )
        XposedHelpers.findAndHookMethod(
            FrameLayout::class.java, "onMeasure", int, int,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as FrameLayout
                    safe("margen del panel de comentarios") { reserveNavigationSpace(view) }
                    safe("margen del Reel a pantalla completa") {
                        reserveFullScreenNavigation(view, param.args[1] as Int)
                    }
                }
            },
        )
    }

    private fun reserveFullScreenNavigation(view: FrameLayout, heightSpec: Int) {
        if (view.id == View.NO_ID) return
        if (viewerId == View.NO_ID) {
            viewerId = view.resources.getIdentifier("clips_viewer_container", "id", INSTAGRAM_PACKAGE)
            tabsId = view.resources.getIdentifier("tab_bar", "id", INSTAGRAM_PACKAGE)
        }
        if (viewerId <= 0 || view.id != viewerId || tabsId <= 0) return
        val root = view.rootView
        val insets = view.rootWindowInsets
        val fullscreen = root.findViewById<View>(tabsId)?.isShown != true
        val navigation = if (!Config.isOff && fullscreen && insets != null &&
            !insets.isVisible(WindowInsets.Type.ime())
        ) insets.getInsets(WindowInsets.Type.navigationBars()).bottom else 0
        var overlap = navigation
        if (navigation > 0 && view.height > 0 && root.height > 0) {
            val viewerLocation = IntArray(2)
            val rootLocation = IntArray(2)
            view.getLocationInWindow(viewerLocation)
            root.getLocationInWindow(rootLocation)
            val height = if (View.MeasureSpec.getMode(heightSpec) == View.MeasureSpec.EXACTLY) {
                View.MeasureSpec.getSize(heightSpec)
            } else view.height
            val boundary = rootLocation[1] + root.height - navigation
            overlap = (viewerLocation[1] + height - boundary).coerceIn(0, navigation)
        }
        applyBottomPadding(view, overlap, viewerPadding)
    }

    private fun reserveNavigationSpace(view: FrameLayout) {
        if (view.id == View.NO_ID) return
        if (sheetContentId == View.NO_ID) {
            sheetContentId = view.resources.getIdentifier("bottom_sheet_container_view", "id", INSTAGRAM_PACKAGE)
            pagerId = view.resources.getIdentifier("clips_viewer_view_pager", "id", INSTAGRAM_PACKAGE)
        }
        if (sheetContentId <= 0 || view.id != sheetContentId || pagerId <= 0) return
        val hasCommentsContent = (0 until view.childCount).any {
            view.getChildAt(it).javaClass.name == "androidx.compose.ui.platform.ComposeView"
        }
        val reelVisible = view.rootView.findViewById<View>(pagerId)?.isShown == true
        val insets = view.rootWindowInsets
        val navigation = if (!Config.isOff && hasCommentsContent && reelVisible && insets != null &&
            !insets.isVisible(WindowInsets.Type.ime())
        ) insets.getInsets(WindowInsets.Type.navigationBars()).bottom else 0
        applyBottomPadding(view, navigation, panelPadding)
    }

    private fun applyBottomPadding(view: View, inset: Int, history: WeakHashMap<View, Pair<Int, Int>>) {
        val oldPadding = history[view]
        val base = oldPadding?.takeIf { it.second == view.paddingBottom }?.first ?: view.paddingBottom
        val padding = maxOf(base, inset)
        if (padding == view.paddingBottom) return
        view.setPadding(view.paddingLeft, view.paddingTop, view.paddingRight, padding)
        if (padding == base) history.remove(view) else history[view] = base to padding
    }

    private fun hideComposer(footer: LinearLayout) {
        if (footer.id == View.NO_ID) return
        if (footerId == View.NO_ID) {
            footerId = footer.resources.getIdentifier("clips_footer_mask_container", "id", INSTAGRAM_PACKAGE)
        }
        if (footerId <= 0 || footer.id != footerId || Config.isOff) return
        if (composerId == View.NO_ID) {
            composerId = footer.resources.getIdentifier("comment_composer_inner_layout", "id", INSTAGRAM_PACKAGE)
        }
        if (composerId <= 0) return
        val composer = footer.findViewById<View>(composerId) ?: return
        val parent = composer.parent as? ViewGroup
        val quickComment = if (parent?.parent === footer && parent.childCount == 1) parent else composer
        if (quickComment.visibility != View.GONE) {
            quickComment.visibility = View.GONE
            GlassLog.i("campo rápido de comentarios oculto antes de medir el Reel")
        }
    }
}
