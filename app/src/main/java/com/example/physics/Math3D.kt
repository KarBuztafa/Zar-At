package com.example.physics

import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
  operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
  operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
  operator fun times(scalar: Float) = Vec3(x * scalar, y * scalar, z * scalar)

  fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

  fun cross(other: Vec3): Vec3 = Vec3(
    y * other.z - z * other.y,
    z * other.x - x * other.z,
    x * other.y - y * other.x,
  )

  fun length(): Float = sqrt(x * x + y * y + z * z)

  fun normalized(): Vec3 {
    val len = length()
    return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 1f)
  }
}

data class Quat(val w: Float, val x: Float, val y: Float, val z: Float) {

  fun normalized(): Quat {
    val len = sqrt(w * w + x * x + y * y + z * z)
    return if (len > 1e-6f) Quat(w / len, x / len, y / len, z / len) else IDENTITY
  }

  operator fun times(other: Quat): Quat = Quat(
    w = w * other.w - x * other.x - y * other.y - z * other.z,
    x = w * other.x + x * other.w + y * other.z - z * other.y,
    y = w * other.y - x * other.z + y * other.w + z * other.x,
    z = w * other.z + x * other.y - y * other.x + z * other.w,
  )

  fun rotate(v: Vec3): Vec3 {
    // q * (0, v) * q^-1 (unit quaternion assumed)
    val u = Vec3(x, y, z)
    val s = w
    val uv = u.cross(v)
    val uuv = u.cross(uv)
    return v + (uv * (2f * s)) + (uuv * 2f)
  }

  fun integrate(wx: Float, wy: Float, wz: Float, dt: Float): Quat {
    val halfDt = 0.5f * dt
    val dq = Quat(
      w = (-x * wx - y * wy - z * wz) * halfDt,
      x = (w * wx + y * wz - z * wy) * halfDt,
      y = (w * wy - x * wz + z * wx) * halfDt,
      z = (w * wz + x * wy - y * wx) * halfDt,
    )
    return Quat(w + dq.w, x + dq.x, y + dq.y, z + dq.z).normalized()
  }

  companion object {
    val IDENTITY = Quat(1f, 0f, 0f, 0f)

    fun fromAxisAngle(axis: Vec3, angleRad: Float): Quat {
      val n = axis.normalized()
      val half = angleRad * 0.5f
      val s = sin(half)
      return Quat(cos(half), n.x * s, n.y * s, n.z * s).normalized()
    }

    fun fromTo(from: Vec3, to: Vec3): Quat {
      val f = from.normalized()
      val t = to.normalized()
      val dot = f.dot(t).coerceIn(-1f, 1f)
      if (dot > 0.9999f) return IDENTITY
      if (dot < -0.9999f) {
        val ortho = if (kotlin.math.abs(f.x) < 0.8f) Vec3(1f, 0f, 0f) else Vec3(0f, 1f, 0f)
        val axis = f.cross(ortho).normalized()
        return Quat(0f, axis.x, axis.y, axis.z)
      }
      val cross = f.cross(t)
      return Quat(1f + dot, cross.x, cross.y, cross.z).normalized()
    }

    fun slerp(a: Quat, b: Quat, t: Float): Quat {
      var cosHalfTheta = a.w * b.w + a.x * b.x + a.y * b.y + a.z * b.z
      var target = b
      if (cosHalfTheta < 0f) {
        target = Quat(-b.w, -b.x, -b.y, -b.z)
        cosHalfTheta = -cosHalfTheta
      }
      if (cosHalfTheta > 0.9995f) {
        return Quat(
          a.w + t * (target.w - a.w),
          a.x + t * (target.x - a.x),
          a.y + t * (target.y - a.y),
          a.z + t * (target.z - a.z),
        ).normalized()
      }
      val halfTheta = acos(cosHalfTheta.coerceIn(-1f, 1f))
      val sinHalfTheta = sqrt(1f - cosHalfTheta * cosHalfTheta)
      if (sinHalfTheta < 0.001f) {
        return Quat(
          0.5f * a.w + 0.5f * target.w,
          0.5f * a.x + 0.5f * target.x,
          0.5f * a.y + 0.5f * target.y,
          0.5f * a.z + 0.5f * target.z,
        ).normalized()
      }
      val ratioA = sin((1f - t) * halfTheta) / sinHalfTheta
      val ratioB = sin(t * halfTheta) / sinHalfTheta
      return Quat(
        a.w * ratioA + target.w * ratioB,
        a.x * ratioA + target.x * ratioB,
        a.y * ratioA + target.y * ratioB,
        a.z * ratioA + target.z * ratioB,
      ).normalized()
    }
  }
}
