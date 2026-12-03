package com.example.nisehaplanner.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.nisehaplanner.R

val EthiopicSansFamily = FontFamily(
    Font(R.font.noto_sans_ethiopic_regular, FontWeight.Normal),
    Font(R.font.noto_sans_ethiopic_medium, FontWeight.Medium),
    Font(R.font.noto_sans_ethiopic_bold, FontWeight.SemiBold),
    Font(R.font.noto_sans_ethiopic_bold, FontWeight.Bold)
)

val EthiopicSerifFamily = FontFamily(
    Font(R.font.noto_serif_ethiopic_regular, FontWeight.Normal),
    Font(R.font.noto_serif_ethiopic_bold, FontWeight.SemiBold),
    Font(R.font.noto_serif_ethiopic_bold, FontWeight.Bold)
)

val EthiopicFontFamily = EthiopicSansFamily

private val ethiopicPlatformStyle = PlatformTextStyle(includeFontPadding = false)

val NisehaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = EthiopicSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 1.45.em,
        platformStyle = ethiopicPlatformStyle
    ),
    displayMedium = TextStyle(
        fontFamily = EthiopicSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 1.45.em,
        platformStyle = ethiopicPlatformStyle
    ),
    titleLarge = TextStyle(
        fontFamily = EthiopicSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 1.45.em,
        platformStyle = ethiopicPlatformStyle
    ),
    titleMedium = TextStyle(
        fontFamily = EthiopicSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 1.45.em,
        platformStyle = ethiopicPlatformStyle
    ),
    titleSmall = TextStyle(
        fontFamily = EthiopicSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 1.45.em,
        platformStyle = ethiopicPlatformStyle
    ),
    bodyLarge = TextStyle(
        fontFamily = EthiopicSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 1.55.em,
        platformStyle = ethiopicPlatformStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = EthiopicSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 1.5.em,
        platformStyle = ethiopicPlatformStyle
    ),
    bodySmall = TextStyle(
        fontFamily = EthiopicSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 1.45.em,
        platformStyle = ethiopicPlatformStyle
    ),
    labelLarge = TextStyle(
        fontFamily = EthiopicSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 1.4.em,
        platformStyle = ethiopicPlatformStyle
    ),
    labelMedium = TextStyle(
        fontFamily = EthiopicSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 1.35.em,
        platformStyle = ethiopicPlatformStyle
    ),
    labelSmall = TextStyle(
        fontFamily = EthiopicSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 1.3.em,
        platformStyle = ethiopicPlatformStyle
    )
)
