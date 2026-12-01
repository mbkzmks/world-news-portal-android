package jp.aipopcorn.worldnewsportal.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ============================================================================
// Web Portal ("海外ニュースポータル ポップコーン") Brand Palette
// Extracted from https://worldnewsportal.aipopcorn.jp/css/style.css
// ============================================================================
val PopcornInk = Color(0xFF142D3A)           // --ink: Primary deep teal-slate
val PopcornOrange = Color(0xFFE77339)        // --orange: Brand accent orange
val PopcornOrangeDark = Color(0xFFBB4C20)    // Hover / high-contrast orange
val PopcornPaper = Color(0xFFF8F8F4)         // --paper: Warm newsprint background
val PopcornWhite = Color(0xFFFFFFFF)         // --white: Pure card surface
val PopcornCream = Color(0xFFFFF3DE)         // --cream: Warm highlight container
val PopcornLine = Color(0xFFE3E7E5)          // --line: Crisp editorial hairline
val PopcornMuted = Color(0xFF607079)         // Refined muted slate (WCAG AA on paper)

// Light Material 3 Tokens
val PrimaryLight = PopcornInk
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFD6E6EE)
val OnPrimaryContainerLight = Color(0xFF0A1E28)

val SecondaryLight = Color(0xFFD55F26)       // High-contrast Popcorn Orange for text/icons
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = PopcornCream
val OnSecondaryContainerLight = Color(0xFF7B3110)

val TertiaryLight = Color(0xFF428776)        // Editorial teal-green (from LatAm accent)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFD9EFE9)
val OnTertiaryContainerLight = Color(0xFF0E372D)

val SurfaceLight = PopcornPaper
val SurfaceContainerLowestLight = PopcornWhite
val SurfaceContainerLowLight = Color(0xFFF2F3EE)
val SurfaceContainerLight = Color(0xFFECEEE9)
val SurfaceContainerHighLight = Color(0xFFE5E8E3)
val OnSurfaceLight = PopcornInk
val OnSurfaceVariantLight = PopcornMuted
val OutlineLight = Color(0xFF9AA8AF)
val OutlineVariantLight = PopcornLine

// Dark Material 3 Tokens (harmonized deep teal-slate derived from #142D3A)
val PrimaryDark = Color(0xFF9AC9DC)
val OnPrimaryDark = Color(0xFF082532)
val PrimaryContainerDark = Color(0xFF1B3C4D)
val OnPrimaryContainerDark = Color(0xFFD6ECF5)

val SecondaryDark = Color(0xFFF39564)        // Warm Popcorn Orange tuned for dark canvas
val OnSecondaryDark = Color(0xFF471900)
val SecondaryContainerDark = Color(0xFF4D2814)
val OnSecondaryContainerDark = Color(0xFFFFDFCD)

val TertiaryDark = Color(0xFF7FD0BC)
val OnTertiaryDark = Color(0xFF04372D)
val TertiaryContainerDark = Color(0xFF1A4F43)
val OnTertiaryContainerDark = Color(0xFFD2F3EA)

val SurfaceDark = Color(0xFF0E171C)
val SurfaceContainerLowestDark = Color(0xFF132028)
val SurfaceContainerLowDark = Color(0xFF172630)
val SurfaceContainerDark = Color(0xFF1C2E39)
val SurfaceContainerHighDark = Color(0xFF233744)
val OnSurfaceDark = Color(0xFFEBF1F3)
val OnSurfaceVariantDark = Color(0xFFA2B3BC)
val OutlineDark = Color(0xFF566B77)
val OutlineVariantDark = Color(0xFF283B46)

// ============================================================================
// Region Color-Coded Pill Badges (Exact Web HEX in Light + High-Contrast Dark)
// ============================================================================
@Immutable
data class RegionBadgePalette(
    val containerColor: Color,
    val contentColor: Color,
)

fun regionBadgePaletteFor(regionCode: String, darkTheme: Boolean): RegionBadgePalette {
    return when (regionCode.lowercase()) {
        "us" -> if (darkTheme) {
            RegionBadgePalette(Color(0xFF223344), Color(0xFFAAC4E0))
        } else {
            RegionBadgePalette(Color(0xFFECF0F4), Color(0xFF4F6580))
        }

        "eu" -> if (darkTheme) {
            RegionBadgePalette(Color(0xFF21314F), Color(0xFFA8C2F5))
        } else {
            RegionBadgePalette(Color(0xFFEAF0FB), Color(0xFF4B68A5))
        }

        "china" -> if (darkTheme) {
            RegionBadgePalette(Color(0xFF462820), Color(0xFFF2B19E))
        } else {
            RegionBadgePalette(Color(0xFFFBEEE9), Color(0xFFA3604C))
        }

        "sea" -> if (darkTheme) {
            RegionBadgePalette(Color(0xFF1E3A2A), Color(0xFF9FD6B4))
        } else {
            RegionBadgePalette(Color(0xFFEAF4EE), Color(0xFF538166))
        }

        "india" -> if (darkTheme) {
            RegionBadgePalette(Color(0xFF45341A), Color(0xFFF2CA88))
        } else {
            RegionBadgePalette(Color(0xFFFFF1DF), Color(0xFFA57935))
        }

        "mideast" -> if (darkTheme) {
            RegionBadgePalette(Color(0xFF352647), Color(0xFFD2B5EB))
        } else {
            RegionBadgePalette(Color(0xFFF0EBF7), Color(0xFF826299))
        }

        "latam" -> if (darkTheme) {
            RegionBadgePalette(Color(0xFF193C36), Color(0xFF93D9C8))
        } else {
            RegionBadgePalette(Color(0xFFEAF4F2), Color(0xFF428776))
        }

        else -> if (darkTheme) {
            RegionBadgePalette(Color(0xFF223340), Color(0xFFB5CAD6))
        } else {
            RegionBadgePalette(Color(0xFFECF0F4), Color(0xFF4F6580))
        }
    }
}
