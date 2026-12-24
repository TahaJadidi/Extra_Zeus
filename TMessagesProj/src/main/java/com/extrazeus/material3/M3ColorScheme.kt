package com.extrazeus.material3

import android.content.Context
import android.content.res.Resources
import android.graphics.Color
import android.os.Build
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils

/**
 * Material 3 color roles for ExtraZeus.
 *
 * Roles follow the current Material 3 color system (m3.material.io):
 * accent roles come from the three system tonal palettes (accent1/2/3),
 * surfaces from neutral1/neutral2, with a fixed error palette.
 */
data class M3ColorScheme(
    @ColorInt val primary: Int,
    @ColorInt val onPrimary: Int,
    @ColorInt val primaryContainer: Int,
    @ColorInt val onPrimaryContainer: Int,
    @ColorInt val secondary: Int,
    @ColorInt val onSecondary: Int,
    @ColorInt val secondaryContainer: Int,
    @ColorInt val onSecondaryContainer: Int,
    @ColorInt val tertiary: Int,
    @ColorInt val onTertiary: Int,
    @ColorInt val tertiaryContainer: Int,
    @ColorInt val onTertiaryContainer: Int,
    @ColorInt val error: Int,
    @ColorInt val onError: Int,
    @ColorInt val errorContainer: Int,
    @ColorInt val onErrorContainer: Int,
    @ColorInt val background: Int,
    @ColorInt val onBackground: Int,
    @ColorInt val surface: Int,
    @ColorInt val onSurface: Int,
    @ColorInt val surfaceVariant: Int,
    @ColorInt val onSurfaceVariant: Int,
    @ColorInt val outline: Int,
    @ColorInt val outlineVariant: Int,
    @ColorInt val scrim: Int,
    @ColorInt val inverseSurface: Int,
    @ColorInt val inverseOnSurface: Int,
    @ColorInt val inversePrimary: Int,
    @ColorInt val surfaceDim: Int,
    @ColorInt val surfaceBright: Int,
    @ColorInt val surfaceContainerLowest: Int,
    @ColorInt val surfaceContainerLow: Int,
    @ColorInt val surfaceContainer: Int,
    @ColorInt val surfaceContainerHigh: Int,
    @ColorInt val surfaceContainerHighest: Int,
)

object M3ColorSchemeFactory {

    private val SYSTEM_TONES = intArrayOf(0, 10, 50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 1000)

    private val AMOLED_SURFACE_CONTAINER_LOWEST = Color.BLACK
    private val AMOLED_SURFACE_CONTAINER_LOW = 0xFF050505.toInt()
    private val AMOLED_SURFACE_CONTAINER = 0xFF0B0B0B.toInt()
    private val AMOLED_SURFACE_CONTAINER_HIGH = 0xFF111111.toInt()
    private val AMOLED_SURFACE_CONTAINER_HIGHEST = 0xFF171717.toInt()

    @JvmStatic
    @JvmOverloads
    fun create(context: Context, dark: Boolean, amoled: Boolean = false): M3ColorScheme {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            createDynamic(context.resources, dark, amoled)?.let { return it }
        }
        return when {
            !dark -> BASELINE_LIGHT
            amoled -> BASELINE_DARK_AMOLED
            else -> BASELINE_DARK
        }
    }

    private fun createDynamic(resources: Resources, dark: Boolean, amoled: Boolean): M3ColorScheme? {
        val a1 = dynamicPalette(resources, "accent1") ?: return null
        val a2 = dynamicPalette(resources, "accent2") ?: return null
        val a3 = dynamicPalette(resources, "accent3") ?: return null
        val n1 = dynamicPalette(resources, "neutral1") ?: return null
        val n2 = dynamicPalette(resources, "neutral2") ?: return null

        return if (dark) {
            val black = Color.BLACK
            val lp = if (amoled) false else true
            M3ColorScheme(
                primary = a1.tone(80),
                onPrimary = a1.tone(20),
                primaryContainer = a1.tone(30),
                onPrimaryContainer = a1.tone(90),
                secondary = a2.tone(80),
                onSecondary = a2.tone(20),
                secondaryContainer = a2.tone(30),
                onSecondaryContainer = a2.tone(90),
                tertiary = a3.tone(80),
                onTertiary = a3.tone(20),
                tertiaryContainer = a3.tone(30),
                onTertiaryContainer = a3.tone(90),
                error = DARK_ERROR,
                onError = DARK_ON_ERROR,
                errorContainer = DARK_ERROR_CONTAINER,
                onErrorContainer = DARK_ON_ERROR_CONTAINER,
                background = if (amoled) black else n1.tone(6),
                onBackground = n1.tone(90),
                surface = if (amoled) black else n1.tone(6),
                onSurface = n1.tone(90),
                surfaceVariant = n2.tone(30),
                onSurfaceVariant = n2.tone(80),
                outline = n2.tone(60),
                outlineVariant = n2.tone(30),
                scrim = black,
                inverseSurface = n1.tone(90),
                inverseOnSurface = n1.tone(20),
                inversePrimary = a1.tone(40),
                surfaceDim = if (amoled) black else n1.tone(6),
                surfaceBright = n1.tone(24),
                surfaceContainerLowest = if (amoled) AMOLED_SURFACE_CONTAINER_LOWEST else n1.tone(4),
                surfaceContainerLow = if (amoled) AMOLED_SURFACE_CONTAINER_LOW else n1.tone(10),
                surfaceContainer = if (amoled) AMOLED_SURFACE_CONTAINER else n1.tone(12),
                surfaceContainerHigh = if (amoled) AMOLED_SURFACE_CONTAINER_HIGH else n1.tone(17),
                surfaceContainerHighest = if (amoled) AMOLED_SURFACE_CONTAINER_HIGHEST else n1.tone(22),
            )
        } else {
            M3ColorScheme(
                primary = a1.tone(40),
                onPrimary = a1.tone(100),
                primaryContainer = a1.tone(90),
                onPrimaryContainer = a1.tone(10),
                secondary = a2.tone(40),
                onSecondary = a2.tone(100),
                secondaryContainer = a2.tone(90),
                onSecondaryContainer = a2.tone(10),
                tertiary = a3.tone(40),
                onTertiary = a3.tone(100),
                tertiaryContainer = a3.tone(90),
                onTertiaryContainer = a3.tone(10),
                error = LIGHT_ERROR,
                onError = LIGHT_ON_ERROR,
                errorContainer = LIGHT_ERROR_CONTAINER,
                onErrorContainer = LIGHT_ON_ERROR_CONTAINER,
                background = n1.tone(98),
                onBackground = n1.tone(10),
                surface = n1.tone(98),
                onSurface = n1.tone(10),
                surfaceVariant = n2.tone(90),
                onSurfaceVariant = n2.tone(30),
                outline = n2.tone(50),
                outlineVariant = n2.tone(80),
                scrim = Color.BLACK,
                inverseSurface = n1.tone(20),
                inverseOnSurface = n1.tone(95),
                inversePrimary = a1.tone(80),
                surfaceDim = n1.tone(87),
                surfaceBright = n1.tone(98),
                surfaceContainerLowest = n1.tone(100),
                surfaceContainerLow = n1.tone(96),
                surfaceContainer = n1.tone(94),
                surfaceContainerHigh = n1.tone(92),
                surfaceContainerHighest = n1.tone(90),
            )
        }
    }

    private fun dynamicPalette(resources: Resources, prefix: String): DynamicPalette? {
        val tones = HashMap<Int, Int>()
        for (tone in SYSTEM_TONES) {
            val id = resources.getIdentifier("system_${prefix}_$tone", "color", "android")
            if (id != 0) {
                @Suppress("DEPRECATION")
                val color = resources.getColor(id)
                if (color != 0) tones[tone] = color
            }
        }
        return if (tones.isEmpty()) null else DynamicPalette(tones)
    }

    private class DynamicPalette(private val tones: Map<Int, Int>) {

        fun tone(tone: Int): Int {
            val wanted = tone.coerceIn(0, 100)
            val exact = tones[wanted]
            if (exact != null) return exact

            var lower: Int? = null
            var upper: Int? = null
            for (known in tones.keys) {
                if (known < wanted && (lower == null || known > lower!!)) lower = known
                if (known > wanted && (upper == null || known < upper!!)) upper = known
            }

            val low = lower
            val high = upper
            val base = when {
                low != null && high != null -> {
                    val fraction = (wanted - low).toFloat() / (high - low).toFloat()
                    val labA = DoubleArray(3)
                    val labB = DoubleArray(3)
                    ColorUtils.colorToLAB(tones.getValue(low), labA)
                    ColorUtils.colorToLAB(tones.getValue(high), labB)
                    val lab = DoubleArray(3)
                    for (i in 0..2) lab[i] = labA[i] + (labB[i] - labA[i]) * fraction
                    ColorUtils.LABToColor(lab[0], lab[1], lab[2])
                }
                low != null -> tones.getValue(low)
                high != null -> tones.getValue(high)
                else -> return Color.GRAY
            }
            return withTone(base, wanted)
        }

        private fun withTone(color: Int, tone: Int): Int {
            val lab = DoubleArray(3)
            ColorUtils.colorToLAB(color, lab)
            lab[0] = tone.toDouble()
            return ColorUtils.LABToColor(lab[0], lab[1], lab[2])
        }
    }

    private val LIGHT_ERROR = 0xFFB3261E.toInt()
    private val LIGHT_ON_ERROR = 0xFFFFFFFF.toInt()
    private val LIGHT_ERROR_CONTAINER = 0xFFF9DEDC.toInt()
    private val LIGHT_ON_ERROR_CONTAINER = 0xFF410E0B.toInt()
    private val DARK_ERROR = 0xFFF2B8B5.toInt()
    private val DARK_ON_ERROR = 0xFF601410.toInt()
    private val DARK_ERROR_CONTAINER = 0xFF8C1D18.toInt()
    private val DARK_ON_ERROR_CONTAINER = 0xFFF9DEDC.toInt()

    private val BASELINE_LIGHT = M3ColorScheme(
        primary = 0xFF6750A4.toInt(),
        onPrimary = 0xFFFFFFFF.toInt(),
        primaryContainer = 0xFFEADDFF.toInt(),
        onPrimaryContainer = 0xFF21005D.toInt(),
        secondary = 0xFF625B71.toInt(),
        onSecondary = 0xFFFFFFFF.toInt(),
        secondaryContainer = 0xFFE8DEF8.toInt(),
        onSecondaryContainer = 0xFF1D192B.toInt(),
        tertiary = 0xFF7D5260.toInt(),
        onTertiary = 0xFFFFFFFF.toInt(),
        tertiaryContainer = 0xFFFFD8E4.toInt(),
        onTertiaryContainer = 0xFF31111D.toInt(),
        error = LIGHT_ERROR,
        onError = LIGHT_ON_ERROR,
        errorContainer = LIGHT_ERROR_CONTAINER,
        onErrorContainer = LIGHT_ON_ERROR_CONTAINER,
        background = 0xFFFEF7FF.toInt(),
        onBackground = 0xFF1D1B20.toInt(),
        surface = 0xFFFEF7FF.toInt(),
        onSurface = 0xFF1D1B20.toInt(),
        surfaceVariant = 0xFFE7E0EC.toInt(),
        onSurfaceVariant = 0xFF49454F.toInt(),
        outline = 0xFF79747E.toInt(),
        outlineVariant = 0xFFCAC4D0.toInt(),
        scrim = 0xFF000000.toInt(),
        inverseSurface = 0xFF322F35.toInt(),
        inverseOnSurface = 0xFFF5EFF7.toInt(),
        inversePrimary = 0xFFD0BCFF.toInt(),
        surfaceDim = 0xFFDED8E1.toInt(),
        surfaceBright = 0xFFFEF7FF.toInt(),
        surfaceContainerLowest = 0xFFFFFFFF.toInt(),
        surfaceContainerLow = 0xFFF7F2FA.toInt(),
        surfaceContainer = 0xFFF3EDF7.toInt(),
        surfaceContainerHigh = 0xFFECE6F0.toInt(),
        surfaceContainerHighest = 0xFFE6E0E9.toInt(),
    )

    private val BASELINE_DARK = M3ColorScheme(
        primary = 0xFFD0BCFF.toInt(),
        onPrimary = 0xFF381E72.toInt(),
        primaryContainer = 0xFF4F378B.toInt(),
        onPrimaryContainer = 0xFFEADDFF.toInt(),
        secondary = 0xFFCCC2DC.toInt(),
        onSecondary = 0xFF332D41.toInt(),
        secondaryContainer = 0xFF4A4458.toInt(),
        onSecondaryContainer = 0xFFE8DEF8.toInt(),
        tertiary = 0xFFEFB8C8.toInt(),
        onTertiary = 0xFF492532.toInt(),
        tertiaryContainer = 0xFF633B48.toInt(),
        onTertiaryContainer = 0xFFFFD8E4.toInt(),
        error = DARK_ERROR,
        onError = DARK_ON_ERROR,
        errorContainer = DARK_ERROR_CONTAINER,
        onErrorContainer = DARK_ON_ERROR_CONTAINER,
        background = 0xFF141218.toInt(),
        onBackground = 0xFFE6E0E9.toInt(),
        surface = 0xFF141218.toInt(),
        onSurface = 0xFFE6E0E9.toInt(),
        surfaceVariant = 0xFF49454F.toInt(),
        onSurfaceVariant = 0xFFCAC4D0.toInt(),
        outline = 0xFF938F99.toInt(),
        outlineVariant = 0xFF49454F.toInt(),
        scrim = 0xFF000000.toInt(),
        inverseSurface = 0xFFE6E0E9.toInt(),
        inverseOnSurface = 0xFF322F35.toInt(),
        inversePrimary = 0xFF6750A4.toInt(),
        surfaceDim = 0xFF141218.toInt(),
        surfaceBright = 0xFF3B383E.toInt(),
        surfaceContainerLowest = 0xFF0F0D13.toInt(),
        surfaceContainerLow = 0xFF1D1B20.toInt(),
        surfaceContainer = 0xFF211F26.toInt(),
        surfaceContainerHigh = 0xFF2B2930.toInt(),
        surfaceContainerHighest = 0xFF36343B.toInt(),
    )

    private val BASELINE_DARK_AMOLED = BASELINE_DARK.copy(
        background = 0xFF000000.toInt(),
        surface = 0xFF000000.toInt(),
        surfaceDim = 0xFF000000.toInt(),
        surfaceBright = 0xFF2A272E.toInt(),
        surfaceContainerLowest = 0xFF000000.toInt(),
        surfaceContainerLow = 0xFF050505.toInt(),
        surfaceContainer = 0xFF0B0B0B.toInt(),
        surfaceContainerHigh = 0xFF111111.toInt(),
        surfaceContainerHighest = 0xFF171717.toInt(),
    )
}
