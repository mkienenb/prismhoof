package org.gamenet.minecraft.prismhoof.entity

import net.minecraft.entity.EntityType
import net.minecraft.entity.LivingEntity
import net.minecraft.entity.ai.goal.ActiveTargetGoal
import net.minecraft.entity.ai.goal.LookAroundGoal
import net.minecraft.entity.ai.goal.LookAtEntityGoal
import net.minecraft.entity.ai.goal.SwimGoal
import net.minecraft.entity.ai.goal.WanderAroundFarGoal
import net.minecraft.entity.attribute.DefaultAttributeContainer
import net.minecraft.entity.attribute.EntityAttributes
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.registry.tag.FluidTags
import net.minecraft.world.World

class UnicornEntity(type: EntityType<out UnicornEntity>, world: World) :
    HornedEntity(type, world, HORN, REAR, SWIM_SINK, DAZE) {

    /** An adult charges, and its horn skewers. The stomp and kick arrive with their goals. */
    override val attackProfile = AttackProfile.ADULT

    override fun initGoals() {
        goalSelector.add(0, SwimGoal(this))
        // The attack, above everything that could steer it. A charge that a wander goal
        // is allowed to nudge is a chase.
        goalSelector.add(1, ChargeAttackGoal(this))
        // Above the wander and look goals: while a rainbow runs it must hold the
        // MOVE and LOOK controls, or the anchors drift and the arc shears.
        goalSelector.add(2, RainbowPoseGoal(this))
        // Below the attacks, and it only runs when none of them is legal.
        goalSelector.add(3, RepositionGoal(this))
        // Wanders faster than the bipeds do -- the trot in UnicornModel.setAngles
        // is scaled by limbDistance, so a slow amble barely animates.
        goalSelector.add(4, WanderAroundFarGoal(this, 1.2))
        goalSelector.add(5, LookAtEntityGoal(this, PlayerEntity::class.java, 10.0f))
        goalSelector.add(6, LookAroundGoal(this))

        @Suppress("KotlinConstantConditions")
        if (FORCED_FOR_TESTING_DO_NOT_COMMIT) {
            // Everything alive that is not itself horned: players, the other mod
            // entities, and vanilla mobs. HornedEntity is the base of both the adult
            // and the baby, so this is the whole of "not a unicorn".
            //
            // A reciprocal chance of 1 retests every tick rather than one tick in ten,
            // so a charge starts as soon as one is legal instead of up to half a second
            // later. checkCanNavigate stays false: the charge is a straight run and does
            // not want a path.
            targetSelector.add(
                1,
                ActiveTargetGoal(this, LivingEntity::class.java, 1, true, false) {
                    it !is HornedEntity
                },
            )
        }
    }

    /**
     * An adult stands taller than one block, so it wades through a puddle rather
     * than swimming it -- but [SwimGoal] bobs it off the bottom, which defeats the
     * inherited `!isOnGround` half of the test on its own. Requiring water in the
     * block *below* the one the hooves are in is a property of the pool and not of
     * the bob: a one-block pool can never satisfy it, at any point in the jump.
     *
     * The adult is drawn a full block down while paddling ([SWIM_SINK]), so getting
     * this wrong is not subtle -- the hooves punch through the seabed.
     */
    override fun isAfloat(): Boolean =
        super.isAfloat() && world.getFluidState(blockPos.down()).isIn(FluidTags.WATER)

    companion object {
        /**
         * Forces every player into active hostile targeting. **Never the shipped
         * behavior**, and it is committed as `false`.
         *
         * Until the `undead-hostility-and-anger` and `territory` phases land there is no
         * other way for a unicorn to acquire a target, and an attack goal with no target
         * can be neither watched nor tuned. Flip it to `true`, look at the charge, flip
         * it back. It writes no anger state and exercises no territorial lapse: it puts a
         * target in front of the goals and does nothing else, so nothing observed through
         * it says anything about how a unicorn decides to attack.
         *
         * The token is exact so `grep -rn "FORCED" src/main/kotlin/` finds it before a
         * commit, as the project's convention requires.
         */
        const val FORCED_FOR_TESTING_DO_NOT_COMMIT = false

        // UnicornModel's head pivot is (0, 3, -8); its horn_tip cuboid centres on
        // (0, -16, -11.5) from there. See HornedEntity.Horn for the unit conversion.
        private val HORN = Horn(
            neckUp = 1.3125,        // (24 - 3) / 16
            neckForward = 0.5,      // 8 / 16, along the facing
            hornUp = 1.0,           // 16 / 16, above the head pivot
            hornForward = 0.71875,  // 11.5 / 16, ahead of the head pivot
            // One sparkle every 0.4s to 0.75s, so the horn twinkles rather than smokes.
            minTicks = 8,
            jitterTicks = 8,
            // Sparkles hang in a shell around the tip, never on it. Blocks are metres,
            // so this is roughly 4 to 9 inches out.
            inner = 0.10,
            outer = 0.24,
            dustScale = 0.8f,
        )

        /**
         * The ring of stars, measured off the head pivot at [HORN]`.neckUp` = 1.3125.
         *
         * [Daze.ringUp] clears the horn, which stands 1.0 block above that pivot -- so the
         * ring floats a quarter of a block over the point of the horn, and the horn spears
         * up into it as the head lolls. Below the tip the horn would cut the ring in half;
         * much above it the ring detaches from the animal and reads as weather.
         *
         * That puts the ring 2.56 blocks up, about a block above a player's eyes.
         *
         * [Daze.ringForward] carries the orbit forward off the neck joint and over the
         * muzzle; without it a ring this size floats back over the withers, which is what
         * the first screenshots showed. The radius is a touch narrower than the head so the
         * stars clear the ears without hooping the whole skull.
         *
         * The stars are big -- [Daze.starHalfSize] 0.24 is a star nearly half a block
         * across, better than half the orbit's radius. A daze star should be a fat cartoon
         * star you cannot miss, not a sparkle. Three of them at this size still leave clear
         * gaps around the orbit, so they read as three stars going round rather than a
         * solid crown.
         */
        private val DAZE = Daze(
            ringUp = 1.15,
            ringForward = 0.45,
            ringRadius = 0.42,
            starHalfSize = 0.24,
        )

        // UnicornModel's hind leg pivots are (+-3, 10, 5), and the hooves land on
        // y=24. So the hip rides 14px above the ground and 5px behind centre, and
        // the leg is two 7px segments hinged at y=17.
        private val REAR = Rear(
            pivotUp = 0.875,     // (24 - 10) / 16
            pivotBack = 0.3125,  // 5 / 16, behind the facing
            // Small, because the fold angle is acos(1 - sink/leg) and cosine is
            // flat near zero: every pixel of sink here costs several degrees at
            // the hock. Three pixels broke it to -76 degrees and read as a dog
            // sitting down. One and a half gives -53.
            sink = 0.09375,      // 1.5 / 16
        )

        // How far the model is drawn below the floating hitbox while paddling. See
        // HornedEntity.tiltSink for why this exists at all.
        //
        // Buoyancy settles the entity with the waterline at its *origin*, which is
        // the hooves -- so a part's height above the surface is just its height above
        // the hooves, less this. That is measured, not derived: with no sink at all
        // the hooves visibly dangle at the surface.
        //
        // The barrel runs 14px to 22px above the hooves. Sixteen pixels down puts the
        // waterline a shade above its underside, so the barrel is awash and the legs
        // are gone; the nose-up lean then lifts chest and neck clear and drives the
        // croup under. Nine pixels was not enough by half: it left the whole barrel
        // riding proud, which reads as a unicorn standing on the sea.
        private const val SWIM_SINK = 1.0  // 16 / 16

        /**
         * Only the three that are not already registered upstream.
         * `createLivingAttributes()` brings knockback and knockback resistance, and
         * `createMobAttributes()` adds follow range on top of it.
         *
         * The attack damage is the charge's, and it is declared here even though nothing
         * reads it yet -- the hit lands in `charge-impact`. Movement speed is the amble,
         * and the charge is deliberately not a multiple of it; see [Charge.SPEED].
         *
         * Max health is **40 -- twice a zombie's 20**. An adult unicorn that a small mob of
         * undead can drop before it works through its attack cooldowns is not the apex
         * predator the charge makes it out to be; the in-client playtest had zombies killing
         * it. Two hits' worth of headroom over the thing it hunts is the floor for that to
         * read as a fight the unicorn wins.
         */
        /**
         * The adult amble, and the charge is deliberately not a multiple of it; see [Charge.SPEED].
         *
         * **0.48, up from 0.35.** A baby zombie runs an effective ~0.345 -- the adult zombie's
         * 0.23 lifted by the +50% baby speed modifier -- so at 0.35 the unicorn was a near-tie
         * with the thing chasing it and could never shake one: the in-client playtest had a foal-
         * sized undead riding its heels indefinitely. 0.48 is a clear margin (~0.135 over the baby
         * zombie), enough to open the gap on open ground rather than merely hold it. Named so the
         * outrun arithmetic (`OutrunSpec`) can pin the margin without bootstrapping a world.
         */
        const val ADULT_MOVEMENT_SPEED = 0.48

        fun createUnicornAttributes(): DefaultAttributeContainer.Builder =
            MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, ADULT_MOVEMENT_SPEED)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
                // A horse's step height, not a zombie's. The default 0.6 makes a single
                // one-block lip register as a frontal collision: `LivingEntity.travel` cannot
                // auto-step over it, so `horizontalCollision` latches, `ChargeAttackGoal.runEnds`
                // reads that as `RunEnd.IMPACT`, and the charge dazes as if it hit a wall -- a
                // one-block step is not a wall. At 1.0 the unicorn mounts a one-block step
                // mid-charge like a real horse (vanilla horses use exactly this), the collision
                // never latches, and the run continues. A genuine 2+ block wall still exceeds
                // the step height, still latches the collision, and still dazes.
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0)
    }
}
