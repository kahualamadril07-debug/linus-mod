package dev.linus.registry;

import dev.linus.entity.LinusEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class LinusRegistry {
    public static final EntityType<LinusEntity> LINUS = Registry.register(Registries.ENTITY_TYPE,
        new Identifier("linus", "linus"), FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, LinusEntity::new)
            .dimensions(EntityDimensions.fixed(0.62f, 1.94f)).trackRangeBlocks(64).trackedUpdateRate(2).build());
    public static final SoundEvent STEP = sound("linus_step");
    public static final SoundEvent WHISPER = sound("linus_whisper");
    public static final SoundEvent LAUGH = sound("linus_laugh");
    private static SoundEvent sound(String name) {
        Identifier id = new Identifier("linus", name); return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }
    public static void init() {
        FabricDefaultAttributeRegistry.register(LINUS, LinusEntity.createMobAttributes().build());
    }
    private LinusRegistry() {}
}
