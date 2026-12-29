package my.slotify.app.core.access

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import my.slotify.app.core.designsystem.theme.SlotifyColors

private val evergreenFill = SlotifyColors.DefaultKpmSkyBlue
private val evergreen = SlotifyColors.EvergreenShadow
private val paper = SlotifyColors.LightCanvasBase
private val sky = SlotifyColors.SurfaceMint
private val pandan = SlotifyColors.BrandOnDark
private val honey = SlotifyColors.Apricot
private val ink = SlotifyColors.LightTextPrimary
private val cocoa = Color(0xFF55312C)
private val skinTones = listOf(Color(0xFFF6BE90), Color(0xFFDB9265), Color(0xFFB97150))

// Shared 100-unit artwork keeps path parsing out of the draw pass.
private fun shape(data: String) = PathParser().parsePathString(data).toPath()
private val frame = Path().apply { addOval(Rect(0f, 0f, 100f, 100f)) }
private val shoulders = shape("M9 103 Q12 76 50 76 Q88 76 91 103 Z")
private val collar = shape("M33 78 L41 75 L50 83 L59 75 L67 78 L59 92 L50 85 L41 92 Z")
private val tie = shape("M45 85 L50 82 L55 85 L53 90 L56 102 H44 L47 90 Z")
private val scarf = shape("M12 84 C23 61 9 9 50 9 C91 9 77 61 88 84 Q69 94 46 92 Z")
private val fold = shape("M24 63 Q38 83 78 82 L62 96 Q30 87 24 63 Z")
private val quiff =
    shape("M23 48 Q14 33 24 23 L19 19 C37 18 55 0 69 18 Q85 20 77 48 L72 43 Q70 32 62 27 Q51 37 30 35 Z")
private val fringe = shape("M20 50 C11 3 87 1 80 50 Q70 44 64 30 Q57 39 43 39 L47 32 Q38 40 26 41 Z")
private val cap = shape("M18 40 C17 3 77 2 81 33 Q46 29 18 40 Z")
private val brim = shape("M18 40 Q50 23 86 32 Q94 36 86 39 Q69 36 18 42 Z")
private val brows = shape("M32 43 Q37 40 42 42 M58 42 Q63 40 68 43")
private val smile = shape("M43 62 C46 68 54 68 57 62")
private val fine = Stroke(2.3f, cap = StrokeCap.Round)

@Composable
internal fun FamilyAvatar(id: String, modifier: Modifier = Modifier) {
    val primary = id == PinAccess.PRIMARY
    val secondary = id == PinAccess.SECONDARY
    val child = !primary && !secondary
    val seed = id.hashCode() and Int.MAX_VALUE
    val backdrop = when {
        primary -> sky
        secondary -> pandan
        else -> when (seed % 3) {
            0 -> paper
            1 -> sky
            else -> pandan
        }
    }
    val skin = when {
        primary -> skinTones[1]
        secondary -> skinTones[0]
        else -> skinTones[seed / 4 % skinTones.size]
    }
    Canvas(modifier.size(56.dp)) {
        val unit = size.minDimension / 100f
        if (unit <= 0f) return@Canvas
        withTransform({
            translate(center.x - 50f * unit, center.y - 50f * unit)
            scale(unit, unit, pivot = Offset.Zero)
        }) {
            clipPath(frame) {
                drawRect(backdrop, size = Size(100f, 100f))
                drawPath(shoulders, evergreenFill)
                if (secondary) {
                    drawPath(scarf, evergreen)
                    drawPath(fold, evergreenFill)
                    drawCircle(honey, 4f, Offset(67f, 84f))
                    drawCircle(paper, 1.6f, Offset(67f, 84f))
                } else {
                    drawCircle(skin, 10f, Offset(50f, 73f))
                    drawPath(collar, paper)
                    if (child) drawPath(tie, evergreen)
                    for (x in listOf(23f, 77f)) drawCircle(skin, 6f, Offset(x, 53f))
                }
                if (child && seed % 4 == 0) {
                    drawCircle(cocoa, 12f, Offset(25f, 25f))
                    drawCircle(cocoa, 12f, Offset(75f, 25f))
                }
                val width = if (child) 59f else 52f
                drawOval(skin, Offset(50f - width / 2, 21f), Size(width, 56f))
                when {
                    primary -> drawPath(quiff, ink)
                    child -> drawChildHair(seed % 4)
                }
                drawExpression(child, glasses = primary || (child && seed % 4 == 2))
            }
        }
    }
}

private fun DrawScope.drawChildHair(style: Int) {
    when (style) {
        0 -> {
            drawPath(fringe, cocoa)
            for (i in 0..3) {
                drawCircle(paper, 3.6f, Offset(71f + (i % 2) * 6f, 23f + (i / 2) * 6f))
            }
            drawCircle(honey, 3f, Offset(74f, 26f))
        }

        1 -> {
            drawPath(fringe, ink)
            drawPath(cap, evergreenFill)
            drawPath(brim, evergreen)
            drawCircle(honey, 4f, Offset(57f, 23f))
        }

        2 -> {
            drawPath(fringe, ink)
            for (i in -2..2) drawCircle(ink, 10f, Offset(50f + i * 12f, 19f + i * i * 3f))
        }

        else -> {
            drawPath(fringe, cocoa)
            drawLine(honey, Offset(26f, 30f), Offset(35f, 24f), 4f, StrokeCap.Round)
            drawLine(sky, Offset(30f, 35f), Offset(39f, 29f), 4f, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawExpression(child: Boolean, glasses: Boolean) {
    val eyeY = if (child) 53f else 51f
    drawPath(brows, cocoa, style = fine)
    for (side in -1..1 step 2) {
        val x = 50f + side * 12f
        drawOval(Color(0x66EF6C62), Offset(45f + side * 18f, 57f), Size(10f, 5f))
        drawCircle(ink, if (child) 3.7f else 3f, Offset(x, eyeY))
        drawCircle(paper, 1f, Offset(x - 1f, eyeY - 1f))
        if (glasses) drawCircle(ink, 9f, Offset(x, eyeY), style = fine)
    }
    if (glasses) drawLine(ink, Offset(47f, eyeY), Offset(53f, eyeY), 2.3f)
    drawPath(smile, evergreen, style = Stroke(3f, cap = StrokeCap.Round))
}
