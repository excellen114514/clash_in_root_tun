package com.roottun.clash.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.roottun.clash.R

/**
 * 强调式排版：内置 Roboto Flex 可变字体（OFL，见 licenses/RobotoFlex-OFL.txt）。
 *
 * - [FlexText]：正文与标签，宽度 100、grade 0，保证长文本可读；
 * - [FlexDisplay]：标题与关键操作，略宽并提升 grade，建立视觉重心；
 * - `…Emphasized` 样式在同字号下使用更重的字重与更高的 grade，只用于关键操作、标题、选中态。
 *
 * 可变轴通过 [FontVariation] 传给字体，Compose 会按字重匹配族内条目并应用对应轴值。
 */
private fun flex(weight: Int, width: Float, grade: Int): Font = Font(
    resId = R.font.roboto_flex,
    weight = FontWeight(weight),
    style = FontStyle.Normal,
    variationSettings = FontVariation.Settings(
        weight = FontWeight(weight),
        style = FontStyle.Normal,
        // 注意：Settings 的 weight 参数会自动写入 'wght' 轴，这里不能再显式传
        // FontVariation.weight(...)，否则会因 'wght' 重复在运行时抛 IllegalArgumentException。
        FontVariation.width(width),
        FontVariation.grade(grade),
    ),
)

val FlexText: FontFamily = FontFamily(
    flex(weight = 400, width = 100f, grade = 0),
    flex(weight = 500, width = 100f, grade = 0),
    flex(weight = 600, width = 100f, grade = 20),
    flex(weight = 700, width = 100f, grade = 40),
)

val FlexDisplay: FontFamily = FontFamily(
    flex(weight = 500, width = 108f, grade = 30),
    flex(weight = 600, width = 108f, grade = 40),
    flex(weight = 700, width = 112f, grade = 60),
    flex(weight = 800, width = 116f, grade = 80),
)

private fun TextStyle.flex(family: FontFamily, weight: FontWeight): TextStyle =
    copy(fontFamily = family, fontWeight = weight)

/** 应用的排版体系：字号与行高沿用 M3 基准，字体族与字重替换为可变字体。 */
val ExpressiveTypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.flex(FlexDisplay, FontWeight(500)),
        displayMedium = base.displayMedium.flex(FlexDisplay, FontWeight(500)),
        displaySmall = base.displaySmall.flex(FlexDisplay, FontWeight(500)),
        headlineLarge = base.headlineLarge.flex(FlexDisplay, FontWeight(600)),
        headlineMedium = base.headlineMedium.flex(FlexDisplay, FontWeight(600)),
        headlineSmall = base.headlineSmall.flex(FlexDisplay, FontWeight(600)),
        titleLarge = base.titleLarge.flex(FlexDisplay, FontWeight(600)),
        titleMedium = base.titleMedium.flex(FlexText, FontWeight(600)),
        titleSmall = base.titleSmall.flex(FlexText, FontWeight(600)),
        bodyLarge = base.bodyLarge.flex(FlexText, FontWeight(400)),
        bodyMedium = base.bodyMedium.flex(FlexText, FontWeight(400)),
        bodySmall = base.bodySmall.flex(FlexText, FontWeight(400)),
        labelLarge = base.labelLarge.flex(FlexText, FontWeight(600)),
        labelMedium = base.labelMedium.flex(FlexText, FontWeight(600)),
        labelSmall = base.labelSmall.flex(FlexText, FontWeight(600)),
        // 强调样式：同字号、更重字重、更高 grade。
        displayLargeEmphasized = base.displayLargeEmphasized.flex(FlexDisplay, FontWeight(800)),
        displayMediumEmphasized = base.displayMediumEmphasized.flex(FlexDisplay, FontWeight(800)),
        displaySmallEmphasized = base.displaySmallEmphasized.flex(FlexDisplay, FontWeight(800)),
        headlineLargeEmphasized = base.headlineLargeEmphasized.flex(FlexDisplay, FontWeight(800)),
        headlineMediumEmphasized = base.headlineMediumEmphasized.flex(FlexDisplay, FontWeight(800)),
        headlineSmallEmphasized = base.headlineSmallEmphasized.flex(FlexDisplay, FontWeight(700)),
        titleLargeEmphasized = base.titleLargeEmphasized.flex(FlexDisplay, FontWeight(700)),
        titleMediumEmphasized = base.titleMediumEmphasized.flex(FlexText, FontWeight(700)),
        titleSmallEmphasized = base.titleSmallEmphasized.flex(FlexText, FontWeight(700)),
        bodyLargeEmphasized = base.bodyLargeEmphasized.flex(FlexText, FontWeight(600)),
        bodyMediumEmphasized = base.bodyMediumEmphasized.flex(FlexText, FontWeight(600)),
        bodySmallEmphasized = base.bodySmallEmphasized.flex(FlexText, FontWeight(600)),
        labelLargeEmphasized = base.labelLargeEmphasized.flex(FlexText, FontWeight(700)),
        labelMediumEmphasized = base.labelMediumEmphasized.flex(FlexText, FontWeight(700)),
        labelSmallEmphasized = base.labelSmallEmphasized.flex(FlexText, FontWeight(700)),
    )
}
