package com.example.physics

import com.example.model.DiceType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class PolyFace(
  val vertexIndices: IntArray,
  val normal: Vec3,
  val centroid: Vec3,
  val labelValue: Int,
)

data class PolyhedronMesh(
  val vertices: List<Vec3>,
  val faces: List<PolyFace>,
)

object PolyhedronLibrary {

  private val cache = mutableMapOf<DiceType, PolyhedronMesh>()

  fun getMesh(type: DiceType): PolyhedronMesh {
    return cache.getOrPut(type) {
      when (type) {
        DiceType.D4 -> buildTetrahedron()
        DiceType.D6 -> buildCube()
        DiceType.D8 -> buildOctahedron()
        DiceType.D10 -> buildPentagonalTrapezohedron()
        DiceType.D12 -> buildDodecahedron()
        DiceType.D20 -> buildIcosahedron()
      }
    }
  }

  /**
   * Returns a quaternion that puts the face matching [value] facing straight up (+Z).
   */
  fun targetQuaternionFor(type: DiceType, value: Int, yawRad: Float): Quat {
    val mesh = getMesh(type)
    val face = mesh.faces.firstOrNull { it.labelValue == value } ?: mesh.faces.first()
    val alignTop = Quat.fromTo(face.normal, Vec3(0f, 0f, 1f))
    val yaw = Quat.fromAxisAngle(Vec3(0f, 0f, 1f), yawRad)
    return (yaw * alignTop).normalized()
  }

  private fun buildCube(): PolyhedronMesh {
    val s = 0.62f
    val verts = listOf(
      Vec3(-s, -s, s),  // 0
      Vec3(s, -s, s),   // 1
      Vec3(s, s, s),    // 2
      Vec3(-s, s, s),   // 3
      Vec3(-s, -s, -s), // 4
      Vec3(s, -s, -s),  // 5
      Vec3(s, s, -s),   // 6
      Vec3(-s, s, -s),  // 7
    )
    // Opposite faces add up to 7: (1,6), (2,5), (3,4)
    val rawFaces = listOf(
      intArrayOf(0, 1, 2, 3) to 1, // +Z
      intArrayOf(5, 4, 7, 6) to 6, // -Z
      intArrayOf(3, 2, 6, 7) to 2, // +Y
      intArrayOf(4, 5, 1, 0) to 5, // -Y
      intArrayOf(1, 5, 6, 2) to 3, // +X
      intArrayOf(4, 0, 3, 7) to 4, // -X
    )
    return finalizeMesh(verts, rawFaces)
  }

  private fun buildTetrahedron(): PolyhedronMesh {
    val scale = 0.85f
    val rawVerts = listOf(
      Vec3(1f, 1f, 1f),
      Vec3(1f, -1f, -1f),
      Vec3(-1f, 1f, -1f),
      Vec3(-1f, -1f, 1f),
    ).map { it.normalized() * scale }

    val rawFaces = listOf(
      intArrayOf(0, 2, 1) to 1,
      intArrayOf(0, 1, 3) to 2,
      intArrayOf(0, 3, 2) to 3,
      intArrayOf(1, 2, 3) to 4,
    )
    return finalizeMesh(rawVerts, rawFaces)
  }

  private fun buildOctahedron(): PolyhedronMesh {
    val s = 0.92f
    val verts = listOf(
      Vec3(s, 0f, 0f),
      Vec3(-s, 0f, 0f),
      Vec3(0f, s, 0f),
      Vec3(0f, -s, 0f),
      Vec3(0f, 0f, s),
      Vec3(0f, 0f, -s),
    )
    val rawFaces = listOf(
      intArrayOf(4, 0, 2) to 1,
      intArrayOf(4, 2, 1) to 2,
      intArrayOf(4, 1, 3) to 3,
      intArrayOf(4, 3, 0) to 4,
      intArrayOf(5, 2, 0) to 8,
      intArrayOf(5, 1, 2) to 7,
      intArrayOf(5, 3, 1) to 6,
      intArrayOf(5, 0, 3) to 5,
    )
    return finalizeMesh(verts, rawFaces)
  }

  private fun buildPentagonalTrapezohedron(): PolyhedronMesh {
    // 10 kite faces forming a D10
    val r = 0.86f
    val hTop = 0.88f
    val hMid = 0.19f
    val verts = mutableListOf<Vec3>()
    verts.add(Vec3(0f, 0f, hTop))   // 0: top apex
    verts.add(Vec3(0f, 0f, -hTop))  // 1: bottom apex
    for (i in 0 until 10) {
      val angle = (i * 36.0 * PI / 180.0).toFloat()
      val z = if (i % 2 == 0) hMid else -hMid
      verts.add(Vec3(r * cos(angle), r * sin(angle), z))
    }
    // Vertices 2..11 are ring vertices
    val rawFaces = mutableListOf<Pair<IntArray, Int>>()
    for (k in 0 until 5) {
      val e0 = 2 + (k * 2) % 10
      val o1 = 2 + (k * 2 + 1) % 10
      val e2 = 2 + (k * 2 + 2) % 10
      rawFaces.add(intArrayOf(0, e0, o1, e2) to (k * 2 + 1))

      val o0 = 2 + (k * 2 + 1) % 10
      val e1 = 2 + (k * 2 + 2) % 10
      val o2 = 2 + (k * 2 + 3) % 10
      rawFaces.add(intArrayOf(1, o2, e1, o0) to (10 - k * 2))
    }
    return finalizeMesh(verts, rawFaces)
  }

  private fun buildDodecahedron(): PolyhedronMesh {
    val phi = (1f + sqrt(5f)) / 2f
    val invPhi = 1f / phi
    val rawVerts = listOf(
      Vec3(-1f, -1f, -1f), Vec3(-1f, -1f, 1f), Vec3(-1f, 1f, -1f), Vec3(-1f, 1f, 1f),
      Vec3(1f, -1f, -1f), Vec3(1f, -1f, 1f), Vec3(1f, 1f, -1f), Vec3(1f, 1f, 1f),
      Vec3(0f, -invPhi, -phi), Vec3(0f, -invPhi, phi), Vec3(0f, invPhi, -phi), Vec3(0f, invPhi, phi),
      Vec3(-invPhi, -phi, 0f), Vec3(-invPhi, phi, 0f), Vec3(invPhi, -phi, 0f), Vec3(invPhi, phi, 0f),
      Vec3(-phi, 0f, -invPhi), Vec3(phi, 0f, -invPhi), Vec3(-phi, 0f, invPhi), Vec3(phi, 0f, invPhi),
    ).map { it.normalized() * 0.90f }

    val faceIndices = listOf(
      intArrayOf(3, 11, 9, 1, 18),
      intArrayOf(7, 19, 5, 9, 11),
      intArrayOf(7, 11, 3, 13, 15),
      intArrayOf(7, 15, 6, 17, 19),
      intArrayOf(5, 19, 17, 4, 14),
      intArrayOf(9, 5, 14, 12, 1),
      intArrayOf(1, 12, 0, 16, 18),
      intArrayOf(3, 18, 16, 2, 13),
      intArrayOf(13, 2, 10, 6, 15),
      intArrayOf(6, 10, 8, 4, 17),
      intArrayOf(4, 8, 0, 12, 14),
      intArrayOf(0, 8, 10, 2, 16),
    )
    val rawFaces = faceIndices.mapIndexed { idx, arr -> arr to (idx + 1) }
    return finalizeMesh(rawVerts, rawFaces)
  }

  private fun buildIcosahedron(): PolyhedronMesh {
    val phi = (1f + sqrt(5f)) / 2f
    val rawVerts = listOf(
      Vec3(-1f, phi, 0f), Vec3(1f, phi, 0f), Vec3(-1f, -phi, 0f), Vec3(1f, -phi, 0f),
      Vec3(0f, -1f, phi), Vec3(0f, 1f, phi), Vec3(0f, -1f, -phi), Vec3(0f, 1f, -phi),
      Vec3(phi, 0f, -1f), Vec3(phi, 0f, 1f), Vec3(-phi, 0f, -1f), Vec3(-phi, 0f, 1f),
    ).map { it.normalized() * 0.92f }

    val faceIndices = listOf(
      intArrayOf(0, 11, 5), intArrayOf(0, 5, 1), intArrayOf(0, 1, 7), intArrayOf(0, 7, 10), intArrayOf(0, 10, 11),
      intArrayOf(1, 5, 9), intArrayOf(5, 11, 4), intArrayOf(11, 10, 2), intArrayOf(10, 7, 6), intArrayOf(7, 1, 8),
      intArrayOf(3, 9, 4), intArrayOf(3, 4, 2), intArrayOf(3, 2, 6), intArrayOf(3, 6, 8), intArrayOf(3, 8, 9),
      intArrayOf(4, 9, 5), intArrayOf(2, 4, 11), intArrayOf(6, 2, 10), intArrayOf(8, 6, 7), intArrayOf(9, 8, 1),
    )
    val rawFaces = faceIndices.mapIndexed { idx, arr -> arr to (idx + 1) }
    return finalizeMesh(rawVerts, rawFaces)
  }

  private fun finalizeMesh(
    verts: List<Vec3>,
    rawFaces: List<Pair<IntArray, Int>>,
  ): PolyhedronMesh {
    val faces = rawFaces.map { (indices, value) ->
      var cx = 0f
      var cy = 0f
      var cz = 0f
      for (idx in indices) {
        cx += verts[idx].x
        cy += verts[idx].y
        cz += verts[idx].z
      }
      val centroid = Vec3(cx / indices.size, cy / indices.size, cz / indices.size)
      val v0 = verts[indices[0]]
      val v1 = verts[indices[1]]
      val v2 = verts[indices[2]]
      var normal = (v1 - v0).cross(v2 - v0).normalized()
      // Ensure outward-facing normal
      val fixedIndices = if (normal.dot(centroid) < 0f) {
        normal = normal * -1f
        indices.reversedArray()
      } else {
        indices
      }
      PolyFace(
        vertexIndices = fixedIndices,
        normal = normal,
        centroid = centroid,
        labelValue = value,
      )
    }
    return PolyhedronMesh(verts, faces)
  }
}
