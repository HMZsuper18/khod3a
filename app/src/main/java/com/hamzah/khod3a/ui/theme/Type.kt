package com.hamzah.khod3a.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hamzah.khod3a.R

val Tajawal = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.SemiBold),
    Font(R.font.tajawal_bold, FontWeight.Bold),
    Font(R.font.tajawal_black, FontWeight.Black),
)

private val Base = Typography()

val Khod3aTypography = Typography(
    displayLarge = Base.displayLarge.copy(fontFamily = Tajawal),
    displayMedium = Base.displayMedium.copy(
        fontFamily = Tajawal,
        fontWeight = FontWeight.Black,
        fontSize = 52.sp,
        lineHeight = 64.sp,
        letterSpacing = 0.sp,
    ),
    displaySmall = Base.displaySmall.copy(fontFamily = Tajawal),
    headlineLarge = Base.headlineLarge.copy(fontFamily = Tajawal),
    headlineMedium = Base.headlineMedium.copy(fontFamily = Tajawal),
    headlineSmall = Base.headlineSmall.copy(
        fontFamily = Tajawal,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = Base.titleLarge.copy(
        fontFamily = Tajawal,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
    ),
    titleMedium = Base.titleMedium.copy(
        fontFamily = Tajawal,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 28.sp,
    ),
    titleSmall = Base.titleSmall.copy(fontFamily = Tajawal),
    bodyLarge = Base.bodyLarge.copy(
        fontFamily = Tajawal,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 26.sp,
    ),
    bodyMedium = Base.bodyMedium.copy(fontFamily = Tajawal),
    bodySmall = Base.bodySmall.copy(fontFamily = Tajawal),
    labelLarge = Base.labelLarge.copy(
        fontFamily = Tajawal,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    labelMedium = Base.labelMedium.copy(fontFamily = Tajawal),
    labelSmall = Base.labelSmall.copy(fontFamily = Tajawal),
)
