package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Semantic shift status colors
data class ShiftStatusColors(
    val present: Color,
    val presentContainer: Color,
    val fridayGold: Color,
    val fridayGoldContainer: Color,
    val absentRose: Color,
    val absentRoseContainer: Color,
    val paidLeaveAzure: Color,
    val paidLeaveAzureContainer: Color,
    val bonusGreen: Color,
    val penaltyCoral: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color
)

// 1. Persian Teal Light
val PersianTealLightScheme = lightColorScheme(
    primary = Color(0xFF0D5C63),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC5ECEE),
    onPrimaryContainer = Color(0xFF042A2E),
    secondary = Color(0xFFC88A24),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFECC9),
    onSecondaryContainer = Color(0xFF3E2700),
    tertiary = Color(0xFF2E6F95),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD5ECFA),
    onTertiaryContainer = Color(0xFF0A2E45),
    background = Color(0xFFF6F9F9),
    onBackground = Color(0xFF132224),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF132224),
    surfaceVariant = Color(0xFFE7F0F0),
    onSurfaceVariant = Color(0xFF475B5D),
    outline = Color(0xFFB7C9CB),
    error = Color(0xFFC63637),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD8),
    onErrorContainer = Color(0xFF410004)
)

// 2. Persian Teal Dark
val PersianTealDarkScheme = darkColorScheme(
    primary = Color(0xFF5CD6DF),
    onPrimary = Color(0xFF00373B),
    primaryContainer = Color(0xFF0F4C52),
    onPrimaryContainer = Color(0xFFC5ECEE),
    secondary = Color(0xFFF2BE5C),
    onSecondary = Color(0xFF3F2900),
    secondaryContainer = Color(0xFF5A3D06),
    onSecondaryContainer = Color(0xFFFFECC9),
    tertiary = Color(0xFF83C5E8),
    onTertiary = Color(0xFF00344C),
    tertiaryContainer = Color(0xFF144B69),
    onTertiaryContainer = Color(0xFFD5ECFA),
    background = Color(0xFF0D1617),
    onBackground = Color(0xFFE4F0F1),
    surface = Color(0xFF142123),
    onSurface = Color(0xFFE4F0F1),
    surfaceVariant = Color(0xFF1E3033),
    onSurfaceVariant = Color(0xFFA9BFC2),
    outline = Color(0xFF3D5659),
    error = Color(0xFFFF8986),
    onError = Color(0xFF5A0B0D),
    errorContainer = Color(0xFF7D1B1D),
    onErrorContainer = Color(0xFFFFDAD8)
)

// 3. Warm Sand Light
val WarmSandLightScheme = lightColorScheme(
    primary = Color(0xFF8C4A1D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDFC8),
    onPrimaryContainer = Color(0xFF331400),
    secondary = Color(0xFF28695F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC9EFE8),
    onSecondaryContainer = Color(0xFF042923),
    tertiary = Color(0xFF9C6F1C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFBE9BE),
    onTertiaryContainer = Color(0xFF342200),
    background = Color(0xFFFCF8F3),
    onBackground = Color(0xFF241B14),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF241B14),
    surfaceVariant = Color(0xFFF3E8DC),
    onSurfaceVariant = Color(0xFF5E4F43),
    outline = Color(0xFFD0BFAF),
    error = Color(0xFFBA2D2D),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

// 4. Midnight Gold Dark
val MidnightGoldDarkScheme = darkColorScheme(
    primary = Color(0xFFEAB957),
    onPrimary = Color(0xFF3A2600),
    primaryContainer = Color(0xFF523A09),
    onPrimaryContainer = Color(0xFFFFE5AF),
    secondary = Color(0xFF7AC8BE),
    onSecondary = Color(0xFF003732),
    secondaryContainer = Color(0xFF124D47),
    onSecondaryContainer = Color(0xFFC9EFE8),
    tertiary = Color(0xFFA9B8F5),
    onTertiary = Color(0xFF14245C),
    tertiaryContainer = Color(0xFF293B77),
    onTertiaryContainer = Color(0xFFDDE3FF),
    background = Color(0xFF11131D),
    onBackground = Color(0xFFECEEF6),
    surface = Color(0xFF191D2B),
    onSurface = Color(0xFFECEEF6),
    surfaceVariant = Color(0xFF242A3E),
    onSurfaceVariant = Color(0xFFB5BDCE),
    outline = Color(0xFF454E68),
    error = Color(0xFFFF8986),
    onError = Color(0xFF5A0B0D),
    errorContainer = Color(0xFF7D1B1D),
    onErrorContainer = Color(0xFFFFDAD8)
)

// 5. Emerald Sage Light
val EmeraldSageLightScheme = lightColorScheme(
    primary = Color(0xFF1D6B4A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8F0DA),
    onPrimaryContainer = Color(0xFF022918),
    secondary = Color(0xFFB8761A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE6C2),
    onSecondaryContainer = Color(0xFF3B2200),
    tertiary = Color(0xFF2E647B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD0ECF7),
    onTertiaryContainer = Color(0xFF072936),
    background = Color(0xFFF5FAF7),
    onBackground = Color(0xFF15221B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF15221B),
    surfaceVariant = Color(0xFFE5F0E9),
    onSurfaceVariant = Color(0xFF475C50),
    outline = Color(0xFFB6C9BE),
    error = Color(0xFFC23232),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

// 6. AMOLED Noir Dark
val AmoledNoirDarkScheme = darkColorScheme(
    primary = Color(0xFF52E0A8),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF0B4F37),
    onPrimaryContainer = Color(0xFFC4F9E0),
    secondary = Color(0xFFF6C25B),
    onSecondary = Color(0xFF3C2700),
    secondaryContainer = Color(0xFF543905),
    onSecondaryContainer = Color(0xFFFFE8BC),
    tertiary = Color(0xFF7CC8F8),
    onTertiary = Color(0xFF00334F),
    tertiaryContainer = Color(0xFF12496B),
    onTertiaryContainer = Color(0xFFD4EEFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF0F4F2),
    surface = Color(0xFF101214),
    onSurface = Color(0xFFF0F4F2),
    surfaceVariant = Color(0xFF1B1F22),
    onSurfaceVariant = Color(0xFFA7B3B0),
    outline = Color(0xFF363E42),
    error = Color(0xFFFF827F),
    onError = Color(0xFF5C0A0C),
    errorContainer = Color(0xFF7A191B),
    onErrorContainer = Color(0xFFFFDAD8)
)
