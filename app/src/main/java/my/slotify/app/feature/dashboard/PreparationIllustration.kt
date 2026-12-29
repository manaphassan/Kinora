package my.slotify.app.feature.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import my.slotify.app.core.designsystem.theme.SlotifyColors

private val evergreen = SlotifyColors.EvergreenShadow
private val evergreenFill = SlotifyColors.DefaultKpmSkyBlue
private val apricot = SlotifyColors.Apricot
private val paper = SlotifyColors.LightCanvasBase
private val outline = Stroke(width = 2.5f, join = StrokeJoin.Round)

@Composable
fun PreparationIllustration(isBag: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val unit = size.minDimension / 100f
        if (unit <= 0f) return@Canvas
        withTransform({
            translate(center.x - 50f * unit, center.y - 50f * unit)
            scale(unit, unit, pivot = Offset.Zero)
        }) {
            drawOval(evergreen.copy(alpha = 0.14f), Offset(15f, 87f), Size(72f, 9f))
            if (isBag) drawSchoolBag() else drawUniformShirt()
        }
    }
}

private fun shape(data: String): Path = PathParser().parsePathString(data).toPath()

private val bag = shape("M17 77 L20 44 C22 5 78 5 80 44 L83 77 Q84 91 70 91 H30 Q16 91 17 77 Z")
private val zipper = shape("M28 49 C28 16 72 16 72 49")
private val patch = shape("M50 32 L59 40 L50 48 L41 40 Z")

private fun DrawScope.drawSchoolBag() {
    drawRoundRect(evergreen, Offset(40f, 7f), Size(20f, 19f), CornerRadius(9f), style = Stroke(5f))
    drawRoundRect(evergreen, Offset(10f, 57f), Size(80f, 28f), CornerRadius(7f))
    drawPath(bag, evergreenFill)
    drawPath(bag, evergreen, style = outline)
    drawPath(zipper, apricot, style = outline)
    drawPath(patch, paper)
    drawLine(evergreen, Offset(48f, 38f), Offset(48f, 42f), 2f)
    drawLine(evergreen, Offset(52f, 38f), Offset(52f, 42f), 2f)

    drawRoundRect(evergreen, Offset(25f, 56f), Size(50f, 29f), CornerRadius(8f))
    drawRoundRect(SlotifyColors.BrandOnDark, Offset(25f, 53f), Size(50f, 28f), CornerRadius(8f))
    drawLine(evergreen, Offset(25f, 62f), Offset(75f, 62f), 3f)
    drawRoundRect(paper, Offset(62f, 61f), Size(4f, 10f), CornerRadius(2f))
}

private val shirt = shape(
    "M36 12 L16 21 L4 44 L21 53 L26 44 L24 87 Q50 93 76 87 L74 44 L79 53 L96 44 L84 21 L64 12 Z"
)
private val cuffs = shape("M4 44 L7 38 L24 47 L21 53 Z M96 44 L93 38 L76 47 L79 53 Z")
private val collar = shape("M30 15 L37 9 L50 24 L39 35 Z M70 15 L63 9 L50 24 L61 35 Z")
private val pocket = shape("M57 43 H70 V55 L63.5 59 L57 55 Z")

private fun DrawScope.drawUniformShirt() {
    drawPath(shirt, paper)
    drawPath(cuffs, evergreenFill)
    drawPath(shirt, evergreen, style = outline)
    drawLine(apricot, Offset(50f, 24f), Offset(50f, 88f), 3f)
    for (y in 37..79 step 14) drawCircle(evergreen, 2f, Offset(50f, y.toFloat()))
    drawPath(pocket, SlotifyColors.SurfaceMint)
    drawPath(pocket, evergreen, style = Stroke(1.5f))
    drawLine(evergreenFill, Offset(56f, 43f), Offset(71f, 43f), 4f)
    drawLine(evergreen, Offset(37f, 11f), Offset(63f, 11f), 4f)
    drawPath(collar, evergreenFill)
    drawPath(collar, evergreen, style = outline)
}
