package com.sanobld.laststats.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Cubic
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.TransformResult
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * The Material 3 Expressive shape library (the "MaterialShapes" of Jetpack Compose),
 * rebuilt on androidx.graphics.shapes so it runs on every platform of the app.
 * Point lists follow the Material 3 source (Apache 2.0). Every polygon is normalized
 * to the 0..1 square, so it can be drawn at any size and morphed into any other one.
 */
object MaterialShapes {
    private val r15 = CornerRounding(0.15f)
    private val r20 = CornerRounding(0.2f)
    private val r30 = CornerRounding(0.3f)
    private val r50 = CornerRounding(0.5f)
    private val r100 = CornerRounding(1f)

    val Circle: RoundedPolygon by lazy { RoundedPolygon.circle(numVertices = 10).normalized() }

    val Square: RoundedPolygon by lazy { RoundedPolygon.rectangle(width = 1f, height = 1f, rounding = r30).normalized() }

    val Slanted: RoundedPolygon by lazy {
        custom(listOf(P(0.926f, 0.970f, CornerRounding(0.189f, 0.811f)), P(-0.021f, 0.967f, CornerRounding(0.187f, 0.057f))), reps = 2)
    }

    val Arch: RoundedPolygon by lazy {
        RoundedPolygon(numVertices = 4, perVertexRounding = listOf(r100, r100, r20, r20)).rotated(-135f).normalized()
    }

    val Oval: RoundedPolygon by lazy { RoundedPolygon.circle().scaled(1f, 0.64f).rotated(-45f).normalized() }

    /** A capsule on the diagonal. */
    val Pill: RoundedPolygon by lazy {
        RoundedPolygon.rectangle(width = 1f, height = 0.56f, rounding = CornerRounding(0.28f)).rotated(-45f).normalized()
    }

    val Diamond: RoundedPolygon by lazy {
        custom(listOf(P(0.500f, 1.096f, CornerRounding(0.151f, 0.524f)), P(0.040f, 0.500f, CornerRounding(0.159f))), reps = 2)
    }

    val Pentagon: RoundedPolygon by lazy {
        custom(
            listOf(P(0.500f, -0.009f, CornerRounding(0.172f)), P(1.030f, 0.365f, CornerRounding(0.164f)), P(0.828f, 0.970f, CornerRounding(0.169f))),
            reps = 1, mirroring = true,
        )
    }

    val Gem: RoundedPolygon by lazy {
        custom(
            listOf(
                P(0.499f, 1.023f, CornerRounding(0.241f, 0.778f)), P(-0.005f, 0.792f, CornerRounding(0.208f)),
                P(0.073f, 0.258f, CornerRounding(0.228f)), P(0.433f, -0.000f, CornerRounding(0.491f)),
            ),
            reps = 1, mirroring = true,
        )
    }

    val Sunny: RoundedPolygon by lazy { RoundedPolygon.star(numVerticesPerRadius = 8, innerRadius = 0.8f, rounding = r15).normalized() }

    val VerySunny: RoundedPolygon by lazy {
        custom(listOf(P(0.500f, 1.080f, CornerRounding(0.085f)), P(0.358f, 0.843f, CornerRounding(0.085f))), reps = 8)
    }

    val Cookie4: RoundedPolygon by lazy {
        custom(listOf(P(1.237f, 1.236f, CornerRounding(0.258f)), P(0.500f, 0.918f, CornerRounding(0.233f))), reps = 4)
    }

    val Cookie6: RoundedPolygon by lazy {
        custom(listOf(P(0.723f, 0.884f, CornerRounding(0.394f)), P(0.500f, 1.099f, CornerRounding(0.398f))), reps = 6)
    }

    val Cookie7: RoundedPolygon by lazy { cookie(7, 0.75f) }
    val Cookie9: RoundedPolygon by lazy { cookie(9, 0.8f) }
    val Cookie12: RoundedPolygon by lazy { cookie(12, 0.8f) }

    val Clover4: RoundedPolygon by lazy {
        custom(listOf(P(0.500f, 0.074f), P(0.725f, -0.099f, CornerRounding(0.476f))), reps = 4, mirroring = true)
    }

    val Clover8: RoundedPolygon by lazy {
        custom(listOf(P(0.500f, 0.036f), P(0.758f, -0.101f, CornerRounding(0.209f))), reps = 8)
    }

    val SoftBurst: RoundedPolygon by lazy {
        custom(listOf(P(0.193f, 0.277f, CornerRounding(0.053f)), P(0.176f, 0.055f, CornerRounding(0.053f))), reps = 10)
    }

    val Flower: RoundedPolygon by lazy {
        custom(listOf(P(0.370f, 0.187f), P(0.416f, 0.049f, CornerRounding(0.381f)), P(0.479f, 0.000f, CornerRounding(0.095f))), reps = 8, mirroring = true)
    }

    val PuffyDiamond: RoundedPolygon by lazy {
        custom(listOf(P(0.870f, 0.130f, CornerRounding(0.146f)), P(0.818f, 0.357f), P(1.000f, 0.332f, CornerRounding(0.853f))), reps = 4, mirroring = true)
    }

    val Ghostish: RoundedPolygon by lazy {
        custom(
            listOf(P(0.500f, 0f, r100), P(1f, 0f, r100), P(1f, 1.140f, CornerRounding(0.254f, 0.106f)), P(0.575f, 0.906f, CornerRounding(0.253f))),
            reps = 1, mirroring = true,
        )
    }

    /** The shapes the Material 3 loading indicator goes through, in order. */
    val LoaderSequence: List<RoundedPolygon> by lazy { listOf(SoftBurst, Cookie9, Pentagon, Pill, Sunny, Cookie4, Oval) }

    /** A cookie with any number of lobes; [innerRadius] 1 is a circle, lower digs deeper. */
    fun cookie(lobes: Int, innerRadius: Float): RoundedPolygon =
        RoundedPolygon.star(numVerticesPerRadius = lobes.coerceAtLeast(3), innerRadius = innerRadius.coerceIn(0.3f, 0.99f), rounding = r50)
            .rotated(-90f)
            .normalized()

    // ── Building blocks (same as the Material 3 source) ─────────────────────

    private class P(x: Float, y: Float, val r: CornerRounding = CornerRounding.Unrounded) {
        val o = Offset(x, y)
    }

    private fun Offset.angleDegrees(): Float = (atan2(y, x) * 180f / PI.toFloat())

    private fun Float.rad(): Float = this * PI.toFloat() / 180f

    private fun Offset.rotateDegrees(deg: Float, center: Offset): Offset {
        val a = deg.rad()
        val d = this - center
        return Offset(d.x * cos(a) - d.y * sin(a), d.x * sin(a) + d.y * cos(a)) + center
    }

    private fun repeatPoints(points: List<P>, reps: Int, center: Offset, mirroring: Boolean): List<Pair<Offset, CornerRounding>> =
        if (mirroring) {
            buildList {
                val angles = points.map { (it.o - center).angleDegrees() }
                val distances = points.map { (it.o - center).getDistance() }
                val actualReps = reps * 2
                val section = 360f / actualReps
                repeat(actualReps) { rep ->
                    for (index in points.indices) {
                        val i = if (rep % 2 == 0) index else points.lastIndex - index
                        if (i > 0 || rep % 2 == 0) {
                            val a = (section * rep + if (rep % 2 == 0) angles[i] else section - angles[i] + 2 * angles[0]).rad()
                            add(Offset(cos(a) * distances[i], sin(a) * distances[i]) + center to points[i].r)
                        }
                    }
                }
            }
        } else {
            val n = points.size
            (0 until n * reps).map { k -> points[k % n].o.rotateDegrees((k / n) * 360f / reps, center) to points[k % n].r }
        }

    private fun custom(points: List<P>, reps: Int, center: Offset = Offset(0.5f, 0.5f), mirroring: Boolean = false): RoundedPolygon {
        val all = repeatPoints(points, reps, center, mirroring)
        return RoundedPolygon(
            vertices = FloatArray(all.size * 2) { ix -> all[ix / 2].first.let { if (ix % 2 == 0) it.x else it.y } },
            perVertexRounding = all.map { it.second },
            centerX = center.x,
            centerY = center.y,
        ).normalized()
    }
}

// ── Transforms ───────────────────────────────────────────────────────────────

fun RoundedPolygon.rotated(degrees: Float): RoundedPolygon {
    val a = degrees * PI.toFloat() / 180f
    val c = cos(a)
    val s = sin(a)
    return transformed { x, y -> TransformResult(x * c - y * s, x * s + y * c) }
}

fun RoundedPolygon.scaled(sx: Float, sy: Float): RoundedPolygon = transformed { x, y -> TransformResult(x * sx, y * sy) }

// ── Drawing ──────────────────────────────────────────────────────────────────

/** Adds [cubics] (in the 0..1 square) to [path], scaled to [size] and turned by [rotation] degrees around the centre. */
fun appendCubics(path: Path, cubics: List<Cubic>, size: Size, rotation: Float = 0f, offset: Offset = Offset.Zero) {
    if (cubics.isEmpty()) return
    val w = size.width
    val h = size.height
    val a = rotation * PI.toFloat() / 180f
    val c = cos(a)
    val s = sin(a)
    fun px(x: Float, y: Float): Float = offset.x + ((x - 0.5f) * c - (y - 0.5f) * s + 0.5f) * w
    fun py(x: Float, y: Float): Float = offset.y + ((x - 0.5f) * s + (y - 0.5f) * c + 0.5f) * h
    val first = cubics[0]
    path.moveTo(px(first.anchor0X, first.anchor0Y), py(first.anchor0X, first.anchor0Y))
    for (cu in cubics) {
        path.cubicTo(
            px(cu.control0X, cu.control0Y), py(cu.control0X, cu.control0Y),
            px(cu.control1X, cu.control1Y), py(cu.control1X, cu.control1Y),
            px(cu.anchor1X, cu.anchor1Y), py(cu.anchor1X, cu.anchor1Y),
        )
    }
    path.close()
}

/** A polygon of [MaterialShapes] as a Compose shape, stretched to the box. */
class PolygonShape(private val polygon: RoundedPolygon, private val rotation: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        appendCubics(path, polygon.cubics, size, rotation)
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean =
        other is PolygonShape && other.polygon === polygon && other.rotation == rotation

    override fun hashCode(): Int = polygon.hashCode() * 31 + rotation.hashCode()
}

/** The in-between shape of [morph] at [progress] (0 = start polygon, 1 = end polygon). */
class MorphShape(private val morph: Morph, private val progress: Float, private val rotation: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        appendCubics(path, morph.asCubics(progress), size, rotation)
        return Outline.Generic(path)
    }
}

fun RoundedPolygon.toShape(rotation: Float = 0f): Shape = PolygonShape(this, rotation)
