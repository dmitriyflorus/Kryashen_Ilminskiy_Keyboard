package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils

/**
 * Multi-layered liquid-glass palette.
 * backdropTop/Mid/Bottom and popupBase are strictly opaque (alpha = 255)
 * to eliminate black-square compositor artifacts on Android/OriginOS IME windows.
 * Glass refraction depth is achieved via 3-point ambient glow mesh, translucent frosted fills,
 * top specular catch-light highlights, luminous rim borders, and Canvas soft shadows.
 */
enum class GlassOrnamentStyle {
    NONE,
    KRYASHEN_WEAVE
}

data class GlassPalette(
    val isDark: Boolean,
    val backdropTop: Int,
    val backdropMid: Int,
    val backdropBottom: Int,
    val backdropGlowLeft: Int,
    val backdropGlowRight: Int,
    val backdropGlowCenter: Int,
    val topBarBg: Int,
    val topBarBorder: Int,
    val keyFillTop: Int,
    val keyFillBottom: Int,
    val keySpecularTop: Int,
    val keyTopCatchlight: Int,
    val keyPressedTop: Int,
    val keyPressedBottom: Int,
    val keyBorderTop: Int,
    val keyBorderBottom: Int,
    val keyPressedBorder: Int,
    val keyShadow: Int,
    val fnKeyFillTop: Int,
    val fnKeyFillBottom: Int,
    val fnKeyBorderTop: Int,
    val fnKeyBorderBottom: Int,
    val actionFillTop: Int,
    val actionFillBottom: Int,
    val actionBorder: Int,
    val actionText: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textHintMuted: Int,
    val textHintPriority: Int,
    val accent: Int,
    val accentSoft: Int,
    val popupBase: Int,
    val popupFillTop: Int,
    val popupFillBottom: Int,
    val popupBorderTop: Int,
    val popupBorderBottom: Int,
    val popupSelectedFill: Int,
    val popupSelectedBorder: Int,
    val popupSelectedText: Int,
    val popupText: Int,
    val chipFill: Int,
    val chipAutoFill: Int,
    val chipAutoBorder: Int,
    val panelCardFill: Int,
    val panelCardPinnedFill: Int,
    val panelCardBorder: Int,
    val ornamentStyle: GlassOrnamentStyle = GlassOrnamentStyle.NONE,
    val ornamentPrimary: Int = 0x00000000,
    val ornamentSecondary: Int = 0x00000000
)

object GlassThemes {

    fun resolve(context: Context, id: GlassThemeId): GlassPalette {
        return when (id) {
            GlassThemeId.OBSIDIAN -> obsidian()
            GlassThemeId.KRYASHEN -> kryashen()
            GlassThemeId.FROST -> frost()
            GlassThemeId.AURORA -> aurora()
            GlassThemeId.MATERIAL_YOU -> materialYou(context)
        }
    }

    private fun obsidian(): GlassPalette = GlassPalette(
        isDark = true,
        backdropTop = Color.parseColor("#FF0E1420"),
        backdropMid = Color.parseColor("#FF0A0F18"),
        backdropBottom = Color.parseColor("#FF070A11"),
        backdropGlowLeft = Color.parseColor("#443B82F6"),
        backdropGlowRight = Color.parseColor("#3806B6D4"),
        backdropGlowCenter = Color.parseColor("#2A6366F1"),
        topBarBg = Color.parseColor("#16FFFFFF"),
        topBarBorder = Color.parseColor("#2EFFFFFF"),
        keyFillTop = Color.parseColor("#34FFFFFF"),
        keyFillBottom = Color.parseColor("#15FFFFFF"),
        keySpecularTop = Color.parseColor("#26FFFFFF"),
        keyTopCatchlight = Color.parseColor("#88FFFFFF"),
        keyPressedTop = Color.parseColor("#6860A5FA"),
        keyPressedBottom = Color.parseColor("#342563EB"),
        keyBorderTop = Color.parseColor("#54FFFFFF"),
        keyBorderBottom = Color.parseColor("#16FFFFFF"),
        keyPressedBorder = Color.parseColor("#DD93C5FD"),
        keyShadow = Color.parseColor("#5A000000"),
        fnKeyFillTop = Color.parseColor("#1EFFFFFF"),
        fnKeyFillBottom = Color.parseColor("#0DFFFFFF"),
        fnKeyBorderTop = Color.parseColor("#32FFFFFF"),
        fnKeyBorderBottom = Color.parseColor("#10FFFFFF"),
        actionFillTop = Color.parseColor("#E63B82F6"),
        actionFillBottom = Color.parseColor("#D91D4ED8"),
        actionBorder = Color.parseColor("#CCBFDBFE"),
        actionText = Color.parseColor("#FFFFFFFF"),
        textPrimary = Color.parseColor("#FFF8FAFC"),
        textSecondary = Color.parseColor("#FFB4C4DC"),
        textHintMuted = Color.parseColor("#78CBD5E1"),
        textHintPriority = Color.parseColor("#E67DD3FC"),
        accent = Color.parseColor("#FF7CC4FF"),
        accentSoft = Color.parseColor("#347CC4FF"),
        popupBase = Color.parseColor("#FF141D2E"),
        popupFillTop = Color.parseColor("#42FFFFFF"),
        popupFillBottom = Color.parseColor("#18FFFFFF"),
        popupBorderTop = Color.parseColor("#80FFFFFF"),
        popupBorderBottom = Color.parseColor("#28FFFFFF"),
        popupSelectedFill = Color.parseColor("#EE3B82F6"),
        popupSelectedBorder = Color.parseColor("#DDBFDBFE"),
        popupSelectedText = Color.parseColor("#FFFFFFFF"),
        popupText = Color.parseColor("#FFF8FAFC"),
        chipFill = Color.parseColor("#1AFFFFFF"),
        chipAutoFill = Color.parseColor("#383B82F6"),
        chipAutoBorder = Color.parseColor("#997CC4FF"),
        panelCardFill = Color.parseColor("#1AFFFFFF"),
        panelCardPinnedFill = Color.parseColor("#2E3B82F6"),
        panelCardBorder = Color.parseColor("#30FFFFFF")
    )


    /**
     * Современное кряшенское стекло по мотивам народного костюма:
     * глубокий бархатный камзул (основа), кумачово-рубиновое браное ткачество (кызыл),
     * чеканное серебро монетных украшений (тянкя) и золотой позумент сюрякя (ука).
     */
    private fun kryashen(): GlassPalette = GlassPalette(
        isDark = true,
        backdropTop = Color.parseColor("#FF1C0C14"),
        backdropMid = Color.parseColor("#FF140A12"),
        backdropBottom = Color.parseColor("#FF0D0810"),
        backdropGlowLeft = Color.parseColor("#54B91C3C"),
        backdropGlowRight = Color.parseColor("#40C8922E"),
        backdropGlowCenter = Color.parseColor("#321E4E68"),
        topBarBg = Color.parseColor("#244A1424"),
        topBarBorder = Color.parseColor("#52F5C469"),
        keyFillTop = Color.parseColor("#38FFF4F6"),
        keyFillBottom = Color.parseColor("#16E8B4BE"),
        keySpecularTop = Color.parseColor("#28FFF8EE"),
        keyTopCatchlight = Color.parseColor("#B8FDE68A"),
        keyPressedTop = Color.parseColor("#88DC2648"),
        keyPressedBottom = Color.parseColor("#489F1239"),
        keyBorderTop = Color.parseColor("#70F3E8EC"),
        keyBorderBottom = Color.parseColor("#26E09F5A"),
        keyPressedBorder = Color.parseColor("#F0FDE68A"),
        keyShadow = Color.parseColor("#66080205"),
        fnKeyFillTop = Color.parseColor("#2A9F2A44"),
        fnKeyFillBottom = Color.parseColor("#165E1426"),
        fnKeyBorderTop = Color.parseColor("#54E6C280"),
        fnKeyBorderBottom = Color.parseColor("#1CF3D5DC"),
        actionFillTop = Color.parseColor("#EED62848"),
        actionFillBottom = Color.parseColor("#E0961230"),
        actionBorder = Color.parseColor("#E8FDE68A"),
        actionText = Color.parseColor("#FFFFFBF5"),
        textPrimary = Color.parseColor("#FFFFF9F5"),
        textSecondary = Color.parseColor("#FFE4CFD5"),
        textHintMuted = Color.parseColor("#A8EBD6DC"),
        textHintPriority = Color.parseColor("#F5FCD34D"),
        accent = Color.parseColor("#FFF5C469"),
        accentSoft = Color.parseColor("#3CD62848"),
        popupBase = Color.parseColor("#FF240F19"),
        popupFillTop = Color.parseColor("#48FFF2F4"),
        popupFillBottom = Color.parseColor("#1E8A1D38"),
        popupBorderTop = Color.parseColor("#ACF5D08A"),
        popupBorderBottom = Color.parseColor("#3EE2C8CF"),
        popupSelectedFill = Color.parseColor("#EED62848"),
        popupSelectedBorder = Color.parseColor("#F0FDE68A"),
        popupSelectedText = Color.parseColor("#FFFFFFFF"),
        popupText = Color.parseColor("#FFFFF9F5"),
        chipFill = Color.parseColor("#20FFF0F3"),
        chipAutoFill = Color.parseColor("#46C81E3E"),
        chipAutoBorder = Color.parseColor("#C2F5C469"),
        panelCardFill = Color.parseColor("#20FFF0F3"),
        panelCardPinnedFill = Color.parseColor("#40C81E3E"),
        panelCardBorder = Color.parseColor("#48F5C469"),
        ornamentStyle = GlassOrnamentStyle.KRYASHEN_WEAVE,
        ornamentPrimary = Color.parseColor("#FFF5C469"),
        ornamentSecondary = Color.parseColor("#FFF2E7EB")
    )

    private fun frost(): GlassPalette = GlassPalette(
        isDark = false,
        backdropTop = Color.parseColor("#FFE2ECF8"),
        backdropMid = Color.parseColor("#FFD9E4F4"),
        backdropBottom = Color.parseColor("#FFCEDBEF"),
        backdropGlowLeft = Color.parseColor("#4260A5FA"),
        backdropGlowRight = Color.parseColor("#3838BDF8"),
        backdropGlowCenter = Color.parseColor("#26818CF8"),
        topBarBg = Color.parseColor("#74FFFFFF"),
        topBarBorder = Color.parseColor("#B8FFFFFF"),
        keyFillTop = Color.parseColor("#EEFFFFFF"),
        keyFillBottom = Color.parseColor("#B8F1F6FF"),
        keySpecularTop = Color.parseColor("#78FFFFFF"),
        keyTopCatchlight = Color.parseColor("#FFFFFFFF"),
        keyPressedTop = Color.parseColor("#CC93C5FD"),
        keyPressedBottom = Color.parseColor("#9960A5FA"),
        keyBorderTop = Color.parseColor("#FFFFFFFF"),
        keyBorderBottom = Color.parseColor("#5594A3B8"),
        keyPressedBorder = Color.parseColor("#DD2563EB"),
        keyShadow = Color.parseColor("#221E293B"),
        fnKeyFillTop = Color.parseColor("#A8DCE7F7"),
        fnKeyFillBottom = Color.parseColor("#88C6D6EC"),
        fnKeyBorderTop = Color.parseColor("#D8FFFFFF"),
        fnKeyBorderBottom = Color.parseColor("#4864748B"),
        actionFillTop = Color.parseColor("#EE2563EB"),
        actionFillBottom = Color.parseColor("#E01D4ED8"),
        actionBorder = Color.parseColor("#CCBFDBFE"),
        actionText = Color.parseColor("#FFFFFFFF"),
        textPrimary = Color.parseColor("#FF0F172A"),
        textSecondary = Color.parseColor("#FF475569"),
        textHintMuted = Color.parseColor("#88475569"),
        textHintPriority = Color.parseColor("#EE1D4ED8"),
        accent = Color.parseColor("#FF2563EB"),
        accentSoft = Color.parseColor("#2A2563EB"),
        popupBase = Color.parseColor("#FFF2F6FC"),
        popupFillTop = Color.parseColor("#F5FFFFFF"),
        popupFillBottom = Color.parseColor("#CCE2ECF9"),
        popupBorderTop = Color.parseColor("#FFFFFFFF"),
        popupBorderBottom = Color.parseColor("#6894A3B8"),
        popupSelectedFill = Color.parseColor("#EE2563EB"),
        popupSelectedBorder = Color.parseColor("#BB93C5FD"),
        popupSelectedText = Color.parseColor("#FFFFFFFF"),
        popupText = Color.parseColor("#FF0F172A"),
        chipFill = Color.parseColor("#A4FFFFFF"),
        chipAutoFill = Color.parseColor("#322563EB"),
        chipAutoBorder = Color.parseColor("#AA2563EB"),
        panelCardFill = Color.parseColor("#C2FFFFFF"),
        panelCardPinnedFill = Color.parseColor("#302563EB"),
        panelCardBorder = Color.parseColor("#90FFFFFF")
    )

    private fun aurora(): GlassPalette = GlassPalette(
        isDark = true,
        backdropTop = Color.parseColor("#FF081720"),
        backdropMid = Color.parseColor("#FF07121A"),
        backdropBottom = Color.parseColor("#FF050C12"),
        backdropGlowLeft = Color.parseColor("#4810B981"),
        backdropGlowRight = Color.parseColor("#446366F1"),
        backdropGlowCenter = Color.parseColor("#3406B6D4"),
        topBarBg = Color.parseColor("#18A7F3D0"),
        topBarBorder = Color.parseColor("#325EEAD4"),
        keyFillTop = Color.parseColor("#32E6FAF6"),
        keyFillBottom = Color.parseColor("#1599F6E4"),
        keySpecularTop = Color.parseColor("#24FFFFFF"),
        keyTopCatchlight = Color.parseColor("#88CCFBF1"),
        keyPressedTop = Color.parseColor("#642DD4BF"),
        keyPressedBottom = Color.parseColor("#320D9488"),
        keyBorderTop = Color.parseColor("#5CA7F3D0"),
        keyBorderBottom = Color.parseColor("#185EEAD4"),
        keyPressedBorder = Color.parseColor("#EE5EEAD4"),
        keyShadow = Color.parseColor("#5C000000"),
        fnKeyFillTop = Color.parseColor("#1FCBD5E1"),
        fnKeyFillBottom = Color.parseColor("#0D94A3B8"),
        fnKeyBorderTop = Color.parseColor("#3699F6E4"),
        fnKeyBorderBottom = Color.parseColor("#12FFFFFF"),
        actionFillTop = Color.parseColor("#E60D9488"),
        actionFillBottom = Color.parseColor("#D90F766E"),
        actionBorder = Color.parseColor("#CC99F6E4"),
        actionText = Color.parseColor("#FFFFFFFF"),
        textPrimary = Color.parseColor("#FFF0FDFA"),
        textSecondary = Color.parseColor("#FF99D6CE"),
        textHintMuted = Color.parseColor("#78A7C4C0"),
        textHintPriority = Color.parseColor("#EE5EEAD4"),
        accent = Color.parseColor("#FF5EEAD4"),
        accentSoft = Color.parseColor("#302DD4BF"),
        popupBase = Color.parseColor("#FF0E232B"),
        popupFillTop = Color.parseColor("#3ECCFBF1"),
        popupFillBottom = Color.parseColor("#165EEAD4"),
        popupBorderTop = Color.parseColor("#8099F6E4"),
        popupBorderBottom = Color.parseColor("#2A5EEAD4"),
        popupSelectedFill = Color.parseColor("#EE0D9488"),
        popupSelectedBorder = Color.parseColor("#DD99F6E4"),
        popupSelectedText = Color.parseColor("#FFFFFFFF"),
        popupText = Color.parseColor("#FFF0FDFA"),
        chipFill = Color.parseColor("#1AFFFFFF"),
        chipAutoFill = Color.parseColor("#3614B8A6"),
        chipAutoBorder = Color.parseColor("#995EEAD4"),
        panelCardFill = Color.parseColor("#1AFFFFFF"),
        panelCardPinnedFill = Color.parseColor("#3014B8A6"),
        panelCardBorder = Color.parseColor("#345EEAD4")
    )

    private fun materialYou(context: Context): GlassPalette {
        val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return if (night) obsidian() else frost()
        }
        val accentMain = ContextCompat.getColor(context, android.R.color.system_accent1_400)
        val accentLight = ContextCompat.getColor(context, android.R.color.system_accent1_200)
        val accentDeep = ContextCompat.getColor(context, android.R.color.system_accent1_600)
        val accent2 = ContextCompat.getColor(context, android.R.color.system_accent2_300)
        val neutral900 = ContextCompat.getColor(context, android.R.color.system_neutral1_900)
        val neutral800 = ContextCompat.getColor(context, android.R.color.system_neutral1_800)
        val neutral100 = ContextCompat.getColor(context, android.R.color.system_neutral1_100)
        val neutral200 = ContextCompat.getColor(context, android.R.color.system_neutral1_200)

        return if (night) {
            val baseDark = ColorUtils.blendARGB(neutral900, Color.BLACK, 0.35f) or 0xFF000000.toInt()
            val midDark = ColorUtils.blendARGB(neutral900, Color.BLACK, 0.50f) or 0xFF000000.toInt()
            val botDark = ColorUtils.blendARGB(neutral900, Color.BLACK, 0.64f) or 0xFF000000.toInt()
            GlassPalette(
                isDark = true,
                backdropTop = baseDark,
                backdropMid = midDark,
                backdropBottom = botDark,
                backdropGlowLeft = ColorUtils.setAlphaComponent(accentMain, 68),
                backdropGlowRight = ColorUtils.setAlphaComponent(accent2, 54),
                backdropGlowCenter = ColorUtils.setAlphaComponent(accentLight, 38),
                topBarBg = ColorUtils.setAlphaComponent(accentLight, 24),
                topBarBorder = ColorUtils.setAlphaComponent(accentLight, 50),
                keyFillTop = ColorUtils.setAlphaComponent(neutral100, 50),
                keyFillBottom = ColorUtils.setAlphaComponent(neutral100, 22),
                keySpecularTop = Color.parseColor("#24FFFFFF"),
                keyTopCatchlight = ColorUtils.setAlphaComponent(accentLight, 130),
                keyPressedTop = ColorUtils.setAlphaComponent(accentMain, 108),
                keyPressedBottom = ColorUtils.setAlphaComponent(accentMain, 54),
                keyBorderTop = ColorUtils.setAlphaComponent(accentLight, 92),
                keyBorderBottom = Color.parseColor("#16FFFFFF"),
                keyPressedBorder = ColorUtils.setAlphaComponent(accentLight, 220),
                keyShadow = Color.parseColor("#58000000"),
                fnKeyFillTop = ColorUtils.setAlphaComponent(neutral200, 32),
                fnKeyFillBottom = ColorUtils.setAlphaComponent(neutral200, 14),
                fnKeyBorderTop = ColorUtils.setAlphaComponent(accentLight, 54),
                fnKeyBorderBottom = Color.parseColor("#12FFFFFF"),
                actionFillTop = ColorUtils.setAlphaComponent(accentMain, 232),
                actionFillBottom = ColorUtils.setAlphaComponent(accentDeep, 222),
                actionBorder = ColorUtils.setAlphaComponent(accentLight, 195),
                actionText = Color.WHITE,
                textPrimary = Color.parseColor("#FFF8FAFC"),
                textSecondary = ColorUtils.setAlphaComponent(neutral100, 185),
                textHintMuted = ColorUtils.setAlphaComponent(neutral100, 122),
                textHintPriority = ColorUtils.setAlphaComponent(accentLight, 235),
                accent = accentLight,
                accentSoft = ColorUtils.setAlphaComponent(accentMain, 56),
                popupBase = (neutral800 or 0xFF000000.toInt()),
                popupFillTop = ColorUtils.setAlphaComponent(neutral100, 62),
                popupFillBottom = ColorUtils.setAlphaComponent(neutral100, 24),
                popupBorderTop = ColorUtils.setAlphaComponent(accentLight, 132),
                popupBorderBottom = ColorUtils.setAlphaComponent(accentLight, 44),
                popupSelectedFill = ColorUtils.setAlphaComponent(accentMain, 238),
                popupSelectedBorder = ColorUtils.setAlphaComponent(accentLight, 215),
                popupSelectedText = Color.WHITE,
                popupText = Color.WHITE,
                chipFill = ColorUtils.setAlphaComponent(neutral100, 28),
                chipAutoFill = ColorUtils.setAlphaComponent(accentMain, 60),
                chipAutoBorder = ColorUtils.setAlphaComponent(accentLight, 155),
                panelCardFill = ColorUtils.setAlphaComponent(neutral100, 28),
                panelCardPinnedFill = ColorUtils.setAlphaComponent(accentMain, 60),
                panelCardBorder = ColorUtils.setAlphaComponent(accentLight, 58)
            )
        } else {
            val topLight = ColorUtils.blendARGB(neutral100, Color.WHITE, 0.25f) or 0xFF000000.toInt()
            val midLight = (neutral100 or 0xFF000000.toInt())
            val botLight = ColorUtils.blendARGB(neutral200, neutral100, 0.45f) or 0xFF000000.toInt()
            GlassPalette(
                isDark = false,
                backdropTop = topLight,
                backdropMid = midLight,
                backdropBottom = botLight,
                backdropGlowLeft = ColorUtils.setAlphaComponent(accentMain, 58),
                backdropGlowRight = ColorUtils.setAlphaComponent(accentLight, 52),
                backdropGlowCenter = ColorUtils.setAlphaComponent(accent2, 36),
                topBarBg = Color.parseColor("#78FFFFFF"),
                topBarBorder = Color.parseColor("#B8FFFFFF"),
                keyFillTop = Color.parseColor("#EEFFFFFF"),
                keyFillBottom = Color.parseColor("#BCFFFFFF"),
                keySpecularTop = Color.parseColor("#72FFFFFF"),
                keyTopCatchlight = Color.WHITE,
                keyPressedTop = ColorUtils.setAlphaComponent(accentLight, 195),
                keyPressedBottom = ColorUtils.setAlphaComponent(accentMain, 145),
                keyBorderTop = Color.WHITE,
                keyBorderBottom = ColorUtils.setAlphaComponent(accentDeep, 62),
                keyPressedBorder = ColorUtils.setAlphaComponent(accentDeep, 215),
                keyShadow = Color.parseColor("#240F172A"),
                fnKeyFillTop = ColorUtils.setAlphaComponent(neutral200, 195),
                fnKeyFillBottom = ColorUtils.setAlphaComponent(neutral200, 150),
                fnKeyBorderTop = Color.parseColor("#D4FFFFFF"),
                fnKeyBorderBottom = ColorUtils.setAlphaComponent(accentDeep, 52),
                actionFillTop = ColorUtils.setAlphaComponent(accentDeep, 236),
                actionFillBottom = ColorUtils.setAlphaComponent(accentMain, 228),
                actionBorder = ColorUtils.setAlphaComponent(accentLight, 195),
                actionText = Color.WHITE,
                textPrimary = Color.parseColor("#FF0F172A"),
                textSecondary = Color.parseColor("#FF475569"),
                textHintMuted = Color.parseColor("#88475569"),
                textHintPriority = accentDeep,
                accent = accentDeep,
                accentSoft = ColorUtils.setAlphaComponent(accentDeep, 44),
                popupBase = Color.parseColor("#FFF4F7FB"),
                popupFillTop = Color.parseColor("#F5FFFFFF"),
                popupFillBottom = ColorUtils.setAlphaComponent(neutral100, 228),
                popupBorderTop = Color.WHITE,
                popupBorderBottom = ColorUtils.setAlphaComponent(accentDeep, 84),
                popupSelectedFill = ColorUtils.setAlphaComponent(accentDeep, 238),
                popupSelectedBorder = ColorUtils.setAlphaComponent(accentLight, 195),
                popupSelectedText = Color.WHITE,
                popupText = Color.parseColor("#FF0F172A"),
                chipFill = Color.parseColor("#ACFFFFFF"),
                chipAutoFill = ColorUtils.setAlphaComponent(accentDeep, 44),
                chipAutoBorder = ColorUtils.setAlphaComponent(accentDeep, 160),
                panelCardFill = Color.parseColor("#C6FFFFFF"),
                panelCardPinnedFill = ColorUtils.setAlphaComponent(accentDeep, 44),
                panelCardBorder = Color.parseColor("#90FFFFFF")
            )
        }
    }
}
