package org.gamenet.minecraft.prismhoof.entity

import net.minecraft.entity.EntityType
import net.minecraft.entity.data.DataTracker
import net.minecraft.entity.data.TrackedData
import net.minecraft.entity.data.TrackedDataHandlerRegistry
import net.minecraft.entity.mob.PathAwareEntity
import net.minecraft.particle.DustParticleEffect
import net.minecraft.particle.ParticleEffect
import net.minecraft.particle.ParticleTypes
import net.minecraft.util.math.Box
import net.minecraft.util.math.MathHelper
import net.minecraft.util.math.Vec3d
import net.minecraft.world.World
import org.joml.Vector3f

/**
 * A quadruped whose horn throws sparkles.
 *
 * The horn is geometry inside a `head` ModelPart, so its tip has to be re-derived
 * here from the same pivot and rotation the model uses -- there is no way to read
 * a ModelPart's world transform from the entity. That derivation is identical for
 * every horned mob and only the measurements differ, so subclasses hand up a
 * [Horn] and inherit the trigonometry.
 */
abstract class HornedEntity(
    type: EntityType<out HornedEntity>,
    world: World,
    private val horn: Horn,
    private val rearGeom: Rear,
    /**
     * How deep the model is drawn while paddling, in blocks. Purely a rendering
     * offset -- see [tiltSink].
     */
    private val swimSink: Double,
    /** How big the ring of stars is, and how high it floats. See [Daze]. */
    private val daze: Daze,
) : PathAwareEntity(type, world) {

    /**
     * The geometry of a rear, shared by the renderer, the model, and [hornTip].
     *
     * The model turns about the **hip**, not the entity origin and not the hind
     * hooves. Turning about the origin buries the hind hooves in the ground, which
     * is what the first attempt did. Turning about the hooves is worse than it
     * sounds: the hip then swings a hand's width backward, and the only hind-leg
     * pose that still reaches the planted hoof is one slanting steeply forward --
     * a horse on a collapsing stool, not a rear.
     *
     * Turning about the hip instead leaves it exactly where it was, drops it by
     * [sink], and lets the hind legs bend to reach straight down. See the hock
     * derivation in the generated `setAngles`.
     *
     * All three distances are in blocks.
     */
    data class Rear(
        /** The hip pivot, above the hooves. */
        val pivotUp: Double,
        /** The hip pivot, behind the entity's centre along its facing. */
        val pivotBack: Double,
        /** How far the hip drops at a full rear, as the hocks fold under it. */
        val sink: Double,
    )

    /** The pivot and sink, for the renderer's matrix. */
    fun rearGeometry(): Rear = rearGeom

    /**
     * The peak lean of the running pose, in radians, signed.
     *
     * The generated `setAngles` reads this rather than a constant: every joint angle
     * it writes is measured against the body's lean, and a model that carried its own
     * copy of the angle would be one edit away from folding its legs for a rear the
     * body was no longer doing.
     */
    fun rearRadians(): Float = pose.rearSpec.radians

    /**
     * The total nose-up lean, in radians, from every pose that leans.
     *
     * Rearing and swimming are the same gesture at different amplitudes, turning
     * about the same hip. Summing them here rather than letting each caller pick a
     * branch is what lets the renderer, [hornTip] and the generated `setAngles` all
     * ask one question and get one answer. [swimAmount] is already scaled by
     * `1 - rearAmount`, so this sum is a crossfade and never exceeds the rear.
     */
    fun tiltRadians(tickDelta: Float): Float =
        rearAmount(tickDelta) * rearRadians() + swimAmount(tickDelta) * SWIM_MAX_RADIANS

    /**
     * How far the model drops, in blocks, from every pose that leans.
     *
     * The two sinks mean different things. The rear's is anatomy: the hind hooves
     * stay planted and a folded leg is shorter than a straight one, so the croup
     * genuinely sits down. The swim's is a lie told to the camera.
     *
     * Buoyancy floats the *hitbox*, and the hitbox is a box: it rides the surface
     * with the entity origin -- the hooves -- near the waterline, which draws a
     * unicorn standing on top of the sea. Nothing in a pose can fix that, because
     * nothing in a pose moves the entity. So the model is drawn [swimSink] blocks
     * below where the entity actually is, until the waterline crosses the barrel
     * instead of the hooves. Collision, pathing and the shadow are all unmoved and
     * still agree with the hitbox; only the eye is deceived, which is the whole job.
     *
     * [hornTip] subtracts the same value, so the sparkles come down with the horn.
     */
    fun tiltSink(tickDelta: Float): Double =
        rearAmount(tickDelta) * rearSink() + swimAmount(tickDelta) * swimSink

    /**
     * How far the hip drops at the running pose's peak, in blocks.
     *
     * Two factors, and they mean different things. [Rear.sink] is this entity's
     * anatomy -- how far an adult's hocks fold, or a foal's. [RearSpec.sink] is how
     * much of that fold the pose asks for. A steeper pose scales the same anatomy
     * rather than naming a distance of its own, which is what keeps an adult and a
     * foal from sinking by the same number of blocks.
     */
    private fun rearSink(): Double = rearGeom.sink * pose.rearSpec.sink

    /**
     * [rearSink] in model pixels, for the generated `setAngles`.
     *
     * The model works in pixels and the entity in blocks, and the hock angle is
     * derived from the sink -- so it has to cross the unit boundary somewhere.
     * Here, once, rather than as a second constant that can drift.
     */
    fun rearSinkPixels(): Float = (rearSink() * 16.0).toFloat()

    /**
     * Where a horn tip sits, and how it sparkles.
     *
     * Model space is 16px per block with y growing downward from 24px above the
     * feet, so a model y of -m sits (24 + m) / 16 blocks above the hooves. All
     * four distances below are in blocks, already converted.
     */
    data class Horn(
        /** Head pivot, above the hooves. */
        val neckUp: Double,
        /** Head pivot, ahead of the entity's centre along its facing. */
        val neckForward: Double,
        /** Horn tip, above the head pivot. */
        val hornUp: Double,
        /** Horn tip, ahead of the head pivot. */
        val hornForward: Double,
        /** Ticks between sparkles: minTicks, plus up to jitterTicks more. */
        val minTicks: Int,
        val jitterTicks: Int,
        /** Sparkles land in the shell between these radii of the tip. */
        val inner: Double,
        val outer: Double,
        val dustScale: Float,
    )

    /**
     * The circle the daze stars orbit over a stunned head, in blocks. Read by
     * `DazeStarsRenderer`. The circle itself is invisible -- only the stars on it are drawn.
     *
     * It is measured from the **head pivot** rather than from the horn tip, and that is the
     * whole design. The tip moves: it lolls, it lifts out of the wall it just hit, and
     * during the run it is a lowered lance a block and a bit in front of the chest. Stars
     * hung off it would swing, tilt, and -- for the first ticks after an impact, which are
     * the ticks they most need to be seen -- orbit inside a stone block. The head pivot
     * only ever follows the animal's position and its body yaw.
     *
     * The orbit is horizontal in **world** axes, so it never edges out of view by pitching,
     * and each star billboards to face the camera, so none thins to a line when the player
     * looks along the plane. It is the cartoon convention, and the cartoon convention is
     * what was asked for.
     *
     * (A drawn ring band along this circle was tried and set aside -- it read as a halo,
     * not a daze. The halo lives on in `BillboardRingRenderer` for later reuse.)
     *
     * The size is per-animal because a foal's head is smaller and closer to the ground; the
     * adult's orbit on a foal reads as a hoop it is standing inside.
     */
    data class Daze(
        /** The orbit's centre, above the head pivot. Clear of the horn. */
        val ringUp: Double,
        /**
         * The orbit's centre, ahead of the head pivot along the facing.
         *
         * The pivot is the base of the neck, which sits behind the muzzle -- so an orbit
         * centred straight above it reads as floating back over the withers. This carries
         * it forward, over the head itself, where a cartoon daze belongs.
         */
        val ringForward: Double,
        /** The orbit's radius, at the depth of the daze. */
        val ringRadius: Double,
        /** Half the width of one star's billboard, so a star is twice this across. */
        val starHalfSize: Double,
    )

    /** Client-side only; counts down to the next sparkle. */
    private var sparkleCooldown = 0

    /**
     * How many ticks of the swim ramp are banked, and what it read last tick.
     *
     * Not tracked data. Both sides can see [isTouchingWater] and [isOnGround], so
     * both can run this counter from the same inputs and reach the same number;
     * sending it would be a packet per tick per unicorn to say what the client
     * already knows. [prevSwimTicks] is here because unlike [poseTicks] this counter
     * runs in both directions: it banks a tick afloat and spends one ashore, so its
     * previous value is not a fixed step away from its current one and a renderer
     * cannot recover it. [poseTicks] only ever counts up, one per tick, so
     * `poseTicks + tickDelta` is the whole interpolation.
     */
    private var swimTicks = 0
    private var prevSwimTicks = 0

    /** Server-side only; ticks left before this entity may pair again. */
    internal var pairCooldown = 0

    /**
     * Which attacks this entity may throw. Overridden per animal; see [AttackProfile].
     *
     * A property rather than a type check. Nothing in the attack code may ask whether it
     * is standing in a unicorn or a foal -- it asks what the profile permits, and the
     * foal answers differently.
     */
    open val attackProfile: AttackProfile get() = AttackProfile.NONE

    /**
     * Server-side only; ticks left on each attack's own cooldown, and on the global
     * lockout that separates any attack from the next.
     *
     * Indexed by [Attack.ordinal] rather than kept in an EnumMap: three ints per unicorn,
     * decremented every tick, and the array is the whole allocation. Per unicorn, never
     * shared by the herd.
     */
    private val attackCooldowns = IntArray(Attack.entries.size)
    internal var attackLockout = 0

    internal fun attackCooldown(attack: Attack): Int = attackCooldowns[attack.ordinal]

    internal fun setAttackCooldown(attack: Attack, ticks: Int) {
        attackCooldowns[attack.ordinal] = ticks
    }

    /**
     * The partner's entity id while a rainbow is running, or -1.
     *
     * All three are tracked rather than plain fields because the client needs each
     * one: the partner to find the arc's far anchor, the pose to know which lean to
     * draw, and the counter to say how far through that lean the body is. The server
     * owns them; nothing writes them client-side.
     */
    internal var partnerId: Int
        get() = dataTracker.get(PARTNER_ID)
        set(value) = dataTracker.set(PARTNER_ID, value)

    /** What the whole body is doing. Travels as an ordinal; see [Pose]. */
    internal var pose: Pose
        get() = Pose.fromOrdinal(dataTracker.get(POSE))
        set(value) = dataTracker.set(POSE, value.ordinal)

    /**
     * Ticks elapsed since the running pose began, counting **up** from zero.
     *
     * Up rather than down because each pose owns its own duration, so a countdown
     * would have to be seeded from whichever pose is starting and every reader would
     * then have to know that duration anyway to say how far along it was.
     */
    internal var poseTicks: Int
        get() = dataTracker.get(POSE_TICKS)
        set(value) = dataTracker.set(POSE_TICKS, value)

    /**
     * Did the running charge end by hitting something solid, head-on?
     *
     * Decides which of the two recoveries is drawn: a woozy head shake if it did, the skid
     * if the run merely ran out. Tracked, because the server decides it in
     * [ChargeAttackGoal] and the client draws it.
     *
     * Only frontal collision counts. A stalled run -- a fence corner, a mob that would not
     * push -- did not hit a wall, and a unicorn that shook its head at a chicken would be
     * telling the player something false about what stopped it.
     *
     * Meaningless outside [Pose.CHARGE], and every reader below already gates on the pose
     * through `chargeElapsed`. [ChargeAttackGoal.start] clears it.
     */
    internal var chargeBounced: Boolean
        get() = dataTracker.get(CHARGE_BOUNCED)
        set(value) = dataTracker.set(CHARGE_BOUNCED, value)

    /**
     * True from the first tick of a pose, when [poseTicks] is still zero. Any test of
     * the counter would miss that tick, which is the one the pose is entered on.
     */
    val isPosing: Boolean get() = pose != Pose.NONE

    /**
     * Specifically a rainbow, and not merely posing.
     *
     * The rainbow's own machinery -- the arc, the motes, the pairing's tick and
     * teardown -- must ask this. [isPosing] answers yes for a charge as well, and a
     * charging unicorn has no partner to anchor an arc to.
     */
    val isRainbow: Boolean get() = pose == Pose.RAINBOW

    /** The other end of the arc, on whichever side is asking. Null once it unloads. */
    fun partner(): HornedEntity? {
        val id = partnerId
        if (id < 0) return null
        return world.getEntityById(id) as? HornedEntity
    }

    override fun initDataTracker(builder: DataTracker.Builder) {
        super.initDataTracker(builder)
        builder.add(PARTNER_ID, -1)
        builder.add(POSE, Pose.NONE.ordinal)
        builder.add(POSE_TICKS, 0)
        builder.add(CHARGE_BOUNCED, false)
    }

    override fun tick() {
        super.tick()
        tickSwim()
        if (world.isClient) {
            spawnHornSparkles()
            spawnRainbowMotes()
        } else {
            tickAttackTimers()
            RainbowPairing.serverTick(this)
        }
    }

    /**
     * Run every attack cooldown down, whatever the body is doing.
     *
     * Not gated on [isPosing]. An attack's cooldown starts when its pose starts, so most
     * of a charge's 80 ticks are spent inside the 65-tick charge itself; a cooldown that
     * paused for the pose would double every one of them.
     */
    private fun tickAttackTimers() {
        if (attackLockout > 0) attackLockout--
        for (i in attackCooldowns.indices) {
            if (attackCooldowns[i] > 0) attackCooldowns[i]--
        }
    }

    /**
     * Dust motes scattered along the arc as it dissolves.
     *
     * They spawn only during the fade-out, gated on [fadeAmount] and not on
     * [rearAmount]. That is the whole point: `rearAmount` is symmetric, so gating on
     * it lights the motes on the way up as well as on the way down, and the arc
     * sparkles across its entire ten seconds instead of only as it goes.
     *
     * Only the lower-id end of the pair spawns them. Both entities know about the
     * pair and both tick, so letting each spawn would double the density.
     *
     * Density scales with the span. A fixed count would leave a 24-block arc looking
     * like a dotted line and an 8-block one like a solid bar.
     *
     * The motes outlast the ribbon by design, and not by anything done here:
     * DustParticleEffect takes only a colour and a scale, so a mote's ~1 second life
     * is the particle engine's and cannot be set at the spawn site. Spawn *count* is
     * the only dial; the tail past the ribbon follows for free.
     */
    private fun spawnRainbowMotes() {
        if (!isRainbow) return
        val partner = partner() ?: return
        if (id > partner.id) return

        val fade = fadeAmount(1.0f)
        if (fade < 0.05f) return

        val a = hornTip(1.0f)
        val b = partner.hornTip(1.0f)
        val count = MathHelper.ceil(a.distanceTo(b) / BLOCKS_PER_MOTE * fade)

        repeat(count) {
            val t = random.nextDouble()
            val p = RainbowArc.point(a, b, t)
            val jitter = MOTE_JITTER
            world.addParticle(
                DustParticleEffect(RainbowArc.color(t), MOTE_SCALE),
                p.x + (random.nextDouble() * 2.0 - 1.0) * jitter,
                p.y + (random.nextDouble() * 2.0 - 1.0) * jitter,
                p.z + (random.nextDouble() * 2.0 - 1.0) * jitter,
                0.0, 0.0, 0.0,
            )
        }
    }

    /**
     * How far into the rear this entity is, 0 to 1, eased at both ends.
     *
     * Read by the renderer to swing the model, by the generated `setAngles` to tuck
     * the front legs, and by [hornTip] to carry the horn along with them. Those three
     * must agree or the arc will anchor somewhere the horn is not.
     */
    fun rearAmount(tickDelta: Float): Float = pose.rearSpec.amount(poseTicks + tickDelta)

    /**
     * Ticks elapsed into a running charge, or a negative number if none is running.
     *
     * The one value the charge's whole animation hangs off. [Charge]'s curves all read
     * it, and all of them treat a negative as "no charge", so the generated `setAngles`
     * and [hornTip] can each ask once and branch once.
     *
     * A charge does not lean the body about the hip, so it has no [RearSpec] and cannot
     * be read through [rearAmount]. Its gait, its head drop and its skid are pitches on
     * individual joints, and the whole model stays upright throughout.
     */
    fun chargeElapsed(tickDelta: Float): Float =
        if (pose == Pose.CHARGE) poseTicks + tickDelta else -1.0f

    /**
     * Bank a tick of the swim ramp, or spend one.
     *
     * Runs after `super.tick()`, which is where `travel` settles this tick's
     * buoyancy and ground contact -- reading either before that would answer for
     * last tick.
     *
     * The test itself is [isAfloat], which subclasses sharpen.
     */
    private fun tickSwim() {
        prevSwimTicks = swimTicks
        swimTicks = MathHelper.clamp(swimTicks + if (isAfloat()) 1 else -1, 0, SWIM_RAMP_TICKS)
    }

    /**
     * Is this entity out of its depth, so that paddling is the honest pose?
     *
     * "Touching water" alone is the wrong test: it is true of a unicorn standing in
     * a puddle, which should walk. Off the ground narrows it, but does not settle it,
     * because [SwimGoal] makes the mob jump whenever it touches water at all -- a bob
     * off the bottom of a one-block pool reads exactly like floating, and the ramp is
     * long enough to hold the pose right through the bob. Anything taller than the
     * water it stands in must therefore add a depth test; see [UnicornEntity].
     *
     * For a foal, one block *is* out of its depth, so the base test is the whole test.
     *
     * Public, because [ChargeAttackGoal] ends a run on it. "Out of its depth" is exactly
     * the condition under which a gallop stops being a gallop, and the goal must ask the
     * same question the pose does rather than invent a second, shallower one.
     */
    open fun isAfloat(): Boolean = isTouchingWater && !isOnGround

    /**
     * How far into the paddle this entity is, 0 to 1, eased at both ends.
     *
     * Scaled down by [rearAmount], and that factor is the whole reason the two poses
     * can be summed rather than switched between. Both lean about the same hip, so a
     * unicorn that starts a rainbow while afloat would otherwise tip by the sum of
     * both angles for as long as the two ramps overlap. Yielding to the rear here
     * means every consumer can write `rear * A + swim * B` and get a crossfade.
     */
    fun swimAmount(tickDelta: Float): Float {
        val ticks = MathHelper.lerp(tickDelta, prevSwimTicks.toFloat(), swimTicks.toFloat())
        if (ticks <= 0.0f) return 0.0f
        val ramp = MathHelper.clamp(ticks / SWIM_RAMP_TICKS.toFloat(), 0.0f, 1.0f)
        val eased = ramp * ramp * (3.0f - 2.0f * ramp)
        return eased * (1.0f - rearAmount(tickDelta))
    }

    /**
     * How far into the *fade-out* this entity is: 0 until the arc begins to go, 1 as
     * it finishes going.
     *
     * The sibling of [rearAmount], and deliberately not derived from it. `rearAmount`
     * reads the same value twice -- once climbing, once settling -- and cannot tell
     * rise from fall. Anything that must happen only at the end measures itself
     * against the running pose's duration, as [RearSpec.fade] does.
     */
    fun fadeAmount(tickDelta: Float): Float = pose.rearSpec.fade(poseTicks + tickDelta)

    /**
     * Extra head pitch while leaning: nose lifted, and -- rearing only -- a slow nod.
     *
     * Lives here rather than in the generated `setAngles` because the horn hangs
     * off the head, so [hornTip] has to add exactly the same angle. Two copies of
     * a cosine would drift the instant either was tuned, and the arc would anchor
     * off the tip. [animationProgress] is `age + tickDelta`, which is what
     * `setAngles` is handed; [rear] and [swim] are [rearAmount] and [swimAmount] at
     * the same instant.
     *
     * The swimming lift carries no nod. The body's own tilt already raises the
     * muzzle; this only adds enough to keep the nostrils out of the water, and a
     * unicorn breathing at the surface has better reason than most to hold its head
     * still.
     *
     * The charge pulls the other way, and hard: [CHARGE_HEAD_DROP] is what brings the
     * horn down off its 2.4-block perch to run level at about a player's chest. It is a
     * lowered lance, and it belongs here rather than in the model for the same reason
     * the lifts do -- [hornTip] adds the identical angle, and two copies would drift.
     *
     * [chargeTicks] is [chargeElapsed]; negative means no charge, and the drop is zero.
     *
     * Negative is nose-up: pitch grows downward, as the entity's own does.
     */
    fun poseNod(animationProgress: Float, rear: Float, swim: Float, chargeTicks: Float): Float {
        val drop = Charge.headDrop(chargeTicks, chargeBounced) * CHARGE_HEAD_DROP +
            woozyPitch(chargeTicks)
        if (rear <= 0.0f && swim <= 0.0f) return drop
        val nod = MathHelper.cos(animationProgress * NOD_RATE) * NOD_AMPLITUDE
        return rear * (REAR_HEAD_LIFT + nod) + swim * SWIM_HEAD_LIFT + drop
    }

    /**
     * Radians of head **yaw** owed to the running pose: the woozy loll, and nothing else.
     *
     * The sibling of [poseNod], and it exists for the same reason. `setAngles` adds this to
     * `head.yaw` and [hornTip] adds it to the head's yaw when it reconstructs the tip. Two
     * copies of the curve would drift the instant either was tuned, and the sparkles -- and
     * in the `charge-impact` phase the hit volume -- would leave the horn.
     *
     * Zero unless a charge is running and that charge ended against something solid.
     * [Charge.lollYaw] enforces the window.
     */
    fun poseTurn(chargeTicks: Float): Float =
        if (chargeBounced) Charge.lollYaw(chargeTicks) * WOOZY_LOLL_YAW else 0.0f

    /**
     * The pitch half of the loll, plus the lift it circles around.
     *
     * Two terms and they say different things. [Charge.lollPitch] is the circle: paired
     * with the yaw in [poseTurn] it sweeps the horn tip around a ring, and it is signed
     * negative here so the ring goes up over the nose rather than down through the chest.
     * The lift is the nose coming out of the wall and staying out -- negative, nose-up --
     * without which the ring is traced inside the block the unicorn just hit and no player
     * ever sees it. [Charge.headDrop] does the fast part of that; this holds it.
     *
     * Both ride [Charge.woozyAmount] and are therefore zero on the recovery's first tick.
     * Nothing here snaps.
     */
    private fun woozyPitch(chargeTicks: Float): Float {
        if (!chargeBounced) return 0.0f
        return Charge.lollPitch(chargeTicks) * WOOZY_LOLL_PITCH +
            Charge.woozyAmount(chargeTicks) * WOOZY_HEAD_LIFT
    }

    /**
     * How far the barrel has settled toward the ground during a woozy recovery, in blocks.
     *
     * Zero unless a charge is running and it ended against a wall. The sag is what makes a
     * daze read as a daze rather than as a stumble: the forelegs buckle (the models' own
     * `WOOZY_KNEE`) and the animal comes *down*.
     *
     * The distance lives here rather than in either model because [hornTip] must subtract
     * exactly what `setAngles` adds. A sink the model knew and the tip reconstruction did
     * not would lower the drawn horn and leave the ring of sparkles hanging where the horn
     * used to be -- and the sparkles are the tell-tale for the hit volume that arrives in
     * `charge-impact`.
     */
    fun woozySink(chargeTicks: Float): Double {
        if (!chargeBounced) return 0.0
        return Charge.woozyAmount(chargeTicks).toDouble() * WOOZY_SINK_BLOCKS
    }

    /**
     * [woozySink] in model pixels, for the generated `setAngles`.
     *
     * The model works in pixels and the entity in blocks, so the conversion happens here,
     * once -- as [rearSinkPixels] does, and for the same reason.
     */
    fun woozySinkPixels(chargeTicks: Float): Float = (woozySink(chargeTicks) * 16.0).toFloat()

    /**
     * How present the ring of stars is, 0 to 1: the daze's own envelope, and nothing else.
     *
     * Zero unless a charge is running and it ended against a wall, so `DazeStarsRenderer`
     * can test this one number and skip every entity in the world that is not seeing stars.
     * It rises and falls with [Charge.woozyAmount], which means the ring fades in over two
     * ticks and out over twelve rather than popping.
     */
    fun dazeAmount(tickDelta: Float): Float {
        if (!chargeBounced) return 0.0f
        return Charge.woozyAmount(chargeElapsed(tickDelta))
    }

    /**
     * The centre of the star orbit, in world space: up and forward from the head pivot.
     *
     * Not from the horn tip, and not carrying the head's aim. Forward is the body's facing,
     * the same `(-sin, 0, cos)` [headPivot] steps the neck along. See [Daze].
     *
     * Rearing and swimming would move this, and neither is applied. Nothing is missing: a
     * charge sets no [RearSpec] and a run that ends in water ends the charge outright, so
     * [dazeAmount] is zero for every tick either of those poses could be running. If a
     * later pose ever lets a leaning unicorn see stars, this has to swing about the hip
     * the way [hornTip] does.
     */
    fun dazeRingCentre(tickDelta: Float): Vec3d {
        val bodyRad = bodyRadians(tickDelta)
        return headPivot(tickDelta).add(
            -MathHelper.sin(bodyRad).toDouble() * daze.ringForward,
            daze.ringUp,
            MathHelper.cos(bodyRad).toDouble() * daze.ringForward,
        )
    }

    /**
     * The ring's radius, swelling from most of its size to all of it as the daze deepens.
     *
     * Never from zero. A ring that grows out of a point reads as an explosion at the
     * moment of impact, which is the one thing already well drawn -- by the impact itself.
     */
    fun dazeRingRadius(tickDelta: Float): Double =
        daze.ringRadius * (RING_MIN_SCALE + (1.0 - RING_MIN_SCALE) * dazeAmount(tickDelta))

    /** Half a star's width, in blocks. */
    fun dazeStarHalfSize(): Double = daze.starHalfSize

    /** Where the stars have got to around the ring, in radians. See [Charge.starSpin]. */
    fun dazeSpin(tickDelta: Float): Float = Charge.starSpin(chargeElapsed(tickDelta))

    /** The body's facing, in radians, interpolated. */
    private fun bodyRadians(tickDelta: Float): Float =
        MathHelper.lerpAngleDegrees(tickDelta, prevBodyYaw, bodyYaw) *
            MathHelper.RADIANS_PER_DEGREE

    /**
     * Where the head's own pivot -- the base of the neck's joint, not the horn -- sits in
     * world space.
     *
     * It hangs off the body, so it swings with `bodyYaw` and carries none of the head's
     * own aim; and while the unicorn sags out of an impact it comes down with the barrel,
     * which `setAngles` draws by adding the identical [woozySinkPixels] to `body.pivotY`.
     *
     * [hornTip] builds on this and then adds the head's aim. `DazeStarsRenderer` uses it
     * bare, which is exactly why the ring of stars is steady while the horn wanders.
     *
     * Carries no rearing or swimming tilt -- see [hornTip], which applies that afterwards.
     */
    fun headPivot(tickDelta: Float): Vec3d {
        val bodyRad = bodyRadians(tickDelta)
        return Vec3d(
            MathHelper.lerp(tickDelta.toDouble(), prevX, x) -
                MathHelper.sin(bodyRad) * horn.neckForward,
            MathHelper.lerp(tickDelta.toDouble(), prevY, y) +
                horn.neckUp - woozySink(chargeElapsed(tickDelta)),
            MathHelper.lerp(tickDelta.toDouble(), prevZ, z) +
                MathHelper.cos(bodyRad) * horn.neckForward,
        )
    }

    /**
     * Where this entity's horn tip sits in world space.
     *
     * [tickDelta] interpolates position and rotation between the previous tick and
     * this one. Pass 1.0 on a tick boundary, where it collapses to the current
     * values; anything drawn every frame has to interpolate or it will stutter
     * against the smoothly-rendered entity it is supposed to be attached to.
     */
    fun hornTip(tickDelta: Float): Vec3d {
        val chargeTicks = chargeElapsed(tickDelta)
        val bodyRad = bodyRadians(tickDelta)

        // The horn hangs off the head, which look-tracking aims with headYaw/pitch.
        // Pitching down by p carries the tip forward and lowers it. While rearing or
        // swimming the head lifts too, and `setAngles` adds the identical poseNod to
        // head.pitch -- if these two disagree the tip drifts off the horn.
        val rear = rearAmount(tickDelta)
        val swim = swimAmount(tickDelta)
        // The woozy loll is a yaw the head carries on top of its aim, and `setAngles` adds
        // the identical poseTurn to head.yaw. Leave it out here and the sparkles swing off
        // the horn for the thirty-four ticks it matters most that they do not -- these are
        // the ticks in which the sparkles *are* the animation.
        val headRad = MathHelper.lerpAngleDegrees(tickDelta, prevHeadYaw, headYaw) *
            MathHelper.RADIANS_PER_DEGREE + poseTurn(chargeTicks)
        val pitchRad = MathHelper.lerpAngleDegrees(tickDelta, prevPitch, pitch) *
            MathHelper.RADIANS_PER_DEGREE +
            poseNod(age + tickDelta, rear, swim, chargeTicks)

        // All the trig stays here, on `MathHelper`, so the tip lands exactly where it
        // always has; [PartPlacement.place] does only the arithmetic. Rearing (and
        // swimming, more gently) turns the whole model about the hip and then drops it by
        // `sink`, carrying the horn along -- the same swing the renderer does with a matrix
        // it never shares. The lateral axis makes a positive rotation drop the nose, so
        // `place` is fed cos/sin of `-tilt` to rear.
        val tilt = tiltRadians(tickDelta)
        val p = PartPlacement.place(
            originX = MathHelper.lerp(tickDelta.toDouble(), prevX, x),
            originY = MathHelper.lerp(tickDelta.toDouble(), prevY, y),
            originZ = MathHelper.lerp(tickDelta.toDouble(), prevZ, z),
            bodySin = MathHelper.sin(bodyRad).toDouble(),
            bodyCos = MathHelper.cos(bodyRad).toDouble(),
            pivotUp = horn.neckUp,
            pivotForward = horn.neckForward,
            pivotSink = woozySink(chargeTicks),
            headSin = MathHelper.sin(headRad).toDouble(),
            headCos = MathHelper.cos(headRad).toDouble(),
            pitchSin = MathHelper.sin(pitchRad).toDouble(),
            pitchCos = MathHelper.cos(pitchRad).toDouble(),
            offsetUp = horn.hornUp,
            offsetForward = horn.hornForward,
            hipUp = rearGeom.pivotUp,
            hipBack = rearGeom.pivotBack,
            tilt = tilt.toDouble(),
            tiltCos = MathHelper.cos(-tilt).toDouble(),
            tiltSin = MathHelper.sin(-tilt).toDouble(),
            sink = tiltSink(tickDelta),
        )
        return Vec3d(p.x, p.y, p.z)
    }

    /**
     * The charge's horn hit box in world space: a cube centred on [hornTip], widened by
     * [Charge.HORN_BOX_MARGIN] on every face.
     *
     * This is **the** box -- `charge-impact` damages against it and the debug overlay draws
     * it, both by calling this method, so a visible mismatch between the drawn box and where
     * damage lands is a bug in one place rather than two. All the pivot-and-tilt trig lives
     * in [hornTip]/[PartPlacement]; this only inflates a point, so there is no second copy
     * of it. The width satisfies Charge's anti-tunneling invariant -- see
     * [Charge.HORN_BOX_MARGIN].
     */
    fun hornBox(tickDelta: Float): Box = chargeHornBox(hornTip(tickDelta))

    /**
     * A sparkle, every [Horn.minTicks] to `minTicks + jitterTicks` ticks -- and several
     * times faster while a charge winds up, which is half of what makes the windup read
     * as a threat rather than as a stumble. Somewhat faster through a woozy recovery too,
     * where a horn still discharging says the animal is rattled.
     *
     * Decoration in both cases. An earlier version thickened this stream fivefold through
     * the daze and asked it to *draw* the ring of stars, tracing the horn tip's loll; it
     * drew a smear. See [Charge.sparkleIntervalScale] and `DazeStarsRenderer`.
     *
     * The scale is on the *interval*, so a foal's sparse horn and an adult's busy one
     * thicken by the same factor rather than to the same density. `ceil` keeps it from
     * ever reaching zero and firing a sparkle every tick.
     */
    private fun spawnHornSparkles() {
        if (--sparkleCooldown > 0) return
        val interval = horn.minTicks + random.nextInt(horn.jitterTicks)
        sparkleCooldown = MathHelper.ceil(
            interval * Charge.sparkleIntervalScale(chargeElapsed(1.0f), chargeBounced),
        )

        val tip = hornTip(1.0f)
        val offset = randomShellOffset()
        world.addParticle(
            randomSparkle(),
            tip.x + offset.x, tip.y + offset.y, tip.z + offset.z,
            drift(), random.nextDouble() * 0.02, drift(),
        )
    }

    /**
     * A random point in the shell between [Horn.inner] and [Horn.outer] of the tip.
     * The inner bound is what keeps the sparkles reading as *near* the horn rather
     * than emitted from it -- a plain cube of jitter would put a good share of them
     * at zero offset, buried inside the horn geometry.
     */
    private fun randomShellOffset(): Vec3d {
        // Normalised gaussians are uniform over the sphere; any other direction
        // sampling I could write here would bunch up at the poles or the corners.
        var dir = Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())
        if (dir.lengthSquared() < 1.0e-6) dir = Vec3d(0.0, 1.0, 0.0)
        val radius = horn.inner + random.nextDouble() * (horn.outer - horn.inner)
        return dir.normalize().multiply(radius)
    }

    private fun drift(): Double = (random.nextDouble() * 2.0 - 1.0) * 0.02

    /**
     * Mostly a saturated dust mote of a random hue -- a unicorn should throw the
     * whole rainbow, not just white. Every so often a plain END_ROD lands among
     * them as a bright glint; unlike dust it is emissive and drifts on its own.
     */
    private fun randomSparkle(): ParticleEffect {
        if (random.nextInt(5) == 0) return ParticleTypes.END_ROD

        val rgb = MathHelper.hsvToRgb(random.nextFloat(), 0.7f, 1.0f)
        val color = Vector3f(
            (rgb shr 16 and 0xFF) / 255.0f,
            (rgb shr 8 and 0xFF) / 255.0f,
            (rgb and 0xFF) / 255.0f,
        )
        return DustParticleEffect(color, horn.dustScale)
    }

    companion object {
        /**
         * The paddle. Shallower than the rear, and its own constant because the two
         * are tuned against different things: the rear against how a horse looks
         * standing on its hind legs, the paddle against how the waterline crosses
         * the barrel.
         *
         * It works with [tiltSink] rather than instead of it. The sink brings the
         * water up to the spine; the lean then carries chest and neck back out of it
         * and pushes the croup under. Neither alone reads as swimming -- lean without
         * sink is a unicorn rearing on the surface of the sea, which is what the
         * first attempt drew.
         *
         * The ramp is far shorter than any pose's. A rear is a decision and
         * should look like one; entering water is not, and a second of easing into
         * the pose would leave the unicorn walking on the seabed halfway across a
         * river. It also has to be long enough to absorb the tick or two of ground
         * contact a bob in shallow water produces -- see `tickSwim`.
         */
        const val SWIM_MAX_RADIANS = 0.41887903f  // 24 degrees
        const val SWIM_RAMP_TICKS = 6

        /**
         * The head while reared: nose lifted, plus a nod slow enough to read as
         * breathing rather than as a tic. And while swimming: lifted only, enough to
         * clear the waterline on top of what the body's own tilt already gives.
         * See [poseNod]; `setAngles` and [hornTip] both go through it, so these live
         * here and not in the models.
         */
        private const val REAR_HEAD_LIFT = -0.20f
        private const val SWIM_HEAD_LIFT = -0.12f
        private const val NOD_RATE = 0.09f
        private const val NOD_AMPLITUDE = 0.06f

        /**
         * The charging head, dropped so the horn runs level rather than skyward.
         *
         * Fifty-one degrees, and it is measured, not guessed. The adult's tip sits 17px
         * above and 11.5px ahead of the withers, which is 2.375 blocks up -- over a
         * player's head. Pitching the head by this brings it to 1.37 blocks and carries
         * it 1.2 blocks out in front of the chest: a lance at the height of the thing it
         * is aimed at. Positive is nose-down.
         */
        private const val CHARGE_HEAD_DROP = 0.9f

        /**
         * The woozy recovery: the radius of the circle the head lolls around, and how far
         * the head is held up while it does.
         *
         * The first two are the two axes of one ellipse; the pitch is negative so the
         * muzzle circles up over the nose rather than down through the chest.
         *
         * Wider than they were, and the widening is the point. These angles used to be
         * held down by a second job: the horn tip swept this ellipse, and the sparkles it
         * shed were supposed to draw the ring of stars, so the ellipse had to be a
         * *circle* -- equal axes -- or the ring came out an oval. `DazeStarsRenderer` draws
         * the ring now, and the loll is free to be shaped like a head instead of like a
         * circle. A horse sways further side to side than it nods, so the yaw is the
         * longer axis.
         *
         * Yaw and pitch only. Roll is the natural way to draw a dazed head and it is
         * forbidden here, because [hornTip] reconstructs the tip from yaw and pitch alone
         * -- a roll would move the horn somewhere the sparkles, and later the hit volume,
         * would not follow.
         */
        private const val WOOZY_LOLL_YAW = 0.70f    // 40 degrees each way, first circle
        private const val WOOZY_LOLL_PITCH = -0.52f // 30 degrees nose-up at the ring's top
        private const val WOOZY_HEAD_LIFT = -0.30f  // and held up, clear of the wall

        /** How much of its radius the ring of stars has already reached as it fades in. */
        private const val RING_MIN_SCALE = 0.72

        /**
         * How far the barrel settles toward the ground at the depth of the daze, in blocks.
         *
         * One distance for the adult and the foal alike, unlike the rear's sink -- that one
         * is anatomy (how far a hock folds) and this one is a buckle. A foal is smaller, so
         * the same drop reads as slightly more of a collapse on it, which is right.
         *
         * The hooves do not move, so a deep sink pulls the legs off the ground -- but the
         * forelegs buckle by 60 degrees (`WOOZY_KNEE`), which lowers the withers by more
         * than this on its own. The sink is what makes the barrel follow them down instead
         * of hanging in the air above bent legs.
         */
        private const val WOOZY_SINK_BLOCKS = 0.17

        /** One mote per this many blocks of arc, per tick. Tuned by eye. */
        private const val BLOCKS_PER_MOTE = 4.0
        private const val MOTE_JITTER = 0.12
        private const val MOTE_SCALE = 1.1f

        // Registered against HornedEntity, not the concrete subclasses: the tracker
        // walks the class hierarchy, so one registration serves every horned mob and
        // a mixed adult/foal pair reads the same ids on both ends.
        private val PARTNER_ID: TrackedData<Int> =
            DataTracker.registerData(HornedEntity::class.java, TrackedDataHandlerRegistry.INTEGER)
        private val POSE: TrackedData<Int> =
            DataTracker.registerData(HornedEntity::class.java, TrackedDataHandlerRegistry.INTEGER)
        private val POSE_TICKS: TrackedData<Int> =
            DataTracker.registerData(HornedEntity::class.java, TrackedDataHandlerRegistry.INTEGER)
        private val CHARGE_BOUNCED: TrackedData<Boolean> =
            DataTracker.registerData(HornedEntity::class.java, TrackedDataHandlerRegistry.BOOLEAN)
    }
}

/**
 * The horn hit box around a given tip: a cube centred on [tip], widened by
 * [Charge.HORN_BOX_MARGIN] on every face.
 *
 * A top-level function on purpose, not a companion member: it reaches only [Box] and the
 * pure [Charge.HORN_BOX_MARGIN]/[Charge.HORN_BOX_DOWN_EXTENT] constants, so a spec can build
 * the box from a synthetic [Vec3d] without booting a live [HornedEntity] (whose companion
 * registers `DataTracker` ids). [HornedEntity.hornBox] passes it [HornedEntity.hornTip];
 * `HornedEntitySpec` calls it directly. `Box.expand` only grows the box, so the margin can
 * never narrow it.
 *
 * The symmetric [Charge.HORN_BOX_MARGIN] expand is the horizontal box the anti-tunneling
 * invariant reasons about; the downward reach is a **separate, Y-only** [Box.stretch] applied
 * after it, so it lowers the floor to catch short mobs (chicken, spider) without touching the
 * horizontal width or the ceiling. See [Charge.HORN_BOX_DOWN_EXTENT].
 */
fun chargeHornBox(tip: Vec3d): Box =
    Box(tip.x, tip.y, tip.z, tip.x, tip.y, tip.z)
        .expand(Charge.HORN_BOX_MARGIN)
        .stretch(0.0, -Charge.HORN_BOX_DOWN_EXTENT, 0.0)
