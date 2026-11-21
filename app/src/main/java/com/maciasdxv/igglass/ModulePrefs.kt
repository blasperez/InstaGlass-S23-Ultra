package com.maciasdxv.igglass

import de.robv.android.xposed.XSharedPreferences

/**
 * Los ajustes de la app, leídos desde el proceso de Instagram.
 *
 * Con la meta-data xposedsharedprefs, LSPosed/Vector guarda las preferencias
 * de la app en un sitio que los procesos del scope pueden leer.
 */
internal object ModulePrefs {

    private val prefs by lazy { XSharedPreferences(BuildConfig.APPLICATION_ID, Settings.PREFS_NAME) }

    fun load() {
        val p = prefs
        if (!p.file.canRead()) {
            GlassLog.w("ajustes no legibles (${p.file}); uso los de fábrica")
            return
        }
        Settings.apply(p)
        GlassLog.i("ajustes cargados (${p.all.size} guardados)")
    }

    fun reloadIfChanged() {
        val p = prefs
        if (!p.hasFileChanged()) return
        p.reload()
        Settings.apply(p)
        GlassLog.i("ajustes recargados (${p.all.size} guardados)")
    }
}
