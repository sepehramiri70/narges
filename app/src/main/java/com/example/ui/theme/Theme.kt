package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.example.domain.AppThemeStyle

val LocalShiftStatusColors = staticCompositionLocalOf {
    lightShiftStatusColors(Color(0xFF0D5C63), Color(0xFF198089))
}

private fun lightShiftStatusColors(heroStart: Color, heroEnd: Color) = ShiftStatusColors(
    present = Color(0xFF137A55),
    presentContainer = Color(0xFFD5F3E6),
    fridayGold = Color(0xFFC47D0E),
    fridayGoldContainer = Color(0xFFFFEBC2),
    absentRose = Color(0xFFC63637),
    absentRoseContainer = Color(0xFFFFDCDC),
    paidLeaveAzure = Color(0xFF1D6A96),
    paidLeaveAzureContainer = Color(0xFFD3ECFA),
    bonusGreen = Color(0xFF1B8A5A),
    penaltyCoral = Color(0xFFD4433B),
    heroGradientStart = heroStart,
    heroGradientEnd = heroEnd
)

private fun darkShiftStatusColors(heroStart: Color, heroEnd: Color) = ShiftStatusColors(
    present = Color(0xFF5BE0A8),
    presentContainer = Color(0xFF103F2E),
    fridayGold = Color(0xFFF5C25C),
    fridayGoldContainer = Color(0xFF473309),
    absentRose = Color(0xFFFF8684),
    absentRoseContainer = Color(0xFF4D191A),
    paidLeaveAzure = Color(0xFF7BC8F0),
    paidLeaveAzureContainer = Color(0xFF11394F),
    bonusGreen = Color(0xFF5BE0A8),
    penaltyCoral = Color(0xFFFF8684),
    heroGradientStart = heroStart,
    heroGradientEnd = heroEnd
)

fun themePreviewSwatches(style: AppThemeStyle): Pair<Color, Color> = when (style) {
    AppThemeStyle.PERSIAN_TEAL_LIGHT -> Color(0xFF0D5C63) to Color(0xFFC88A24)
    AppThemeStyle.PERSIAN_TEAL_DARK -> Color(0xFF142123) to Color(0xFF5CD6DF)
    AppThemeStyle.WARM_SAND_LIGHT -> Color(0xFF8C4A1D) to Color(0xFF28695F)
    AppThemeStyle.MIDNIGHT_GOLD_DARK -> Color(0xFF191D2B) to Color(0xFFEAB957)
    AppThemeStyle.EMERALD_SAGE_LIGHT -> Color(0xFF1D6B4A) to Color(0xFFB8761A)
    AppThemeStyle.AMOLED_NOIR_DARK -> Color(0xFF000000) to Color(0xFF52E0A8)
}

@Composable
fun CaregiverPayrollTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.PERSIAN_TEAL_LIGHT,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeStyle) {
        AppThemeStyle.PERSIAN_TEAL_LIGHT -> PersianTealLightScheme
        AppThemeStyle.PERSIAN_TEAL_DARK -> PersianTealDarkScheme
        AppThemeStyle.WARM_SAND_LIGHT -> WarmSandLightScheme
        AppThemeStyle.MIDNIGHT_GOLD_DARK -> MidnightGoldDarkScheme
        AppThemeStyle.EMERALD_SAGE_LIGHT -> EmeraldSageLightScheme
        AppThemeStyle.AMOLED_NOIR_DARK -> AmoledNoirDarkScheme
    }

    val statusColors = when (themeStyle) {
        AppThemeStyle.PERSIAN_TEAL_LIGHT -> lightShiftStatusColors(Color(0xFF0B4F55), Color(0xFF177E89))
        AppThemeStyle.PERSIAN_TEAL_DARK -> darkShiftStatusColors(Color(0xFF0E3E43), Color(0xFF175D64))
        AppThemeStyle.WARM_SAND_LIGHT -> lightShiftStatusColors(Color(0xFF7D3F16), Color(0xFFB56A2B))
        AppThemeStyle.MIDNIGHT_GOLD_DARK -> darkShiftStatusColors(Color(0xFF1D243B), Color(0xFF39324A))
        AppThemeStyle.EMERALD_SAGE_LIGHT -> lightShiftStatusColors(Color(0xFF17593D), Color(0xFF2A875F))
        AppThemeStyle.AMOLED_NOIR_DARK -> darkShiftStatusColors(Color(0xFF0C2A20), Color(0xFF154735))
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !themeStyle.darkTheme
                controller.isAppearanceLightNavigationBars = !themeStyle.darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalShiftStatusColors provides statusColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
