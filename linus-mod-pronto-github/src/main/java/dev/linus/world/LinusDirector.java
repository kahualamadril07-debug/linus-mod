package dev.linus.world;

import dev.linus.config.LinusConfig;
import dev.linus.entity.LinusEntity;
import dev.linus.entity.LinusEntity.Mood;
import dev.linus.registry.LinusRegistry;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.PersistentState;
import java.util.*;

/** One low-frequency director per server. Uses persistent player memory and never loops per block. */
public final class LinusDirector {
    private static int clock;
    private static final Random RANDOM = new Random();
    private static final TagKey<Block> ERASABLE_LIGHTS = TagKey.of(RegistryKeys.BLOCK, new Identifier("linus", "erasable_lights"));
    private LinusDirector() { }

    public static void tick(MinecraftServer server) {
        if (!LinusConfig.get().enabled) return;
        if (++clock % 20 != 0) return;
        ServerWorld world = server.getOverworld();
        LinusMemory memory = world.getPersistentStateManager().getOrCreate(LinusMemory::fromNbt, LinusMemory::new, "linus_memory");
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
            LinusMemory.Record r = memory.get(p.getUuid());
            r.playTicks += 20;
            if (p.isSleeping()) { r.sleepCount++; r.homeX=p.getBlockX(); r.homeY=p.getBlockY(); r.homeZ=p.getBlockZ(); r.hasHome=true; }
            if (p.getY() < world.getSeaLevel()-8) r.caveTicks += 20;
            if (r.playTicks % 1200 == 0) memory.markDirty(); // flush behavioral counters once per in-game minute
            // A growing record of avoidance and curiosity, sampled only once per second.
            boolean closeLinus = world.getEntitiesByClass(LinusEntity.class, p.getBoundingBox().expand(24), e -> e.getMood()!=Mood.LEAVE).size()>0;
            if (closeLinus) {
                LinusEntity e = world.getEntitiesByClass(LinusEntity.class, p.getBoundingBox().expand(24), x -> x.getMood()!=Mood.LEAVE).stream().findFirst().orElse(null);
                if (e != null && e.distanceTo(p) < 18) {
                    if (p.getVelocity().horizontalLength() > .16) r.fleeCount++;
                    else r.ignoreCount++;
                }
            }
            if (clock % 100 != 0) continue;
            if (world.getEntitiesByClass(LinusEntity.class, p.getBoundingBox().expand(48), e -> e.isAlive()).size()>0) continue;
            long elapsed = r.playTicks - r.lastEvent;
            double stage = Math.min(1.0, r.playTicks / 90000.0 + Math.min(.15, (r.attackCount * .025) + (r.ignoreCount / 5000.0)));
            // Minimum quiet interval grows after an event: silence is part of the design.
            long quiet = (long)(15000 / Math.max(.2, LinusConfig.get().eventFrequency) * (1.0 - stage*.28));
            if (elapsed < quiet || RANDOM.nextDouble() > .04 * LinusConfig.get().eventFrequency) continue;
            if (RANDOM.nextDouble() > .38 + stage * .20 + LinusConfig.get().psychologicalDifficulty * .12) continue;
            dispatch(world, p, r, stage);
            r.lastEvent = r.playTicks;
            memory.markDirty();
        }
    }

    private static void dispatch(ServerWorld world, ServerPlayerEntity p, LinusMemory.Record r, double stage) {
        LinusConfig c = LinusConfig.get();
        double chaseChance = c.chaseFrequency * (.05 + stage*.25 + c.aggression*.15);
        int roll = RANDOM.nextInt(100);
        // Early progression is weighted heavily toward sound and distant sightings.
        if (roll < 23 && c.ambientEvents) { fakeSound(world, p, false); return; }
        if (roll < 39 && c.ambientEvents) { fakeSound(world, p, true); return; }
        if (roll < 69 || !c.stalking) {
            LinusEntity e = spawn(world, p, r, (r.fleeCount > 4 ? 15 : 22) + RANDOM.nextInt(12), true);
            if (e != null) {
                Mood mood = (r.fleeCount > 4 && RANDOM.nextBoolean()) ? Mood.FOLLOW : Mood.OBSERVE;
                e.setMood(mood, p, 240 + RANDOM.nextInt(500));
                if (RANDOM.nextInt(4)==0) world.playSound(null, e.getBlockPos(), LinusRegistry.WHISPER, SoundCategory.HOSTILE, (float)(.28*c.soundIntensity), .7f + RANDOM.nextFloat()*.3f);
            }
            return;
        }
        if (roll < 82 && c.doorAndLightInterference) { interfere(world, p); return; }
        if (roll < 91 && c.mimicry) {
            LinusEntity e = spawn(world, p, r, 12 + RANDOM.nextInt(8), false);
            if (e != null) e.setMood(Mood.IMITATE, p, 240 + RANDOM.nextInt(120)); else fakeSound(world,p,false);
            return;
        }
        if (c.pursuit && RANDOM.nextDouble() < chaseChance) {
            LinusEntity e = spawn(world, p, 15 + RANDOM.nextInt(12), false);
            if (e != null) { e.setMood(Mood.CHASE, p, 400); world.playSound(null, e.getBlockPos(), LinusRegistry.LAUGH, SoundCategory.HOSTILE, (float)(.35*c.soundIntensity), .65f); }
            else fakeSound(world,p,true);
        } else {
            LinusEntity e = spawn(world, p, r, 14, false);
            if (e != null) e.setMood(Mood.FOLLOW, p, 360 + RANDOM.nextInt(400));
        }
    }

    private static LinusEntity spawn(ServerWorld w, ServerPlayerEntity p, int radius, boolean preferHidden) {
        return spawn(w,p,null,radius,preferHidden);
    }
    private static LinusEntity spawn(ServerWorld w, ServerPlayerEntity p, LinusMemory.Record record, int radius, boolean preferHidden) {
        LinusConfig c = LinusConfig.get();
        for (int attempt=0; attempt<14; attempt++) {
            double a=RANDOM.nextDouble()*Math.PI*2; int d=radius + RANDOM.nextInt(6);
            int x=p.getBlockX()+(int)(Math.cos(a)*d), z=p.getBlockZ()+(int)(Math.sin(a)*d);
            int y=w.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z);
            if (record != null && record.hasHome && c.appearInStructures && RANDOM.nextInt(8)==0) {
                x=record.homeX+RANDOM.nextInt(7)-3; z=record.homeZ+RANDOM.nextInt(7)-3;
                y=record.homeY+1;
            }
            BlockPos pos=new BlockPos(x,y,z);
            if (!w.isChunkLoaded(pos) || !w.getBlockState(pos).isAir() || !w.getBlockState(pos.down()).isSolidBlock(w,pos.down())) continue;
            if (w.getLightLevel(pos)>12 && preferHidden) continue;
            LinusEntity e=LinusEntity.create(w); if(e==null) return null;
            e.refreshPositionAndAngles(x+.5,y,z+.5,RANDOM.nextFloat()*360,0);
            if (!w.spawnEntity(e)) return null;
            if (p.canSee(e) && preferHidden) { e.discard(); continue; }
            return e;
        }
        return null;
    }
    private static void fakeSound(ServerWorld w, ServerPlayerEntity p, boolean mining) {
        double a=RANDOM.nextDouble()*Math.PI*2; int d=7+RANDOM.nextInt(13);
        BlockPos pos=p.getBlockPos().add((int)(Math.cos(a)*d), RANDOM.nextInt(3)-1, (int)(Math.sin(a)*d));
        w.playSound(null,pos,mining?net.minecraft.sound.SoundEvents.BLOCK_STONE_BREAK:LinusRegistry.STEP,SoundCategory.HOSTILE,
                (float)(.25*LinusConfig.get().soundIntensity),mining?.65f:.55f+RANDOM.nextFloat()*.4f);
    }
    private static void interfere(ServerWorld w, ServerPlayerEntity p) {
        BlockPos center=p.getBlockPos();
        for(int i=0;i<28;i++) {
            BlockPos pos=center.add(RANDOM.nextInt(17)-8,RANDOM.nextInt(7)-3,RANDOM.nextInt(17)-8);
            BlockState s=w.getBlockState(pos);
            if(s.getBlock() instanceof DoorBlock && s.contains(DoorBlock.OPEN)) {
                w.setBlockState(pos,s.with(DoorBlock.OPEN,!s.get(DoorBlock.OPEN)), Block.NOTIFY_ALL);
                w.playSound(null,pos,SoundEvents.BLOCK_WOODEN_DOOR_OPEN,SoundCategory.BLOCKS,.5f,.65f+RANDOM.nextFloat()*.35f); return;
            }
            if(LinusConfig.get().blockDestruction && s.isIn(ERASABLE_LIGHTS)) {
                w.breakBlock(pos,false); return;
            }
        }
        fakeSound(w,p,false);
    }
}
