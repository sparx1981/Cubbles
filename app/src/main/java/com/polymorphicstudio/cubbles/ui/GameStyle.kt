package com.polymorphicstudio.cubbles.ui

import androidx.annotation.RawRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.polymorphicstudio.cubbles.R

/** The colours of a cube in one state, top to bottom of its face. */
class CubeColors(val top: Color, val bottom: Color, val letter: Color, val edge: Color, val shade: Color)

enum class Finish { PAPER, NEON, PIXEL, WOOD, GLASS }

enum class GameStyle(
    val label: String,
    val finish: Finish,
    val dark: Boolean,
    val background: Color,
    val backgroundEnd: Color,
    /** Text straight on the background. */
    val text: Color,
    val textSoft: Color,
    /** Cards and sheets. */
    val panel: Color,
    val panelEdge: Color,
    val onPanel: Color,
    val onPanelSoft: Color,
    /** The one button that matters most on a screen. */
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    /** Numbers worth noticing: score, points. Always shown on [panel]. */
    val figure: Color,
    val timer: Color,
    val warning: Color,
    val glow: Color,
    val trayRim: Color,
    val trayWall: Color,
    val trayFloor: Color,
    val link: Color,
    val shadow: Float,
    val cube: CubeColors,
    val cubeChosen: CubeColors,
    val cubeBonus: CubeColors,
    val display: FontFamily,
    /** Trims display type so all the faces look about the same size. */
    val displayScale: Float,
    @param:RawRes val tune: Int,
    val tuneName: String,
) {
    WATERCOLOUR(
        "Watercolour", Finish.PAPER, false,
        background = Color(0xFFFBF6EC), backgroundEnd = Color(0xFFF7EBDD),
        text = Color(0xFF453E3A), textSoft = Color(0xFF6E635C),
        panel = Color(0xFFFFFCF6), panelEdge = Color(0xFFE3D5C2), onPanel = Color(0xFF453E3A), onPanelSoft = Color(0xFF6E635C),
        primary = Color(0xFFF2B65C), onPrimary = Color(0xFF46300C), secondary = Color(0xFFBFD8E3), onSecondary = Color(0xFF26404D),
        figure = Color(0xFFA9562B), timer = Color(0xFF5F9DB8), warning = Color(0xFFC4473A), glow = Color(0xFFF6B73C),
        trayRim = Color(0xFFC3D5B8), trayWall = Color(0xFF93AC8A), trayFloor = Color(0xFFE4B7A8), link = Color(0xFFE08A3E), shadow = 0.38f,
        cube = CubeColors(Color(0xFFFFFDF6), Color(0xFFFBF0DC), Color(0xFF453E3A), Color(0xFFC9B79C), Color(0xFFB79C86)),
        cubeChosen = CubeColors(Color(0xFFFFEFC0), Color(0xFFFFDC93), Color(0xFF9B4A18), Color(0xFFD29A45), Color(0xFFC98F52)),
        cubeBonus = CubeColors(Color(0xFFDDF0F6), Color(0xFFB4DAE8), Color(0xFF1F5570), Color(0xFF6BA6BF), Color(0xFF6E9BAF)),
        display = FontFamily(Font(R.font.fredoka_semibold)), displayScale = 1f,
        tune = R.raw.music_watercolour, tuneName = "Paper Clouds",
    ),
    NEON(
        "Neon", Finish.NEON, true,
        background = Color(0xFF0C0A24), backgroundEnd = Color(0xFF2B0E45),
        text = Color(0xFFEAF7FF), textSoft = Color(0xFFABB9E0),
        panel = Color(0xF2151438), panelEdge = Color(0xFF39C9E8), onPanel = Color(0xFFEAF7FF), onPanelSoft = Color(0xFFABB9E0),
        primary = Color(0xFFFF9A4D), onPrimary = Color(0xFF2B1000), secondary = Color(0xFF1C2B5E), onSecondary = Color(0xFF8BEBFF),
        figure = Color(0xFFFFB26B), timer = Color(0xFF39D5F2), warning = Color(0xFFFF5C8A), glow = Color(0xFFFF4FD8),
        trayRim = Color(0xFF2A2C6B), trayWall = Color(0xFF10112E), trayFloor = Color(0xFF17163F), link = Color(0xFFFFB45E), shadow = 0.75f,
        cube = CubeColors(Color(0xFF1F4C66), Color(0xFF143049), Color(0xFFCFF6FF), Color(0xFF4FD6EE), Color(0xFF0B1230)),
        cubeChosen = CubeColors(Color(0xFF8A4A1E), Color(0xFF5E2B12), Color(0xFFFFE3B8), Color(0xFFFFB45E), Color(0xFF2A0E14)),
        cubeBonus = CubeColors(Color(0xFF7A2C86), Color(0xFF4B1A62), Color(0xFFFFDDFB), Color(0xFFFF6FE0), Color(0xFF1C0A34)),
        display = FontFamily(Font(R.font.orbitron_bold)), displayScale = 0.86f,
        tune = R.raw.music_neon, tuneName = "Night Circuit",
    ),
    ARCADE(
        "Arcade", Finish.PIXEL, true,
        background = Color(0xFF26246E), backgroundEnd = Color(0xFF5A2F9C),
        text = Color(0xFFFFFFFF), textSoft = Color(0xFFD2CFF7),
        panel = Color(0xFF34318A), panelEdge = Color(0xFF6D74D6), onPanel = Color(0xFFFFFFFF), onPanelSoft = Color(0xFFD2CFF7),
        primary = Color(0xFFFFC23D), onPrimary = Color(0xFF4A2500), secondary = Color(0xFF1C8F96), onSecondary = Color(0xFFFFFFFF),
        figure = Color(0xFFFFD15C), timer = Color(0xFF5CC3F2), warning = Color(0xFFFF8A7A), glow = Color(0xFF63E6A5),
        trayRim = Color(0xFF5560C8), trayWall = Color(0xFF1F1D5E), trayFloor = Color(0xFF2B2978), link = Color(0xFFC9471D), shadow = 0.55f,
        cube = CubeColors(Color(0xFFFFF6DF), Color(0xFFF6E2B8), Color(0xFF28265F), Color(0xFFB58E5A), Color(0xFF9C7550)),
        cubeChosen = CubeColors(Color(0xFFFFD766), Color(0xFFFFB92E), Color(0xFF8E2A0C), Color(0xFFC46A10), Color(0xFFB65F1A)),
        cubeBonus = CubeColors(Color(0xFFBDF7D6), Color(0xFF7FE3AF), Color(0xFF0E5438), Color(0xFF2C9C6A), Color(0xFF2F8C66)),
        display = FontFamily(Font(R.font.jersey_regular)), displayScale = 1.28f,
        tune = R.raw.music_arcade, tuneName = "Coin Hop",
    ),
    WOOD(
        "Wood", Finish.WOOD, false,
        background = Color(0xFFE2C296), backgroundEnd = Color(0xFFCFA673),
        text = Color(0xFF3E2413), textSoft = Color(0xFF5A3A22),
        panel = Color(0xFFF7EAD0), panelEdge = Color(0xFFB98B58), onPanel = Color(0xFF3E2413), onPanelSoft = Color(0xFF6A4B30),
        primary = Color(0xFF9A4A22), onPrimary = Color(0xFFFFF2DC), secondary = Color(0xFF6B4226), onSecondary = Color(0xFFFBE8CB),
        figure = Color(0xFF99431A), timer = Color(0xFFB5712D), warning = Color(0xFFB3261E), glow = Color(0xFFFFD267),
        trayRim = Color(0xFF7A4A29), trayWall = Color(0xFF472816), trayFloor = Color(0xFF5B3620), link = Color(0xFFD98B34), shadow = 0.62f,
        cube = CubeColors(Color(0xFFFBEBCB), Color(0xFFEFD5A6), Color(0xFF3B2314), Color(0xFF9A7243), Color(0xFF8F6238)),
        cubeChosen = CubeColors(Color(0xFFFFDC8C), Color(0xFFF7BF5C), Color(0xFF8A3A10), Color(0xFFB3701F), Color(0xFFA5611F)),
        cubeBonus = CubeColors(Color(0xFFC9634A), Color(0xFFA94631), Color(0xFFFFF1DA), Color(0xFF6E2516), Color(0xFF6B2417)),
        display = FontFamily(Font(R.font.bree_regular)), displayScale = 1f,
        tune = R.raw.music_wood, tuneName = "Workbench Waltz",
    ),
    MIDNIGHT(
        "Midnight", Finish.GLASS, true,
        background = Color(0xFF0E1116), backgroundEnd = Color(0xFF13211F),
        text = Color(0xFFF1F4F6), textSoft = Color(0xFFA9B3BD),
        panel = Color(0xFF1B2028), panelEdge = Color(0xFF353D49), onPanel = Color(0xFFF1F4F6), onPanelSoft = Color(0xFFA9B3BD),
        primary = Color(0xFF45DDA0), onPrimary = Color(0xFF04291A), secondary = Color(0xFF2A313C), onSecondary = Color(0xFFF1F4F6),
        figure = Color(0xFF5BE3AD), timer = Color(0xFF45DDA0), warning = Color(0xFFFF7A87), glow = Color(0xFFFF6B7B),
        trayRim = Color(0xFF2B323D), trayWall = Color(0xFF0C0F14), trayFloor = Color(0xFF161B22), link = Color(0xFF45DDA0), shadow = 0.8f,
        cube = CubeColors(Color(0xFF3B4452), Color(0xFF2E3541), Color(0xFFF4F6F8), Color(0xFF566173), Color(0xFF0D1015)),
        cubeChosen = CubeColors(Color(0xFF2C8F6A), Color(0xFF1D6B4F), Color(0xFFEFFFF8), Color(0xFF56E8AE), Color(0xFF08231A)),
        cubeBonus = CubeColors(Color(0xFFB04352), Color(0xFF84303D), Color(0xFFFFF0F1), Color(0xFFFF7F8D), Color(0xFF2C0A10)),
        display = FontFamily(Font(R.font.sora_bold)), displayScale = 0.92f,
        tune = R.raw.music_midnight, tuneName = "Last Tram",
    ),
}

val BodyFont = FontFamily(
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
)

val LocalStyle = staticCompositionLocalOf { GameStyle.WATERCOLOUR }
