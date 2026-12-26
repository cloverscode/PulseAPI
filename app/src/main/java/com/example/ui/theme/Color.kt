package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Dark Palette — Obsidian developer workbench
val DarkBg = Color(0xFF0B0F17)
val DarkSurface = Color(0xFF121824)
val DarkSurfaceHigh = Color(0xFF1A2232)
val DarkSurfaceHighest = Color(0xFF222C3F)
val DarkEditorBg = Color(0xFF080B12)
val DarkOutline = Color(0xFF263044)
val DarkOutlineSubtle = Color(0xFF1C2433)
val DarkOnSurface = Color(0xFFE8EDF5)
val DarkOnSurfaceMuted = Color(0xFF8B98AF)

// Brand Accents
val AmberPrimary = Color(0xFFFF8A3D)
val AmberPrimaryDark = Color(0xFF2E1A0D)
val AmberOnPrimary = Color(0xFF1A0D04)
val CoralSecondary = Color(0xFFFF6259)
val SkyTertiary = Color(0xFF38BDF8)

// Light Palette — Crisp architectural paper
val LightBg = Color(0xFFF4F6FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceHigh = Color(0xFFEEF2F7)
val LightSurfaceHighest = Color(0xFFE3E8F0)
val LightEditorBg = Color(0xFFF0F3F8)
val LightOutline = Color(0xFFD2DAE7)
val LightOutlineSubtle = Color(0xFFE4E9F2)
val LightOnSurface = Color(0xFF111827)
val LightOnSurfaceMuted = Color(0xFF566277)

val LightAmberPrimary = Color(0xFFC85008)
val LightAmberContainer = Color(0xFFFFEBDC)
val LightCoralSecondary = Color(0xFFD9382E)
val LightSkyTertiary = Color(0xFF0369A1)

@Immutable
data class PulseSemanticColors(
    val editorBackground: Color,
    val editorBorder: Color,
    val subtleDivider: Color,
    val lineNumberInk: Color,
    val methodGet: Color,
    val methodPost: Color,
    val methodPut: Color,
    val methodPatch: Color,
    val methodDelete: Color,
    val methodHead: Color,
    val methodOptions: Color,
    val status2xx: Color,
    val status3xx: Color,
    val status4xx: Color,
    val status5xx: Color,
    val statusError: Color,
    val syntaxKey: Color,
    val syntaxString: Color,
    val syntaxNumber: Color,
    val syntaxBoolean: Color,
    val syntaxPunctuation: Color,
    val syntaxError: Color,
    val heroGlowStart: Color,
    val heroGlowEnd: Color,
) {
    fun colorForMethod(method: String): Color = when (method.uppercase()) {
        "GET" -> methodGet
        "POST" -> methodPost
        "PUT" -> methodPut
        "PATCH" -> methodPatch
        "DELETE" -> methodDelete
        "HEAD" -> methodHead
        "OPTIONS" -> methodOptions
        else -> methodOptions
    }

    fun colorForStatus(code: Int): Color = when (code) {
        in 200..299 -> status2xx
        in 300..399 -> status3xx
        in 400..499 -> status4xx
        in 500..599 -> status5xx
        else -> statusError
    }
}

val DarkPulseSemanticColors = PulseSemanticColors(
    editorBackground = DarkEditorBg,
    editorBorder = DarkOutline,
    subtleDivider = DarkOutlineSubtle,
    lineNumberInk = Color(0xFF4F5D75),
    methodGet = Color(0xFF34D399),
    methodPost = Color(0xFFFF9F43),
    methodPut = Color(0xFF38BDF8),
    methodPatch = Color(0xFFA78BFA),
    methodDelete = Color(0xFFF87171),
    methodHead = Color(0xFF2DD4BF),
    methodOptions = Color(0xFF94A3B8),
    status2xx = Color(0xFF34D399),
    status3xx = Color(0xFF38BDF8),
    status4xx = Color(0xFFFBBF24),
    status5xx = Color(0xFFF87171),
    statusError = Color(0xFFFB7185),
    syntaxKey = Color(0xFF7DD3FC),
    syntaxString = Color(0xFF6EE7B7),
    syntaxNumber = Color(0xFFFDBA74),
    syntaxBoolean = Color(0xFFC4B5FD),
    syntaxPunctuation = Color(0xFF7D8DA6),
    syntaxError = Color(0xFFFB7185),
    heroGlowStart = Color(0x28FF8A3D),
    heroGlowEnd = Color(0x00FF6259),
)

val LightPulseSemanticColors = PulseSemanticColors(
    editorBackground = LightEditorBg,
    editorBorder = LightOutline,
    subtleDivider = LightOutlineSubtle,
    lineNumberInk = Color(0xFF8C97AA),
    methodGet = Color(0xFF047857),
    methodPost = Color(0xFFC2410C),
    methodPut = Color(0xFF0369A1),
    methodPatch = Color(0xFF6D28D9),
    methodDelete = Color(0xFFB91C1C),
    methodHead = Color(0xFF0F766E),
    methodOptions = Color(0xFF475569),
    status2xx = Color(0xFF047857),
    status3xx = Color(0xFF0369A1),
    status4xx = Color(0xFFB45309),
    status5xx = Color(0xFFB91C1C),
    statusError = Color(0xFFBE123C),
    syntaxKey = Color(0xFF0369A1),
    syntaxString = Color(0xFF047857),
    syntaxNumber = Color(0xFFC2410C),
    syntaxBoolean = Color(0xFF6D28D9),
    syntaxPunctuation = Color(0xFF64748B),
    syntaxError = Color(0xFFBE123C),
    heroGlowStart = Color(0x18C85008),
    heroGlowEnd = Color(0x00FF6259),
)
