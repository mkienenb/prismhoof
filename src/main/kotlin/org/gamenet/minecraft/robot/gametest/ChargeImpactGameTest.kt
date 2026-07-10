package org.gamenet.minecraft.robot.gametest

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest
import net.minecraft.entity.EntityType
import net.minecraft.test.GameTest
import net.minecraft.test.TestContext
import net.minecraft.util.math.BlockPos
import org.gamenet.minecraft.robot.RobotMod
import org.gamenet.minecraft.robot.entity.AttackExemption
import org.gamenet.minecraft.robot.entity.Charge
import org.gamenet.minecraft.robot.entity.ChargeAttackGoal
import org.gamenet.minecraft.robot.entity.Pose
import org.gamenet.minecraft.robot.entity.UnicornEntity

/**
 * The charge's horn box in a world: what it damages, what it spares, and who gets the credit.
 *
 * The goal is hand-driven, as in `ChargeGameTest`: the 65-tick script and the strike inside
 * its run phase are what is under test, and a selector that only re-checks on even ticks
 * would make "which tick struck" unreadable. Hand-driving also freezes the unicorn in place
 * -- nothing calls `travel` -- so the horn tip is a fixed point through the run, and a victim
 * placed in the box on one tick is still in it on the next. That is the point: it lets the
 * *dedup* be observed as a single application of damage rather than inferred.
 *
 * (The dedup's full logic -- one hit per entity, keyed by id, across any number of ticks --
 * is `ChargeImpactSpec`'s, since victim invulnerability frames would mask a broken hit set
 * here anyway. This proves the wiring: the box finds the victim, the profile's amount lands,
 * the unicorn is credited, and a herd member is passed through.)
 *
 * What this cannot show is whether a charge *looks* like it skewers a line of mobs. Only
 * `runClient` does.
 */
class ChargeImpactGameTest : FabricGameTest {

    /**
     * A living thing in the horn box takes the adult's charge damage, attributed to the
     * unicorn, and dealing it leaves the unicorn unangered.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    fun theHornBoxDamagesAVictimAndCreditsTheUnicorn(context: TestContext) {
        val unicorn = context.spawnEntity(RobotMod.UNICORN, BlockPos(1, 1, 1))
        faceNorthOnGround(unicorn)

        // A far target dead ahead, only so the windup snapshots a heading and the run begins.
        val target = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos(1, 1, 1))
        target.setPosition(unicorn.x, unicorn.y, unicorn.z + 8.0)
        unicorn.target = target

        val goal = ChargeAttackGoal(unicorn)
        context.assertTrue(goal.canStart(), "a target 8 blocks dead ahead is chargeable")
        goal.start()
        context.assertTrue(unicorn.pose == Pose.CHARGE, "start should enter the charge pose")

        // Drive through the windup: the counter reaches the run, but the strike -- which
        // fires inside run() -- has not run yet, so the box can be read before any hit.
        repeat(Charge.WINDUP_TICKS) { goal.tick() }
        context.assertTrue(unicorn.poseTicks == Charge.RUN_BEGINS, "windup leaves the counter at the run")

        // A pig where the horn box now sits. Hand-driven, the unicorn does not move, so the
        // box is fixed and the pig sits in it. Two run ticks: the first strikes, the second
        // proves the second tick does not strike again. (Only two, because a hand-driven
        // unicorn covers no ground and ChargeAttackGoal.stalled ends a motionless run on its
        // third sample; the strike and the dedup are both observable before then, and the
        // full per-id dedup is ChargeImpactSpec's.)
        val box = unicorn.hornBox(1.0f)
        val pig = context.spawnEntity(EntityType.PIG, BlockPos(1, 1, 1))
        pig.setPosition(box.center.x, box.center.y - pig.height / 2.0, box.center.z)
        val fullHealth = pig.health

        repeat(2) { goal.tick() }

        context.assertTrue(
            pig.health == fullHealth - Charge.ADULT_CHARGE_DAMAGE,
            "the pig should take the adult's ${Charge.ADULT_CHARGE_DAMAGE} once: " +
                "health $fullHealth -> ${pig.health}",
        )
        context.assertTrue(
            pig.attacker === unicorn,
            "the hit is attributed to the charging unicorn, so credit and retaliation work",
        )
        context.assertTrue(
            unicorn.attacker == null,
            "dealing collateral must not anger the unicorn: anger comes from damage received",
        )
        // The strike did not stop or slow the charge: the pose is still running and its
        // counter advanced by exactly the two ticks driven.
        context.assertTrue(
            unicorn.pose == Pose.CHARGE && unicorn.poseTicks == Charge.RUN_BEGINS + 2,
            "an entity hit must not stop or slow the charge: it kept ticking through the run",
        )
        context.complete()
    }

    /**
     * A horned entity standing in the horn box is passed through unharmed, and the shared
     * exemption predicate says why: kin are exempt, everything else is not.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    fun aHornedEntityInTheHornBoxIsSpared(context: TestContext) {
        val unicorn = context.spawnEntity(RobotMod.UNICORN, BlockPos(1, 1, 1))
        faceNorthOnGround(unicorn)
        val target = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos(1, 1, 1))
        target.setPosition(unicorn.x, unicorn.y, unicorn.z + 8.0)
        unicorn.target = target

        val goal = ChargeAttackGoal(unicorn)
        goal.start()
        repeat(Charge.WINDUP_TICKS) { goal.tick() }

        val box = unicorn.hornBox(1.0f)
        val foal = context.spawnEntity(RobotMod.BABY_UNICORN, BlockPos(1, 1, 1))
        foal.setPosition(box.center.x, box.center.y - foal.height / 2.0, box.center.z)
        val foalHealth = foal.health

        // The predicate the strike consults, asserted directly on the entities to hand.
        context.assertTrue(AttackExemption.isExempt(unicorn), "a unicorn is horned, so exempt")
        context.assertTrue(AttackExemption.isExempt(foal), "a foal is horned, so exempt")
        val pig = context.spawnEntity(EntityType.PIG, BlockPos(1, 1, 1))
        context.assertTrue(!AttackExemption.isExempt(pig), "a pig is not horned, so not exempt")

        // Two run ticks strike the box the foal sits in; see the sibling test for why two.
        repeat(2) { goal.tick() }

        context.assertTrue(
            foal.health == foalHealth,
            "a horned entity in the horn box must be spared: health $foalHealth -> ${foal.health}",
        )
        context.complete()
    }

    /**
     * A full-gallop hit launches its victim: it gains upward velocity and its
     * `velocityModified` flag is set, so the tracker sends the throw to the client.
     *
     * The clamp *values* are not asserted here -- slice 3's gametest measures the actual
     * fall damage and settles the disputed vertical clamp. This proves only the wiring the
     * pure `ChargeLaunchSpec` cannot: that the strike writes velocity onto a live victim
     * through `setVelocity` and raises the packet flag rather than leaving it flying only on
     * the server. The unicorn is hand-driven and motionless, so its velocity is set to a full
     * charge stride by hand -- the horn box is frozen at the tip and the victim sits in it,
     * exactly as the damage test does, and the impact speed the launch scales by is that
     * stride rather than the zero a frozen entity would otherwise read.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    fun aFullGallopHitLaunchesTheVictimUpAndFlagsTheThrow(context: TestContext) {
        val unicorn = context.spawnEntity(RobotMod.UNICORN, BlockPos(1, 1, 1))
        faceNorthOnGround(unicorn)
        val target = context.spawnEntity(EntityType.ARMOR_STAND, BlockPos(1, 1, 1))
        target.setPosition(unicorn.x, unicorn.y, unicorn.z + 8.0)
        unicorn.target = target

        val goal = ChargeAttackGoal(unicorn)
        goal.start()
        repeat(Charge.WINDUP_TICKS) { goal.tick() }

        val box = unicorn.hornBox(1.0f)
        val pig = context.spawnEntity(EntityType.PIG, BlockPos(1, 1, 1))
        pig.setPosition(box.center.x, box.center.y - pig.height / 2.0, box.center.z)

        // A pig has no knockback resistance, so it takes the full throw. Give the frozen
        // unicorn a real charge stride along its +Z heading so the strike reads a full impact
        // speed; `strikeHornBox` samples this before `run` rewrites it.
        unicorn.setVelocity(0.0, unicorn.velocity.y, Charge.SPEED)

        goal.tick()

        context.assertTrue(
            pig.velocity.y > 0.0,
            "a launched victim gains upward velocity: y=${pig.velocity.y}",
        )
        context.assertTrue(
            pig.velocityModified,
            "the launch sets velocityModified so the tracker sends the throw to the client",
        )
        // Vertical exceeds horizontal, as the whole arc depends on: thrown up more than out.
        val horizontal = Math.sqrt(pig.velocity.x * pig.velocity.x + pig.velocity.z * pig.velocity.z)
        context.assertTrue(
            pig.velocity.y > horizontal,
            "the throw is vertical-dominant: y=${pig.velocity.y} horizontal=$horizontal",
        )
        context.complete()
    }

    /** Yaw zero faces +Z. `canStart` reads bodyYaw, and requires the ground. */
    private fun faceNorthOnGround(unicorn: UnicornEntity) {
        unicorn.bodyYaw = 0.0f
        unicorn.headYaw = 0.0f
        unicorn.yaw = 0.0f
        unicorn.setOnGround(true)
    }
}
