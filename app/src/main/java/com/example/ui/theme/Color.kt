package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Light iOS-Inspired Precision Palette
val IosGroupedBgLight = Color(0xFFF1F4F7)
val IosCardLight = Color(0xFFFFFFFF)
val IosFillLight = Color(0xFFE6ECF0)
val IosTextPrimaryLight = Color(0xFF10151A)
val IosTextSecondaryLight = Color(0xFF606D78)
val IosSeparatorLight = Color(0xFFD3DCE3)
val AquaDeepTeal = Color(0xFF008AA8)
val AquaDeepMint = Color(0xFF07AD8B)
val AquaContainerLight = Color(0xFFDDF6F5)
val AquaOnContainerLight = Color(0xFF054B52)

// Dark Gray Slate Palette (non-AMOLED)
val IosGroupedBgDark = Color(0xFF16191F)
val IosCardDark = Color(0xFF21262F)
val IosFillDark = Color(0xFF2B323D)
val IosTextPrimaryDark = Color(0xFFF3F6F9)
val IosTextSecondaryDark = Color(0xFF9EA8B5)
val IosSeparatorDark = Color(0xFF3A4350)

// Signature Light-Blue + Hint-of-Green (Aqua / Cyan-Mint) Accent Palette
val AquaCyan = Color(0xFF42D7F5)
val AquaBlend = Color(0xFF2EE2D2)
val AquaMint = Color(0xFF2AE8B5)
val AquaOnAccent = Color(0xFF042429)
val AquaContainerDark = Color(0xFF18343C)
val AquaOnContainerDark = Color(0xFF9AF3EB)

// Cached, zero-allocation accent gradient brushes
object AquaGradients {
    val AccentStops = listOf(AquaCyan, AquaBlend, AquaMint)
    val AccentTwoStops = listOf(AquaCyan, AquaMint)
    val LightAccentStops = listOf(AquaDeepTeal, AquaDeepMint)

    val HorizontalAccent: Brush = Brush.horizontalGradient(AccentStops)
    val DiagonalAccent: Brush = Brush.linearGradient(AccentStops)
    val VerticalAccent: Brush = Brush.verticalGradient(listOf(AquaCyan, AquaMint))
    val VerticalAccentSoft: Brush = Brush.verticalGradient(
        listOf(AquaCyan.copy(alpha = 0.56f), AquaMint.copy(alpha = 0.42f))
    )
    val RingSweep: Brush = Brush.linearGradient(AccentStops)
    val RingGlow: Brush = Brush.linearGradient(
        listOf(AquaCyan.copy(alpha = 0.28f), AquaMint.copy(alpha = 0.24f))
    )
    val OverRingStops = listOf(Color(0xFF60A5FA), AquaCyan)
    val OverRingSweep: Brush = Brush.linearGradient(OverRingStops)
    val GoodRingStops = listOf(AquaMint, Color(0xFF5BF5C8))
    val GoodRingSweep: Brush = Brush.linearGradient(GoodRingStops)
    val ProteinBar: Brush = Brush.horizontalGradient(listOf(AquaCyan, AquaMint))
    val CarbsBar: Brush = Brush.horizontalGradient(listOf(Color(0xFFF5B041), Color(0xFFFBD38D)))
    val FatBar: Brush = Brush.horizontalGradient(listOf(Color(0xFF60A5FA), AquaCyan))
    val FiberBar: Brush = Brush.horizontalGradient(listOf(AquaMint, Color(0xFF34D399)))
}

// Semantic Nutrition & Status Tokens
val CalorieGood = AquaMint
val CalorieWarning = Color(0xFFF5B041)
val CalorieOver = Color(0xFFFF5A5F)
val MacroProtein = Color(0xFF3BD9EC)
val MacroCarbs = Color(0xFFF5B041)
val MacroFat = Color(0xFF60A5FA)
val MacroFiber = Color(0xFF34D399)
val CheerCoral = Color(0xFFFF7A59)

// Centralized Tactile 3D Button Palette
object Tactile3DPalette {
    val PrimaryFaceStart = Color(0xFF3BD8F5)
    val PrimaryFaceEnd = Color(0xFF28E6B3)
    val PrimaryFace = Color(0xFF32DFD6)
    val PrimaryFaceBrush: Brush = Brush.linearGradient(listOf(PrimaryFaceStart, PrimaryFaceEnd))
    val PrimaryLip = Color(0xFF0E6B76)
    val PrimaryRim = Color(0xFF91F6EE)
    val PrimaryContent = Color(0xFF042226)

    val SecondaryFace = Color(0xFF2C333E)
    val SecondaryFaceBrush: Brush = Brush.verticalGradient(listOf(Color(0xFF333B47), Color(0xFF282E38)))
    val SecondaryLip = Color(0xFF13171D)
    val SecondaryRim = Color(0xFF475161)
    val SecondaryContent = Color(0xFFF3F6F9)

    val DestructiveFace = Color(0xFF6E272D)
    val DestructiveLip = Color(0xFF310E12)
    val DestructiveRim = Color(0xFFA04047)
    val DestructiveContent = Color(0xFFFFEBEB)

    val DisabledFace = Color(0xFF2C323B)
    val DisabledLip = Color(0xFF1A1E24)
    val DisabledRim = Color(0xFF3B434F)
    val DisabledContent = Color(0xFF818B99)

    val CenterAddBrush: Brush = Brush.linearGradient(listOf(Color(0xFF40DAF5), Color(0xFF2AE8B5)))
    val CenterAddBrushSelected: Brush = Brush.linearGradient(listOf(Color(0xFF6BE8FF), Color(0xFF5AF4CB)))
    val CenterAddLip = Color(0xFF0E6B76)
    val CenterAddBorder = Color(0xFF8CF5EC)
    val CenterAddBorderSelected = Color(0xFFC2FCF6)
    val CenterAddIcon = Color(0xFF042226)
}

