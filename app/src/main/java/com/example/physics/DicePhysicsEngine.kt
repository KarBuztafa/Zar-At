package com.example.physics

import androidx.compose.runtime.Immutable
import com.example.model.DiceMaterial
import com.example.model.DiceType
import java.security.SecureRandom
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

@Immutable
data class TrailPoint(
  val x: Float,
  val y: Float,
  val z: Float,
  val alpha: Float,
)

@Immutable
data class ImpactRipple(
  val id: Long,
  val x: Float,
  val y: Float,
  val progress: Float, // 0..1
  val strength: Float,
  val isClack: Boolean = false,
)

@Immutable
data class SimulatedDie(
  val id: Int,
  val type: DiceType,
  val targetValue: Int,
  val isLocked: Boolean,
  val x: Float,
  val y: Float,
  val z: Float,
  val vx: Float,
  val vy: Float,
  val vz: Float,
  val rotation: Quat,
  val targetRotation: Quat,
  val wx: Float,
  val wy: Float,
  val wz: Float,
  val settled: Boolean,
  val bounceCount: Int,
  val settleGlow: Float, // 0..1 pulse after landing
  val trail: List<TrailPoint> = emptyList(),
)

sealed interface PhysicsEvent {
  data class TableImpact(val panX: Float, val speedNorm: Float) : PhysicsEvent
  data class RimKnock(val panX: Float, val speedNorm: Float) : PhysicsEvent
  data class DiceClack(val panX: Float, val speedNorm: Float, val x: Float, val y: Float) : PhysicsEvent
  data class AllSettled(val values: List<Int>) : PhysicsEvent
}

class DicePhysicsSimulation {

  private val secureRandom = SecureRandom()
  private var rippleSeq = 0L

  var dice: List<SimulatedDie> = emptyList()
    private set

  var ripples: List<ImpactRipple> = emptyList()
    private set

  var isRolling: Boolean = false
    private set

  var isShakingInHand: Boolean = false
    private set

  private var rollElapsedSec = 0f

  fun setupInitialDice(type: DiceType, count: Int) {
    val slots = restingSlots(count)
    dice = List(count) { idx ->
      val value = secureRandom.nextInt(type.sides) + 1
      val yaw = (secureRandom.nextFloat() - 0.5f) * 0.45f
      val q = PolyhedronLibrary.targetQuaternionFor(type, value, yaw)
      SimulatedDie(
        id = idx,
        type = type,
        targetValue = value,
        isLocked = false,
        x = slots[idx].first,
        y = slots[idx].second,
        z = 0f,
        vx = 0f,
        vy = 0f,
        vz = 0f,
        rotation = q,
        targetRotation = q,
        wx = 0f,
        wy = 0f,
        wz = 0f,
        settled = true,
        bounceCount = 0,
        settleGlow = 0f,
      )
    }
    ripples = emptyList()
    isRolling = false
  }

  fun toggleLock(dieId: Int): Boolean {
    if (isRolling) return false
    var newLock = false
    dice = dice.map { die ->
      if (die.id == dieId) {
        newLock = !die.isLocked
        die.copy(isLocked = newLock)
      } else {
        die
      }
    }
    return newLock
  }

  fun setShaking(shaking: Boolean) {
    isShakingInHand = shaking
  }

  fun launchRoll(
    type: DiceType,
    count: Int,
    material: DiceMaterial,
    throwVx: Float = 0f,
    throwVy: Float = 0f,
  ) {
    val existing = dice
    val hasCustomThrow = hypot(throwVx, throwVy) > 0.25f
    val slots = restingSlots(count)

    dice = List(count) { idx ->
      val prev = existing.getOrNull(idx)
      if (prev != null && prev.type == type && prev.isLocked) {
        prev.copy(settled = true, settleGlow = 0.3f, trail = emptyList())
      } else {
        val value = secureRandom.nextInt(type.sides) + 1
        val finalYaw = (secureRandom.nextFloat() - 0.5f) * 0.55f
        val targetQ = PolyhedronLibrary.targetQuaternionFor(type, value, finalYaw)

        val angle = secureRandom.nextFloat() * (2f * PI.toFloat())
        val baseSpeed = if (hasCustomThrow) 0.55f else 1.35f + secureRandom.nextFloat() * 0.85f
        val vx = if (hasCustomThrow) {
          throwVx.coerceIn(-2.8f, 2.8f) + (secureRandom.nextFloat() - 0.5f) * 0.7f
        } else {
          cos(angle) * baseSpeed
        }
        val vy = if (hasCustomThrow) {
          throwVy.coerceIn(-2.8f, 2.8f) + (secureRandom.nextFloat() - 0.5f) * 0.7f
        } else {
          sin(angle) * baseSpeed
        }

        val startX = (slots[idx].first * 0.65f + (secureRandom.nextFloat() - 0.5f) * 0.22f)
          .coerceIn(-0.72f, 0.72f)
        val startY = (slots[idx].second * 0.65f + (secureRandom.nextFloat() - 0.5f) * 0.22f)
          .coerceIn(-0.72f, 0.72f)

        val randomAxis = Vec3(
          secureRandom.nextFloat() - 0.5f,
          secureRandom.nextFloat() - 0.5f,
          secureRandom.nextFloat() - 0.5f,
        )
        val initialQ = Quat.fromAxisAngle(randomAxis, secureRandom.nextFloat() * 6.28f)

        val spinScale = 14f / material.massFactor
        SimulatedDie(
          id = idx,
          type = type,
          targetValue = value,
          isLocked = false,
          x = startX,
          y = startY,
          z = 1.45f + secureRandom.nextFloat() * 0.65f,
          vx = vx,
          vy = vy,
          vz = 1.8f + secureRandom.nextFloat() * 1.4f,
          rotation = initialQ,
          targetRotation = targetQ,
          wx = (secureRandom.nextFloat() - 0.5f) * 2f * spinScale,
          wy = (secureRandom.nextFloat() - 0.5f) * 2f * spinScale,
          wz = (secureRandom.nextFloat() - 0.5f) * 1.6f * spinScale,
          settled = false,
          bounceCount = 0,
          settleGlow = 0f,
          trail = emptyList(),
        )
      }
    }

    isShakingInHand = false
    isRolling = dice.any { !it.settled }
    rollElapsedSec = 0f
  }

  fun step(dtSec: Float, material: DiceMaterial): List<PhysicsEvent> {
    val dt = dtSec.coerceIn(0.001f, 0.033f)
    val events = mutableListOf<PhysicsEvent>()

    // Update ripples regardless of roll state
    ripples = ripples.mapNotNull { ripple ->
      val nextProg = ripple.progress + dt * if (ripple.isClack) 3.4f else 2.4f
      if (nextProg >= 1f) null else ripple.copy(progress = nextProg)
    }

    if (isShakingInHand) {
      dice = dice.map { die ->
        if (die.isLocked) {
          die
        } else {
          val jitterX = (secureRandom.nextFloat() - 0.5f) * 0.09f
          val jitterY = (secureRandom.nextFloat() - 0.5f) * 0.09f
          val nextQ = die.rotation.integrate(11f, -9f, 7f, dt)
          die.copy(
            x = (die.x * 0.85f + jitterX).coerceIn(-0.65f, 0.65f),
            y = (die.y * 0.85f + jitterY).coerceIn(-0.65f, 0.65f),
            z = 0.85f + sin((System.nanoTime() / 1_000_000.0) * 0.03 + die.id).toFloat() * 0.14f,
            rotation = nextQ,
            settled = false,
          )
        }
      }
      return events
    }

    // Decay settleGlow smoothly even after settling
    if (!isRolling) {
      if (dice.any { it.settleGlow > 0.005f }) {
        dice = dice.map { die ->
          if (die.settleGlow > 0.005f) {
            die.copy(settleGlow = (die.settleGlow - dt * 1.25f).coerceAtLeast(0f))
          } else {
            die
          }
        }
      }
      return events
    }

    rollElapsedSec += dt
    val gravity = -9.6f * material.massFactor
    val airDrag = 0.992f
    val floorFriction = 0.92f
    val boundLimit = 0.78f
    val dieRadius = when (dice.size) {
      1 -> 0.20f
      2 -> 0.19f
      3, 4 -> 0.17f
      else -> 0.15f
    }

    val updated = dice.toMutableList()

    for (i in updated.indices) {
      val d = updated[i]
      if (d.settled) continue

      var x = d.x + d.vx * dt
      var y = d.y + d.vy * dt
      var z = d.z + d.vz * dt
      var vx = d.vx * airDrag
      var vy = d.vy * airDrag
      var vz = d.vz + gravity * dt
      var wx = d.wx * 0.993f
      var wy = d.wy * 0.993f
      var wz = d.wz * 0.993f
      var bounceCount = d.bounceCount
      var settled = false

      // Floor collision
      if (z <= 0f) {
        val impactSpeed = abs(vz)
        z = 0f
        if (impactSpeed > 0.55f && rollElapsedSec < 2.2f) {
          vz = impactSpeed * material.restitution
          vx *= floorFriction
          vy *= floorFriction
          // Add slight spin perturbation from table friction
          wx = wx * 0.72f + vy * 2.1f
          wy = wy * 0.72f - vx * 2.1f
          wz *= 0.75f
          bounceCount++

          val norm = (impactSpeed / 5.5f).coerceIn(0.12f, 1.0f)
          events.add(PhysicsEvent.TableImpact(panX = x, speedNorm = norm))
          ripples = ripples + ImpactRipple(
            id = ++rippleSeq,
            x = x,
            y = y,
            progress = 0f,
            strength = norm,
          )
        } else {
          vz = 0f
          vx *= 0.84f
          vy *= 0.84f
          wx *= 0.82f
          wy *= 0.82f
          wz *= 0.82f
        }
      }

      // Tray wall collisions
      if (x > boundLimit) {
        x = boundLimit
        val wallSpeed = abs(vx)
        vx = -wallSpeed * 0.68f
        wz += vy * 1.8f
        if (wallSpeed > 0.35f) {
          events.add(PhysicsEvent.RimKnock(panX = 0.85f, speedNorm = (wallSpeed / 2.6f).coerceIn(0.15f, 1f)))
        }
      } else if (x < -boundLimit) {
        x = -boundLimit
        val wallSpeed = abs(vx)
        vx = wallSpeed * 0.68f
        wz -= vy * 1.8f
        if (wallSpeed > 0.35f) {
          events.add(PhysicsEvent.RimKnock(panX = -0.85f, speedNorm = (wallSpeed / 2.6f).coerceIn(0.15f, 1f)))
        }
      }

      if (y > boundLimit) {
        y = boundLimit
        val wallSpeed = abs(vy)
        vy = -wallSpeed * 0.68f
        if (wallSpeed > 0.35f) {
          events.add(PhysicsEvent.RimKnock(panX = x, speedNorm = (wallSpeed / 2.6f).coerceIn(0.15f, 1f)))
        }
      } else if (y < -boundLimit) {
        y = -boundLimit
        val wallSpeed = abs(vy)
        vy = wallSpeed * 0.68f
        if (wallSpeed > 0.35f) {
          events.add(PhysicsEvent.RimKnock(panX = x, speedNorm = (wallSpeed / 2.6f).coerceIn(0.15f, 1f)))
        }
      }

      // Integrate orientation and blend smoothly toward target face as kinetic energy drops
      var nextQ = d.rotation.integrate(wx, wy, wz, dt)
      val linearSpeed = hypot(vx, vy)
      val lowEnergy = (z < 0.08f && abs(vz) < 0.7f && linearSpeed < 0.75f && bounceCount >= 1) ||
        rollElapsedSec > 1.55f

      if (lowEnergy) {
        val blendRate = if (rollElapsedSec > 2.0f) 14f else 9.5f
        nextQ = Quat.slerp(nextQ, d.targetRotation, (blendRate * dt).coerceIn(0.05f, 0.45f))
        wx *= 0.80f
        wy *= 0.80f
        wz *= 0.80f

        val dotAlign = abs(
          nextQ.w * d.targetRotation.w +
            nextQ.x * d.targetRotation.x +
            nextQ.y * d.targetRotation.y +
            nextQ.z * d.targetRotation.z
        )
        if ((z <= 0.005f && linearSpeed < 0.06f && dotAlign > 0.997f) || rollElapsedSec > 2.65f) {
          nextQ = d.targetRotation
          z = 0f
          vx = 0f
          vy = 0f
          vz = 0f
          wx = 0f
          wy = 0f
          wz = 0f
          settled = true
        }
      }

      val nextTrail = if (!settled && (z > 0.25f || linearSpeed > 0.9f)) {
        (listOf(TrailPoint(x, y, z, 0.45f)) + d.trail.mapNotNull {
          val a = it.alpha - dt * 2.6f
          if (a <= 0.02f) null else it.copy(alpha = a)
        }).take(6)
      } else {
        d.trail.mapNotNull {
          val a = it.alpha - dt * 3.5f
          if (a <= 0.02f) null else it.copy(alpha = a)
        }
      }

      updated[i] = d.copy(
        x = x,
        y = y,
        z = z,
        vx = vx,
        vy = vy,
        vz = vz,
        rotation = nextQ,
        wx = wx,
        wy = wy,
        wz = wz,
        settled = settled,
        bounceCount = bounceCount,
        settleGlow = if (settled) 1f else 0f,
        trail = nextTrail,
      )
    }

    // Die-to-die elastic collisions in 2D/3D space
    val minDist = dieRadius * 2.05f
    for (i in 0 until updated.size) {
      for (j in i + 1 until updated.size) {
        val a = updated[i]
        val b = updated[j]
        if (abs(a.z - b.z) > 0.55f) continue

        val dx = b.x - a.x
        val dy = b.y - a.y
        val dist = sqrt(dx * dx + dy * dy)
        if (dist < minDist) {
          val nx = if (dist > 1e-4f) dx / dist else 1f
          val ny = if (dist > 1e-4f) dy / dist else 0f
          val overlap = (minDist - dist) * 0.5f

          val aMove = if (a.isLocked) 0f else 1f
          val bMove = if (b.isLocked) 0f else 1f
          val totalMove = (aMove + bMove).coerceAtLeast(1f)

          val ax = (a.x - nx * overlap * (aMove / totalMove) * 2f).coerceIn(-boundLimit, boundLimit)
          val ay = (a.y - ny * overlap * (aMove / totalMove) * 2f).coerceIn(-boundLimit, boundLimit)
          val bx = (b.x + nx * overlap * (bMove / totalMove) * 2f).coerceIn(-boundLimit, boundLimit)
          val by = (b.y + ny * overlap * (bMove / totalMove) * 2f).coerceIn(-boundLimit, boundLimit)

          val relVx = b.vx - a.vx
          val relVy = b.vy - a.vy
          val velAlongNormal = relVx * nx + relVy * ny

          var avx = a.vx
          var avy = a.vy
          var bvx = b.vx
          var bvy = b.vy

          if (velAlongNormal < 0f) {
            val impulse = -(1f + 0.72f) * velAlongNormal * 0.5f
            if (!a.isLocked) {
              avx -= impulse * nx
              avy -= impulse * ny
            }
            if (!b.isLocked) {
              bvx += impulse * nx
              bvy += impulse * ny
            }
            val impactMag = abs(velAlongNormal)
            if (impactMag > 0.25f) {
              val midX = (ax + bx) * 0.5f
              val midY = (ay + by) * 0.5f
              val norm = (impactMag / 2.8f).coerceIn(0.2f, 1f)
              events.add(PhysicsEvent.DiceClack(panX = midX, speedNorm = norm, x = midX, y = midY))
              ripples = ripples + ImpactRipple(
                id = ++rippleSeq,
                x = midX,
                y = midY,
                progress = 0f,
                strength = norm,
                isClack = true,
              )
            }
          }

          updated[i] = a.copy(x = ax, y = ay, vx = avx, vy = avy)
          updated[j] = b.copy(x = bx, y = by, vx = bvx, vy = bvy)
        }
      }
    }

    dice = updated

    if (dice.all { it.settled }) {
      isRolling = false
      events.add(PhysicsEvent.AllSettled(dice.map { it.targetValue }))
    }

    return events
  }

  private fun restingSlots(count: Int): List<Pair<Float, Float>> = when (count) {
    1 -> listOf(0f to 0f)
    2 -> listOf(-0.28f to 0.04f, 0.28f to -0.04f)
    3 -> listOf(-0.34f to 0.16f, 0.34f to 0.16f, 0f to -0.26f)
    4 -> listOf(-0.30f to -0.26f, 0.30f to -0.26f, -0.30f to 0.26f, 0.30f to 0.26f)
    5 -> listOf(-0.36f to -0.28f, 0.36f to -0.28f, 0f to 0f, -0.36f to 0.28f, 0.36f to 0.28f)
    else -> listOf(
      -0.36f to -0.30f, 0f to -0.30f, 0.36f to -0.30f,
      -0.36f to 0.30f, 0f to 0.30f, 0.36f to 0.30f,
    )
  }
}
