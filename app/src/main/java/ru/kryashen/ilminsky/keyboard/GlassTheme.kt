package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils

/**
 * Multi-layered glassmorphism palette.
 * IMPORTANT: backdropTop/Mid/Bottom and popupBase are strictly opaque (alpha = 255)
 * to eliminate black-square compositor artifacts on Android/OriginOS IME windows.
 * Glass depth is achieved via layered translucent gradients, specular top highlights,
 * subtle rim strokes, and soft Canvas-drawn shadows (zero RenderEffect/FLAG_BLUR_BEHIND).
 */
data class GlassPalette(
    val isDark: Boolean,
    val backdropTop: Int,
    val backdropMid: Int,
    val backdropBottom: Int,
    val backdropGlowLeft: Int,
    val backdropGlowRight: Int,
    val topBarBg: Int,
    val topBarBorder: Int,
    val keyFillTop: Int,
    val keyFillBottom: Int,
    val keySpecularTop: Int,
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
    val textHintSymbol: Int,
    val textHintLetter: Int,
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
    val panelCardBorder: Int
)

object GlassThemes {

    fun resolve(context: Context, id: GlassThemeId): GlassPalette {
        return when (id) {
            GlassThemeId.OBSIDIAN -> obsidian()
            GlassThemeId.FROST -> frost()
            GlassThemeId.AURORA -> aurora()
            GlassThemeId.MATERIAL_YOU -> materialYou(context)
        }
    }

    private fun obsidian(): GlassPalette = GlassPalette(
        isDark = true,
        backdropTop = Color.parseColor("#FF0F141E"),
        backdropMid = Color.parseColor("#FF0B0F17"),
        backdropBottom = Color.parseColor("#FF080B12"),
        backdropGlowLeft = Color.parseColor("#2A3B82F6"),
        backdropGlowRight = Color.parseColor("#2214B8A6"),
        topBarBg = Color.parseColor("#18FFFFFF"),
        topBarBorder = Color.parseColor("#24FFFFFF"),
        keyFillTop = Color.parseColor("#30FFFFFF"),
        keyFillBottom = Color.parseColor("#16FFFFFF"),
        keySpecularTop = Color.parseColor("#20FFFFFF"),
        keyPressedTop = Color.parseColor("#587CC4FF"),
        keyPressedBottom = Color.parseColor("#307CC4FF"),
        keyBorderTop = Color.parseColor("#48FFFFFF"),
        keyBorderBottom = Color.parseColor("#14FFFFFF"),
        keyPressedBorder = Color.parseColor("#CC7CC4FF"),
        keyShadow = Color.parseColor("#52000000"),
        fnKeyFillTop = Color.parseColor("#1EFFFFFF"),
        fnKeyFillBottom = Color.parseColor("#0EFFFFFF"),
        fnKeyBorderTop = Color.parseColor("#30FFFFFF"),
        fnKeyBorderBottom = Color.parseColor("#0EFFFFFF"),
        actionFillTop = Color.parseColor("#D83B82F6"),
        actionFillBottom = Color.parseColor("#CC1D4ED8"),
        actionBorder = Color.parseColor("#AA93C5FD"),
        actionText = Color.parseColor("#FFFFFFFF"),
        textPrimary = Color.parseColor("#FFF4F7FC"),
        textSecondary = Color.parseColor("#FFB4C0D4"),
        textHintSymbol = Color.parseColor("#88CBD5E1"),
        textHintLetter = Color.parseColor("#AA7DD3FC"),
        textHintPriority = Color.parseColor("#EEBAE6FD"),
        accent = Color.parseColor("#FF7CC4FF"),
        accentSoft = Color.parseColor("#307CC4FF"),
        popupBase = Color.parseColor("#FF161E2E"),
        popupFillTop = Color.parseColor("#3CFFFFFF"),
        popupFillBottom = Color.parseColor("#16FFFFFF"),
        popupBorderTop = Color.parseColor("#70FFFFFF"),
        popupBorderBottom = Color.parseColor("#24FFFFFF"),
        popupSelectedFill = Color.parseColor("#E63B82F6"),
        popupSelectedBorder = Color.parseColor("#CCBAE6FD"),
        popupSelectedText = Color.parseColor("#FFFFFFFF"),
        popupText = Color.parseColor("#FFF8FAFC"),
        chipFill = Color.parseColor("#1AFFFFFF"),
        chipAutoFill = Color.parseColor("#323B82F6"),
        chipAutoBorder = Color.parseColor("#887CC4FF"),
        panelCardFill = Color.parseColor("#1AFFFFFF"),
        panelCardPinnedFill = Color.parseColor("#2A3B82F6"),
        panelCardBorder = Color.parseColor("#2EFFFFFF")
    )

    private fun frost(): GlassPalette = GlassPalette(
        isDark = false,
        backdropTop = Color.parseColor("#FFE4ECF7"),
        backdropMid = Color.parseColor("#FFDCE5F2"),
        backdropBottom = Color.parseColor("#FFD2DDEB"),
        backdropGlowLeft = Color.parseColor("#3360A5FA"),
        backdropGlowRight = Color.parseColor("#2838BDF8"),
        topBarBg = Color.parseColor("#70FFFFFF"),
        topBarBorder = Color.parseColor("#99FFFFFF"),
        keyFillTop = Color.parseColor("#E8FFFFFF"),
        keyFillBottom = Color.parseColor("#B8F4F8FF"),
        keySpecularTop = Color.parseColor("#66FFFFFF"),
        keyPressedTop = Color.parseColor("#CC93C5FD"),
        keyPressedBottom = Color.parseColor("#9960A5FA"),
        keyBorderTop = Color.parseColor("#FFFFFFFF"),
        keyBorderBottom = Color.parseColor("#5594A3B8"),
        keyPressedBorder = Color.parseColor("#DD2563EB"),
        keyShadow = Color.parseColor("#241E293B"),
        fnKeyFillTop = Color.parseColor("#A6DCE6F5"),
        fnKeyFillBottom = Color.parseColor("#88C8D6EB"),
        fnKeyBorderTop = Color.parseColor("#CCFFFFFF"),
        fnKeyBorderBottom = Color.parseColor("#4464748B"),
        actionFillTop = Color.parseColor("#E62563EB"),
        actionFillBottom = Color.parseColor("#D91D4ED8"),
        actionBorder = Color.parseColor("#BB93C5FD"),
        actionText = Color.parseColor("#FFFFFFFF"),
        textPrimary = Color.parseColor("#FF0F172A"),
        textSecondary = Color.parseColor("#FF475569"),
        textHintSymbol = Color.parseColor("#99475569"),
        textHintLetter = Color.parseColor("#CC1D4ED8"),
        textHintPriority = Color.parseColor("#FF1D4ED8"),
        accent = Color.parseColor("#FF2563EB"),
        accentSoft = Color.parseColor("#282563EB"),
        popupBase = Color.parseColor("#FFF2F6FC"),
        popupFillTop = Color.parseColor("#F0FFFFFF"),
        popupFillBottom = Color.parseColor("#CCE2EBF8"),
        popupBorderTop = Color.parseColor("#FFFFFFFF"),
        popupBorderBottom = Color.parseColor("#6694A3B8"),
        popupSelectedFill = Color.parseColor("#EE2563EB"),
        popupSelectedBorder = Color.parseColor("#AA93C5FD"),
        popupSelectedText = Color.parseColor("#FFFFFFFF"),
        popupText = Color.parseColor("#FF0F172A"),
        chipFill = Color.parseColor("#99FFFFFF"),
        chipAutoFill = Color.parseColor("#302563EB"),
        chipAutoBorder = Color.parseColor("#992563EB"),
        panelCardFill = Color.parseColor("#B8FFFFFF"),
        panelCardPinnedFill = Color.parseColor("#302563EB"),
        panelCardBorder = Color.parseColor("#80FFFFFF")
    )

    private fun aurora(): GlassPalette = GlassPalette(
        isDark = true,
        backdropTop = Color.parseColor("#FF0A161F"),
        backdropMid = Color.parseColor("#FF09121B"),
        backdropBottom = Color.parseColor("#FF070D14"),
        backdropGlowLeft = Color.parseColor("#3610B981"),
        backdropGlowRight = Color.parseColor("#326366F1"),
        topBarBg = Color.parseColor("#18A7F3D0"),
        topBarBorder = Color.parseColor("#2C5EEAD4"),
        keyFillTop = Color.parseColor("#2CE2F8F5"),
        keyFillBottom = Color.parseColor("#14A7F3D0"),
        keySpecularTop = Color.parseColor("#1EFFFFFF"),
        keyPressedTop = Color.parseColor("#582DD4BF"),
        keyPressedBottom = Color.parseColor("#2C0D9488"),
        keyBorderTop = Color.parseColor("#52A7F3D0"),
        keyBorderBottom = Color.parseColor("#165EEAD4"),
        keyPressedBorder = Color.parseColor("#DD5EEAD4"),
        keyShadow = Color.parseColor("#58000000"),
        fnKeyFillTop = Color.parseColor("#1DCBD5E1"),
        fnKeyFillBottom = Color.parseColor("#0D94A3B8"),
        fnKeyBorderTop = Color.parseColor("#3099F6E4"),
        fnKeyBorderBottom = Color.parseColor("#10FFFFFF"),
        actionFillTop = Color.parseColor("#D80D9488"),
        actionFillBottom = Color.parseColor("#CC0F766E"),
        actionBorder = Color.parseColor("#AA5EEAD4"),
        actionText = Color.parseColor("#FFFFFFFF"),
        textPrimary = Color.parseColor("#FFF0FDFA"),
        textSecondary = Color.parseColor("#FF99D6CE"),
        textHintSymbol = Color.parseColor("#88A7C4C0"),
        textHintLetter = Color.parseColor("#BB5EEAD4"),
        textHintPriority = Color.parseColor("#EE99F6E4"),
        accent = Color.parseColor("#FF5EEAD4"),
        accentSoft = Color.parseColor("#2E2DD4BF"),
        popupBase = Color.parseColor("#FF10222A"),
        popupFillTop = Color.parseColor("#38CCFBF1"),
        popupFillBottom = Color.parseColor("#145EEAD4"),
        popupBorderTop = Color.parseColor("#7099F6E4"),
        popupBorderBottom = Color.parseColor("#245EEAD4"),
        popupSelectedFill = Color.parseColor("#E60D9488"),
        popupSelectedBorder = Color.parseColor("#CC99F6E4"),
        popupSelectedText = Color.parseColor("#FFFFFFFF"),
        popupText = Color.parseColor("#FFF0FDFA"),
        chipFill = Color.parseColor("#18FFFFFF"),
        chipAutoFill = Color.parseColor("#3214B8A6"),
        chipAutoBorder = Color.parseColor("#885EEAD4"),
        panelCardFill = Color.parseColor("#18FFFFFF"),
        panelCardPinnedFill = Color.parseColor("#2E14B8A6"),
        panelCardBorder = Color.parseColor("#305EEAD4")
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
        val neutral900 = ContextCompat.getColor(context, android.R.color.system_neutral1_900)
        val neutral800 = ContextCompat.getColor(context, android.R.color.system_neutral1_800)
        val neutral100 = ContextCompat.getColor(context, android.R.color.system_neutral1_100)
        val neutral200 = ContextCompat.getColor(context, android.R.color.system_neutral1_200)

        return if (night) {
            val baseDark = ColorUtils.blendARGB(neutral900, Color.BLACK, 0.35f) or 0xFF000000.toInt()
            val midDark = ColorUtils.blendARGB(neutral900, Color.BLACK, 0.50f) or 0xFF000000.toInt()
            val botDark = ColorUtils.blendARGB(neutral900, Color.BLACK, 0.62f) or 0xFF000000.toInt()
            GlassPalette(
                isDark = true,
                backdropTop = baseDark,
                backdropMid = midDark,
                backdropBottom = botDark,
                backdropGlowLeft = ColorUtils.setAlphaComponent(accentMain, 46),
                backdropGlowRight = ColorUtils.setAlphaComponent(accentLight, 34),
                topBarBg = ColorUtils.setAlphaComponent(accentLight, 24),
                topBarBorder = ColorUtils.setAlphaComponent(accentLight, 46),
                keyFillTop = ColorUtils.setAlphaComponent(neutral100, 46),
                keyFillBottom = ColorUtils.setAlphaComponent(neutral100, 22),
                keySpecularTop = Color.parseColor("#20FFFFFF"),
                keyPressedTop = ColorUtils.setAlphaComponent(accentMain, 96),
                keyPressedBottom = ColorUtils.setAlphaComponent(accentMain, 50),
                keyBorderTop = ColorUtils.setAlphaComponent(accentLight, 84),
                keyBorderBottom = Color.parseColor("#14FFFFFF"),
                keyPressedBorder = ColorUtils.setAlphaComponent(accentLight, 210),
                keyShadow = Color.parseColor("#54000000"),
                fnKeyFillTop = ColorUtils.setAlphaComponent(neutral200, 30),
                fnKeyFillBottom = ColorUtils.setAlphaComponent(neutral200, 14),
                fnKeyBorderTop = ColorUtils.setAlphaComponent(accentLight, 50),
                fnKeyBorderBottom = Color.parseColor("#10FFFFFF"),
                actionFillTop = ColorUtils.setAlphaComponent(accentMain, 220),
                actionFillBottom = ColorUtils.setAlphaComponent(accentDeep, 215),
                actionBorder = ColorUtils.setAlphaComponent(accentLight, 180),
                actionText = Color.WHITE,
                textPrimary = Color.parseColor("#FFF8FAFC"),
                textSecondary = ColorUtils.setAlphaComponent(neutral100, 185),
                textHintSymbol = ColorUtils.setAlphaComponent(neutral100, 138),
                textHintLetter = ColorUtils.setAlphaComponent(accentLight, 195),
                textHintPriority = ColorUtils.setAlphaComponent(accentLight, 245),
                accent = accentLight,
                accentSoft = ColorUtils.setAlphaComponent(accentMain, 52),
                popupBase = (neutral800 or 0xFF000000.toInt()),
                popupFillTop = ColorUtils.setAlphaComponent(neutral100, 56),
                popupFillBottom = ColorUtils.setAlphaComponent(neutral100, 22),
                popupBorderTop = ColorUtils.setAlphaComponent(accentLight, 120),
                popupBorderBottom = ColorUtils.setAlphaComponent(accentLight, 40),
                popupSelectedFill = ColorUtils.setAlphaComponent(accentMain, 232),
                popupSelectedBorder = ColorUtils.setAlphaComponent(accentLight, 210),
                popupSelectedText = Color.WHITE,
                popupText = Color.WHITE,
                chipFill = ColorUtils.setAlphaComponent(neutral100, 28),
                chipAutoFill = ColorUtils.setAlphaComponent(accentMain, 56),
                chipAutoBorder = ColorUtils.setAlphaComponent(accentLight, 145),
                panelCardFill = ColorUtils.setAlphaComponent(neutral100, 28),
                panelCardPinnedFill = ColorUtils.setAlphaComponent(accentMain, 56),
                panelCardBorder = ColorUtils.setAlphaComponent(accentLight, 54)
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
                backdropGlowLeft = ColorUtils.setAlphaComponent(accentMain, 44),
                backdropGlowRight = ColorUtils.setAlphaComponent(accentLight, 40),
                topBarBg = Color.parseColor("#78FFFFFF"),
                topBarBorder = Color.parseColor("#AAFFFFFF"),
                keyFillTop = Color.parseColor("#EAFFFFFF"),
                keyFillBottom = Color.parseColor("#BCFFFFFF"),
                keySpecularTop = Color.parseColor("#66FFFFFF"),
                keyPressedTop = ColorUtils.setAlphaComponent(accentLight, 190),
                keyPressedBottom = ColorUtils.setAlphaComponent(accentMain, 140),
                keyBorderTop = Color.WHITE,
                keyBorderBottom = ColorUtils.setAlphaComponent(accentDeep, 60),
                keyPressedBorder = ColorUtils.setAlphaComponent(accentDeep, 210),
                keyShadow = Color.parseColor("#240F172A"),
                fnKeyFillTop = ColorUtils.setAlphaComponent(neutral200, 195),
                fnKeyFillBottom = ColorUtils.setAlphaComponent(neutral200, 150),
                fnKeyBorderTop = Color.parseColor("#CCFFFFFF"),
                fnKeyBorderBottom = ColorUtils.setAlphaComponent(accentDeep, 48),
                actionFillTop = ColorUtils.setAlphaComponent(accentDeep, 232),
                actionFillBottom = ColorUtils.setAlphaComponent(accentMain, 224),
                actionBorder = ColorUtils.setAlphaComponent(accentLight, 185),
                actionText = Color.WHITE,
                textPrimary = Color.parseColor("#FF0F172A"),
                textSecondary = Color.parseColor("#FF475569"),
                textHintSymbol = Color.parseColor("#99475569"),
                textHintLetter = ColorUtils.setAlphaComponent(accentDeep, 200),
                textHintPriority = accentDeep,
                accent = accentDeep,
                accentSoft = ColorUtils.setAlphaComponent(accentDeep, 42),
                popupBase = Color.parseColor("#FFF4F7FB"),
                popupFillTop = Color.parseColor("#F2FFFFFF"),
                popupFillBottom = ColorUtils.setAlphaComponent(neutral100, 225),
                popupBorderTop = Color.WHITE,
                popupBorderBottom = ColorUtils.setAlphaComponent(accentDeep, 80),
                popupSelectedFill = ColorUtils.setAlphaComponent(accentDeep, 235),
                popupSelectedBorder = ColorUtils.setAlphaComponent(accentLight, 190),
                popupSelectedText = Color.WHITE,
                popupText = Color.parseColor("#FF0F172A"),
                chipFill = Color.parseColor("#AAFFFFFF"),
                chipAutoFill = ColorUtils.setAlphaComponent(accentDeep, 42),
                chipAutoBorder = ColorUtils.setAlphaComponent(accentDeep, 155),
                panelCardFill = Color.parseColor("#C4FFFFFF"),
                panelCardPinnedFill = ColorUtils.setAlphaComponent(accentDeep, 42),
                panelCardBorder = Color.parseColor("#88FFFFFF")
            )
        }
    }
}
