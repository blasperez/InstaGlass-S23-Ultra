package com.maciasdxv.igglass.app

import android.content.SharedPreferences

/** Con qué librería se dibuja la app (como el gestor de KernelSU). */
internal enum class UiStyle(val title: String) {
    MIUIX("HyperOS (Miuix)"),
    MATERIAL("Material 3"),
}

internal enum class ColorMode(val title: String) {
    SYSTEM("Follow system"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED black"),
}

/** Estilos de paleta de Material You (los mismos nombres en Miuix y en material-color-utilities). */
internal enum class PaletteStyle(val title: String) {
    TonalSpot("Tonal spot"),
    Neutral("Neutral"),
    Vibrant("Vibrant"),
    Expressive("Expressive"),
    Rainbow("Rainbow"),
    FruitSalad("Fruit salad"),
    Monochrome("Monochrome"),
    Fidelity("Fidelity"),
    Content("Content"),
}

/**
 * Apariencia de la app de ajustes. Se guarda en el mismo archivo que los
 * ajustes del módulo con prefijo `ui_`; el módulo no lee esas claves.
 */
internal data class Appearance(
    val style: UiStyle = UiStyle.MIUIX,
    val colorMode: ColorMode = ColorMode.SYSTEM,
    /** Colores del fondo de pantalla (Material You). Ignorado si hay [keyColor]. */
    val monet: Boolean = true,
    /** Color principal elegido; 0 = ninguno (Monet o el de fábrica). */
    val keyColor: Int = 0,
    val palette: PaletteStyle = PaletteStyle.TonalSpot,
    /** Especificación de color 2025 (Material 3 Expressive) en lugar de la 2021. */
    val spec2025: Boolean = false,
) {
    fun save(prefs: SharedPreferences) {
        prefs.edit()
            .putString(K_STYLE, style.name)
            .putString(K_MODE, colorMode.name)
            .putBoolean(K_MONET, monet)
            .putInt(K_KEY, keyColor)
            .putString(K_PALETTE, palette.name)
            .putBoolean(K_SPEC, spec2025)
            .apply()
    }

    companion object {
        private const val K_STYLE = "ui_style"
        private const val K_MODE = "ui_color_mode"
        private const val K_MONET = "ui_monet"
        private const val K_KEY = "ui_key_color"
        private const val K_PALETTE = "ui_palette"
        private const val K_SPEC = "ui_spec_2025"

        /** El rosa de Instagram: color principal de fábrica cuando no hay Monet ni uno elegido. */
        const val DEFAULT_KEY_COLOR = 0xFFE1306C.toInt()

        /** Colores sugeridos para el selector. */
        val SWATCHES = listOf(
            0xFFE1306C, 0xFFF77737, 0xFFFCAF45, 0xFF833AB4, 0xFF405DE6,
            0xFF1E88E5, 0xFF00ACC1, 0xFF43A047, 0xFF7CB342, 0xFF8D6E63,
            0xFF757575, 0xFFE53935,
        ).map { it.toInt() }

        fun load(prefs: SharedPreferences): Appearance {
            fun <T : Enum<T>> enum(key: String, values: Array<T>, default: T): T =
                values.firstOrNull { it.name == prefs.getString(key, null) } ?: default
            return Appearance(
                style = enum(K_STYLE, UiStyle.entries.toTypedArray(), UiStyle.MIUIX),
                colorMode = enum(K_MODE, ColorMode.entries.toTypedArray(), ColorMode.SYSTEM),
                monet = prefs.getBoolean(K_MONET, true),
                keyColor = prefs.getInt(K_KEY, 0),
                palette = enum(K_PALETTE, PaletteStyle.entries.toTypedArray(), PaletteStyle.TonalSpot),
                spec2025 = prefs.getBoolean(K_SPEC, false),
            )
        }
    }
}
