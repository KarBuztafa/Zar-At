package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.model.DiceMaterial
import com.example.model.DiceType
import com.example.physics.ImpactRipple
import com.example.physics.PolyFace
import com.example.physics.PolyhedronLibrary
import com.example.physics.Quat
import com.example.physics.SimulatedDie
import com.example.physics.Vec3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private val LIGHT_DIR = Vec3(-0.38f, -0.52f, 0.77f).normalized()

@Composable
fun DiceArenaCanvas(
  dice: List<SimulatedDie>,
  ripples: List<ImpactRipple>,
  material: DiceMaterial,
  highlightGold: Color,
  modifier: Modifier = Modifier,
) {
  val textPaint = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
  }

  Canvas(modifier = modifier) {
    val arenaW = size.width
    val arenaH = size.height
    val halfW = arenaW * 0.44f
    val halfH = arenaH * 0.44f
    val centerX = arenaW * 0.5f
    val centerY = arenaH * 0.5f

    val baseDieRadiusPx = when (dice.size) {
      1 -> min(arenaW, arenaH) * 0.165f
      2 -> min(arenaW, arenaH) * 0.145f
      3, 4 -> min(arenaW, arenaH) * 0.125f
      else -> min(arenaW, arenaH) * 0.105f
    }

    // 1. Felt impact ripples and collision clack sparks
    ripples.forEach { ripple ->
      val rx = centerX + ripple.x * halfW
      val ry = centerY + ripple.y * halfH
      val maxR = baseDieRadiusPx * (if (ripple.isClack) 1.15f else 1.55f)
      val r = maxR * (0.35f + ripple.progress * 0.9f)
      val alpha = (1f - ripple.progress) * (0.45f * ripple.strength)
      val color = if (ripple.isClack) Color(0xFFFFE082) else highlightGold

      drawCircle(
        color = color.copy(alpha = alpha),
        radius = r,
        center = Offset(rx, ry),
        style = Stroke(width = (3f - ripple.progress * 2f).coerceAtLeast(1f)),
      )

      if (ripple.isClack && ripple.progress < 0.5f) {
        val sparkAlpha = (1f - ripple.progress * 2f) * 0.7f
        for (k in 0 until 6) {
          val a = k * (PI.toFloat() / 3f) + ripple.progress * 0.5f
          val inner = r * 0.25f
          val outer = r * 0.72f
          drawLine(
            color = Color(0xFFFFF4C8).copy(alpha = sparkAlpha),
            start = Offset(rx + cos(a) * inner, ry + sin(a) * inner),
            end = Offset(rx + cos(a) * outer, ry + sin(a) * outer),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round,
          )
        }
      }
    }

    // 2. Sort dice back-to-front by height (z) so airborne dice overlap grounded ones properly
    val sortedDice = dice.sortedBy { it.z }

    // 3. Draw motion trails and dynamic cast shadows first
    sortedDice.forEach { die ->
      val sx = centerX + die.x * halfW
      val sy = centerY + die.y * halfH
      val heightScale = 1f + die.z * 0.24f
      val rPx = baseDieRadiusPx * heightScale

      // Motion streak trails
      die.trail.forEach { tp ->
        val tx = centerX + tp.x * halfW
        val ty = centerY + tp.y * halfH - tp.z * baseDieRadiusPx * 0.55f
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              material.edgeHighlight.copy(alpha = tp.alpha * 0.24f),
              Color.Transparent,
            ),
            center = Offset(tx, ty),
            radius = rPx * 0.9f,
          ),
          radius = rPx * 0.9f,
          center = Offset(tx, ty),
        )
      }

      // Soft cast shadow on the felt table
      val shadowOffX = (0.12f + die.z * 0.26f) * baseDieRadiusPx
      val shadowOffY = (0.18f + die.z * 0.36f) * baseDieRadiusPx
      val shadowRadius = baseDieRadiusPx * (1.10f + die.z * 0.32f)
      val shadowAlpha = (0.50f - die.z * 0.14f).coerceIn(0.14f, 0.52f)
      val shadowCenter = Offset(sx + shadowOffX, sy + shadowOffY)

      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            Color.Black.copy(alpha = shadowAlpha),
            Color.Black.copy(alpha = shadowAlpha * 0.45f),
            Color.Transparent,
          ),
          center = shadowCenter,
          radius = shadowRadius,
        ),
        radius = shadowRadius,
        center = shadowCenter,
      )

      // Settle celebration aura or lock halo
      if (die.settleGlow > 0.02f) {
        val isHigh = die.targetValue == die.type.sides
        val auraColor = if (isHigh) highlightGold else material.edgeHighlight
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              auraColor.copy(alpha = die.settleGlow * 0.42f),
              Color.Transparent,
            ),
            center = Offset(sx, sy),
            radius = baseDieRadiusPx * (1.35f + (1f - die.settleGlow) * 0.35f),
          ),
          radius = baseDieRadiusPx * 1.7f,
          center = Offset(sx, sy),
        )
      }

      if (die.isLocked) {
        drawCircle(
          color = highlightGold.copy(alpha = 0.85f),
          radius = baseDieRadiusPx * 1.12f,
          center = Offset(sx, sy),
          style = Stroke(width = 4.5f),
        )
        drawCircle(
          color = highlightGold.copy(alpha = 0.14f),
          radius = baseDieRadiusPx * 1.12f,
          center = Offset(sx, sy),
        )
      }
    }

    // 4. Render each 3D projected die
    sortedDice.forEach { die ->
      val sx = centerX + die.x * halfW
      val sy = centerY + die.y * halfH - die.z * baseDieRadiusPx * 0.55f
      val heightScale = 1f + die.z * 0.24f
      val scalePx = baseDieRadiusPx * heightScale

      draw3DDie(
        die = die,
        center = Offset(sx, sy),
        scalePx = scalePx,
        material = material,
        textPaint = textPaint,
      )
    }
  }
}

private fun DrawScope.draw3DDie(
  die: SimulatedDie,
  center: Offset,
  scalePx: Float,
  material: DiceMaterial,
  textPaint: Paint,
) {
  val mesh = PolyhedronLibrary.getMesh(die.type)
  val cameraDist = 4.6f

  val transformedVerts = mesh.vertices.map { v -> die.rotation.rotate(v) }

  fun project(v: Vec3): Offset {
    val persp = cameraDist / (cameraDist - v.z)
    return Offset(
      x = center.x + v.x * scalePx * persp,
      y = center.y + v.y * scalePx * persp,
    )
  }

  val projectedVerts = transformedVerts.map(::project)

  data class VisibleFace(
    val face: PolyFace,
    val rotNormal: Vec3,
    val rotCentroid: Vec3,
    val avgZ: Float,
    val light: Float,
  )

  val visibleFaces = mesh.faces.mapNotNull { face ->
    val rotNormal = die.rotation.rotate(face.normal)
    val rotCentroid = die.rotation.rotate(face.centroid)
    // Camera is along +Z looking at origin; backface cull if view vector · normal <= 0
    val viewDir = Vec3(-rotCentroid.x, -rotCentroid.y, cameraDist - rotCentroid.z).normalized()
    if (rotNormal.dot(viewDir) <= -0.04f) {
      null
    } else {
      val avgZ = face.vertexIndices.map { transformedVerts[it].z }.average().toFloat()
      val diffuse = rotNormal.dot(LIGHT_DIR).coerceIn(0f, 1f)
      VisibleFace(face, rotNormal, rotCentroid, avgZ, diffuse)
    }
  }.sortedBy { it.avgZ }

  val topMostFace = visibleFaces.maxByOrNull { it.rotNormal.z }

  visibleFaces.forEach { vf ->
    val pts = vf.face.vertexIndices.map { projectedVerts[it] }
    if (pts.size < 3) return@forEach

    val path = Path().apply {
      moveTo(pts[0].x, pts[0].y)
      for (k in 1 until pts.size) {
        lineTo(pts[k].x, pts[k].y)
      }
      close()
    }

    // Smooth 3-stop shading based on surface normal lighting
    val baseColor = when {
      vf.light > 0.65f -> lerp(material.bodyMid, material.bodyLight, (vf.light - 0.65f) / 0.35f)
      vf.light > 0.25f -> lerp(material.bodyDark, material.bodyMid, (vf.light - 0.25f) / 0.40f)
      else -> lerp(material.bodyDark * 0.72f, material.bodyDark, vf.light / 0.25f)
    }

    val highlightColor = lerp(baseColor, material.edgeHighlight, 0.22f * vf.light)
    val shadowColor = lerp(baseColor, Color.Black, 0.18f)

    // Compute gradient span across face
    val minX = pts.minOf { it.x }
    val minY = pts.minOf { it.y }
    val maxX = pts.maxOf { it.x }
    val maxY = pts.maxOf { it.y }

    drawPath(
      path = path,
      brush = Brush.linearGradient(
        colors = listOf(highlightColor, baseColor, shadowColor),
        start = Offset(minX, minY),
        end = Offset(maxX, maxY),
      ),
    )

    // Crisp beveled edge stroke
    drawPath(
      path = path,
      color = material.edgeHighlight.copy(alpha = 0.28f + vf.light * 0.35f),
      style = Stroke(
        width = (scalePx * 0.032f).coerceIn(1.5f, 3.6f),
        join = StrokeJoin.Round,
      ),
    )

    // Draw pips for D6 or crisp numbers for polyhedra
    if (die.type == DiceType.D6) {
      drawCubeFacePips(
        face = vf.face,
        rotation = die.rotation,
        project = ::project,
        scalePx = scalePx,
        material = material,
        normalZ = vf.rotNormal.z,
      )
    } else {
      val faceCenter = project(vf.rotCentroid)
      val displayNum = if (die.settled && vf == topMostFace) {
        die.targetValue
      } else {
        vf.face.labelValue
      }
      val foreshortening = vf.rotNormal.z.coerceIn(0.25f, 1f)
      val fontSize = scalePx * when (die.type) {
        DiceType.D4 -> 0.36f
        DiceType.D8 -> 0.34f
        DiceType.D10 -> 0.31f
        DiceType.D12 -> 0.28f
        DiceType.D20 -> 0.24f
        DiceType.D6 -> 0.36f
      } * (0.65f + 0.35f * foreshortening)

      val isTopSettled = die.settled && vf == topMostFace
      val inkColor = if (isTopSettled && displayNum == die.type.sides) {
        material.accentPipColor
      } else {
        material.pipOrTextColor
      }

      textPaint.color = inkColor.copy(alpha = (0.35f + vf.rotNormal.z * 0.65f).coerceIn(0.25f, 1f)).toArgb()
      textPaint.textSize = fontSize

      val fm = textPaint.fontMetrics
      val yOffset = -(fm.ascent + fm.descent) * 0.5f
      drawContext.canvas.nativeCanvas.drawText(
        displayNum.toString(),
        faceCenter.x,
        faceCenter.y + yOffset,
        textPaint,
      )
    }
  }
}

private operator fun Color.times(factor: Float): Color = Color(
  red = (red * factor).coerceIn(0f, 1f),
  green = (green * factor).coerceIn(0f, 1f),
  blue = (blue * factor).coerceIn(0f, 1f),
  alpha = alpha,
)

private fun DrawScope.drawCubeFacePips(
  face: PolyFace,
  rotation: Quat,
  project: (Vec3) -> Offset,
  scalePx: Float,
  material: DiceMaterial,
  normalZ: Float,
) {
  // Build local orthonormal basis (u, v) on the cube face
  val n = face.normal
  val upRef = if (abs(n.y) < 0.9f) Vec3(0f, 1f, 0f) else Vec3(1f, 0f, 0f)
  val u = upRef.cross(n).normalized()
  val v = n.cross(u).normalized()

  val spread = 0.33f
  val pipCoords: List<Pair<Float, Float>> = when (face.labelValue) {
    1 -> listOf(0f to 0f)
    2 -> listOf(-spread to -spread, spread to spread)
    3 -> listOf(-spread to -spread, 0f to 0f, spread to spread)
    4 -> listOf(-spread to -spread, spread to -spread, -spread to spread, spread to spread)
    5 -> listOf(-spread to -spread, spread to -spread, 0f to 0f, -spread to spread, spread to spread)
    else -> listOf(
      -spread to -spread, spread to -spread,
      -spread to 0f, spread to 0f,
      -spread to spread, spread to spread,
    )
  }

  val baseRadius = scalePx * (if (face.labelValue == 1) 0.145f else 0.108f)
  val alpha = (0.45f + normalZ * 0.55f).coerceIn(0.30f, 1f)
  val pipColor = (if (face.labelValue == 1 || face.labelValue == 6) material.accentPipColor else material.pipOrTextColor)
    .copy(alpha = alpha)

  val rotU = rotation.rotate(u)
  val rotV = rotation.rotate(v)
  val rotC = rotation.rotate(face.centroid)

  // Slight foreshortening ellipse approximation using projected neighbor offsets
  val scaleForeshorten = (0.45f + 0.55f * normalZ.coerceIn(0f, 1f))
  val radius = baseRadius * scaleForeshorten

  pipCoords.forEach { (pu, pv) ->
    val local3D = rotC + (rotU * pu) + (rotV * pv)
    val screenPos = project(local3D)

    // Subtle recessed pip rim highlight + dark inner pit
    drawCircle(
      color = material.edgeHighlight.copy(alpha = alpha * 0.35f),
      radius = radius * 1.12f,
      center = Offset(screenPos.x + 0.8f, screenPos.y + 1.0f),
    )
    drawCircle(
      color = pipColor,
      radius = radius,
      center = screenPos,
    )
  }
}
