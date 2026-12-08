package com.example

import com.example.model.DiceMaterial
import com.example.model.DiceType
import com.example.physics.DicePhysicsSimulation
import com.example.physics.PhysicsEvent
import com.example.physics.PolyhedronLibrary
import com.example.physics.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DicePhysicsTest {

  @Test
  fun targetQuaternionAlignsEveryPolyhedronFaceUpward() {
    DiceType.entries.forEach { type ->
      val mesh = PolyhedronLibrary.getMesh(type)
      assertEquals(type.sides, mesh.faces.size)
      for (value in 1..type.sides) {
        val q = PolyhedronLibrary.targetQuaternionFor(type, value, 0.25f)
        val face = mesh.faces.first { it.labelValue == value }
        val rotatedNormal = q.rotate(face.normal)
        assertTrue(
          "Expected $type face $value normal z > 0.99, got ${rotatedNormal.z}",
          rotatedNormal.dot(Vec3(0f, 0f, 1f)) > 0.99f,
        )
      }
    }
  }

  @Test
  fun simulationBouncesAndSettlesCleanly() {
    val sim = DicePhysicsSimulation()
    sim.setupInitialDice(DiceType.D6, 2)
    sim.launchRoll(DiceType.D6, 2, DiceMaterial.IVORY)
    assertTrue(sim.isRolling)

    var impactCount = 0
    var settledEvent = false
    repeat(300) {
      val events = sim.step(1f / 60f, DiceMaterial.IVORY)
      events.forEach { ev ->
        when (ev) {
          is PhysicsEvent.TableImpact -> impactCount++
          is PhysicsEvent.AllSettled -> settledEvent = true
          else -> Unit
        }
      }
      if (!sim.isRolling) return@repeat
    }

    assertTrue("Expected table bounce impacts during roll", impactCount >= 2)
    assertTrue("Expected AllSettled event", settledEvent)
    assertTrue(sim.dice.all { it.settled && it.targetValue in 1..6 })
  }
}
