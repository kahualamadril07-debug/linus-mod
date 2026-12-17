package dev.linus.world;

import net.minecraft.nbt.*;
import net.minecraft.world.PersistentState;
import java.util.*;

/** Small per-player behavioral memory, saved with the overworld and bounded to active players. */
public final class LinusMemory extends PersistentState {
    public static final class Record {
        public long playTicks, lastEvent;
        public int fleeCount, attackCount, ignoreCount, caveTicks, sleepCount, soundInvestigations;
        public int homeX, homeY, homeZ;
        public boolean hasHome;
        NbtCompound write() {
            NbtCompound n = new NbtCompound(); n.putLong("play", playTicks); n.putLong("event", lastEvent);
            n.putInt("flee", fleeCount); n.putInt("attack", attackCount); n.putInt("ignore", ignoreCount);
            n.putInt("cave", caveTicks); n.putInt("sleep", sleepCount); n.putInt("investigate", soundInvestigations);
            n.putBoolean("hasHome", hasHome); n.putInt("homeX", homeX); n.putInt("homeY", homeY); n.putInt("homeZ", homeZ); return n;
        }
        static Record read(NbtCompound n) {
            Record r = new Record(); r.playTicks=n.getLong("play"); r.lastEvent=n.getLong("event");
            r.fleeCount=n.getInt("flee"); r.attackCount=n.getInt("attack"); r.ignoreCount=n.getInt("ignore");
            r.caveTicks=n.getInt("cave"); r.sleepCount=n.getInt("sleep"); r.soundInvestigations=n.getInt("investigate");
            r.hasHome=n.getBoolean("hasHome"); r.homeX=n.getInt("homeX"); r.homeY=n.getInt("homeY"); r.homeZ=n.getInt("homeZ"); return r;
        }
    }
    private final Map<UUID, Record> records = new HashMap<>();
    public Record get(UUID id) { return records.computeIfAbsent(id, k -> new Record()); }
    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList(); records.forEach((id,r) -> { NbtCompound n=r.write(); n.putUuid("id", id); list.add(n); });
        nbt.put("players", list); return nbt;
    }
    public static LinusMemory fromNbt(NbtCompound nbt) {
        LinusMemory m = new LinusMemory(); NbtList l = nbt.getList("players", NbtElement.COMPOUND_TYPE);
        for (int i=0; i<l.size(); i++) { NbtCompound n=l.getCompound(i); if (n.containsUuid("id")) m.records.put(n.getUuid("id"), Record.read(n)); }
        return m;
    }
}
