package dev.blank;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Blank.ID)
public class Blank {
    public static final String ID = "blank";

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);

    public static final DeferredBlock<Block> STATIC_BLOCK = BLOCKS.registerSimpleBlock("static",
            BlockBehaviour.Properties.of().strength(1.0f).lightLevel(s -> 3).sound(SoundType.SCULK));

    public static final DeferredHolder<EntityType<?>, EntityType<Tenant>> TENANT = ENTITIES.register("tenant",
            () -> EntityType.Builder.<Tenant>of(Tenant::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).clientTrackingRange(8).build("tenant"));

    public static final DeferredHolder<SoundEvent, SoundEvent> HUM = sound("hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH = sound("breath");
    public static final DeferredHolder<SoundEvent, SoundEvent> STATIC = sound("static");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNOCK = sound("knock");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(ID, name)));
    }

    public Blank(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(TENANT.get(), Tenant.attributes().build()));
        NeoForge.EVENT_BUS.register(Director.class);
        NeoForge.EVENT_BUS.register(Mind.class);
        NeoForge.EVENT_BUS.register(OldWorld.class);
    }
}
