package dev.linus.entity;

import dev.linus.config.LinusConfig;
import dev.linus.registry.LinusRegistry;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.control.LookControl;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import java.util.UUID;

/** A deliberately quiet state machine; all authoritative decisions run on the server. */
public class LinusEntity extends PathAwareEntity {
    public enum Mood { OBSERVE, FOLLOW, RETREAT, CHASE, IMITATE, LEAVE }
    private Mood mood = Mood.OBSERVE;
    private UUID watchedPlayer;
    private int moodTicks, moodDuration, stillTicks, noSightTicks, stepClock, lookedAwayTicks;
    private boolean wasLookedAt;
    private double lastX, lastZ;

    public LinusEntity(EntityType<? extends PathAwareEntity> type, World world) { super(type, world); this.experiencePoints = 0; }
    public static LinusEntity create(World world) { return LinusRegistry.LINUS.create(world); }
    @Override protected void initGoals() { }
    @Override public boolean cannotDespawn() { return true; }
    @Override public boolean isPersistent() { return true; }
    @Override protected void initDataTracker() { super.initDataTracker(); }
    public Mood getMood() { return mood; }
    public void setMood(Mood m, PlayerEntity player, int duration) {
        mood = m; watchedPlayer = player == null ? null : player.getUuid(); moodTicks = 0; moodDuration = duration;
        noSightTicks = 0; stillTicks = 0; lookedAwayTicks = 0;
    }
    @Override public void tick() {
        super.tick();
        if (getWorld().isClient || !(getWorld() instanceof ServerWorld sw)) return;
        moodTicks++;
        PlayerEntity player = watchedPlayer == null ? null : sw.getPlayerByUuid(watchedPlayer);
        if (player == null || player.isSpectator() || player.isCreative() || !player.isAlive()) { beginLeaving(); player = null; }
        if (player != null) {
            double dist = distanceTo(player);
            boolean seen = player.canSee(this);
            boolean gaze = seen && isLookedAtBy(player);
            if (seen) noSightTicks = 0; else noSightTicks++;
            if (gaze) { lookedAwayTicks = 0; wasLookedAt = true; }
            else if (seen && wasLookedAt) lookedAwayTicks++;
            else if (!seen) { lookedAwayTicks = 0; wasLookedAt = false; }
            switch (mood) {
                case OBSERVE -> {
                    getNavigation().stop(); getLookControl().lookAt(player, 8, 8);
                    if (dist < 9) setMood(Mood.RETREAT, player, 100 + random.nextInt(120));
                    else if (!gaze && wasLookedAt && moodTicks > 80 && lookedAwayTicks > 8 && random.nextFloat() < .035f) beginLeaving();
                    else if (moodTicks > 160 && random.nextFloat() < .006f) setMood(Mood.FOLLOW, player, 300 + random.nextInt(500));
                    else if (moodTicks > moodDuration) beginLeaving();
                }
                case FOLLOW -> {
                    getLookControl().lookAt(player, 10, 10);
                    if (dist < 5) getNavigation().stop();
                    else if (moodTicks % 35 == 0) {
                        Vec3d toward = player.getPos().subtract(getPos()).normalize();
                        getNavigation().startMovingTo(player.getX() - toward.x * 4, player.getY(), player.getZ() - toward.z * 4, .72);
                    }
                    if (dist > 38 || moodTicks > moodDuration || (seen && dist < 8 && random.nextFloat() < .004f)) beginLeaving();
                }
                case RETREAT -> {
                    if (moodTicks < 4) retreatFrom(player);
                    if (dist > 24 || moodTicks > Math.min(moodDuration, 180)) beginLeaving();
                }
                case CHASE -> {
                    if (dist > 42 || noSightTicks > 180 || moodTicks > Math.min(moodDuration, 520)) { setMood(Mood.OBSERVE, player, 120); getNavigation().stop(); }
                    else {
                        getLookControl().lookAt(player, 30, 30);
                        if (moodTicks % 12 == 0) getNavigation().startMovingTo(player, 1.23 + LinusConfig.get().aggression * .22);
                        if (dist < 1.65 && moodTicks > 40) {
                            // Threat without a mandatory kill: infrequent damage, never a boss fight.
                            if (random.nextFloat() < .20f) player.damage(sw.getDamageSources().mobAttack(this), 2.0f);
                            beginLeaving();
                        }
                    }
                }
                case IMITATE -> {
                    getLookControl().lookAt(player, 8, 8);
                    if (moodTicks % 50 == 0) {
                        Vec3d delta = player.getPos().subtract(getPos());
                        if (delta.length() > 3) getNavigation().startMovingTo(player.getX() - delta.normalize().x * 2.7, player.getY(), player.getZ() - delta.normalize().z * 2.7, .65);
                        else getNavigation().stop();
                    }
                    if (moodTicks > moodDuration) beginLeaving();
                }
                case LEAVE -> { if (moodTicks % 15 == 0) retreatFrom(player); if (moodTicks > 90) discard(); }
            }
        } else if (mood == Mood.LEAVE && moodTicks > 90) discard();

        if (getNavigation().isIdle() && mood != Mood.CHASE && mood != Mood.OBSERVE) stillTicks++;
        else stillTicks = 0;
        // Rare, irregular human-like pause. Never a metronomic animation.
        if (stillTicks > 65 && random.nextInt(120) == 0) getNavigation().stop();
        double moved = Math.abs(getX() - lastX) + Math.abs(getZ() - lastZ);
        if (moved > .06 && ++stepClock > 13 + random.nextInt(8)) {
            sw.playSound(null, getBlockPos(), LinusRegistry.STEP, getSoundCategory(), .22f * (float)LinusConfig.get().soundIntensity, .72f + random.nextFloat() * .25f);
            stepClock = 0;
        }
        lastX = getX(); lastZ = getZ();
        if (getY() < sw.getBottomY() - 8) discard();
    }
    private boolean isLookedAtBy(PlayerEntity player) {
        Vec3d toThis = getPos().subtract(player.getCameraPosVec(1.0f)).normalize();
        return player.getRotationVec(1.0f).dotProduct(toThis) > .975;
    }
    private void retreatFrom(PlayerEntity p) {
        Vec3d away = getPos().subtract(p.getPos()).normalize();
        BlockPos target = getBlockPos().add((int)(away.x * 12), 0, (int)(away.z * 12));
        getNavigation().startMovingTo(target.getX(), target.getY(), target.getZ(), .82);
    }
    private void beginLeaving() { mood = Mood.LEAVE; moodTicks = 0; watchedPlayer = null; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean damage(net.minecraft.entity.damage.DamageSource source, float amount) {
        if (source.getAttacker() instanceof PlayerEntity player) {
            if (getWorld() instanceof ServerWorld world) {
                dev.linus.world.LinusMemory memory = world.getPersistentStateManager().getOrCreate(dev.linus.world.LinusMemory::fromNbt, dev.linus.world.LinusMemory::new, "linus_memory");
                memory.get(player.getUuid()).attackCount++; memory.markDirty();
            }
            setMood(Mood.RETREAT, player, 160); return false;
        }
        return false;
    }
    @Override public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt); nbt.putString("Mood", mood.name()); nbt.putInt("MoodTicks", moodTicks); nbt.putInt("MoodDuration", moodDuration);
        if (watchedPlayer != null) nbt.putUuid("Watched", watchedPlayer);
    }
    @Override public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        try { mood = Mood.valueOf(nbt.getString("Mood")); } catch (Exception ignored) { mood = Mood.OBSERVE; }
        moodTicks = nbt.getInt("MoodTicks"); moodDuration = nbt.getInt("MoodDuration"); watchedPlayer = nbt.containsUuid("Watched") ? nbt.getUuid("Watched") : null;
    }
    @Override public void pushAwayFrom(Entity entity) { }
}
