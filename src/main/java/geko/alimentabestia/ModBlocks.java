package geko.alimentabestia;

import geko.alimentabestia.block.CanasBoxBlock;
import geko.alimentabestia.block.CanasBoxBlockEntity;
import geko.alimentabestia.block.SillaBlock;
import geko.alimentabestia.block.SillaBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, AlimentaBestia.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AlimentaBestia.MOD_ID);

    public static final RegistryObject<SillaBlock> SILLA = BLOCKS.register("silla",
            () -> new SillaBlock(BlockBehaviour.Properties.of().strength(1.0f).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<CanasBoxBlock> BOX = BLOCKS.register("canas_box",
            () -> new CanasBoxBlock(BlockBehaviour.Properties.of().strength(1.0f).sound(SoundType.WOOD).noOcclusion()));

    public static final RegistryObject<BlockEntityType<SillaBlockEntity>> SILLA_BLOCK_ENTITY = BLOCK_ENTITIES.register("silla",
            () -> BlockEntityType.Builder.of(SillaBlockEntity::new, SILLA.get()).build(null));
    public static final RegistryObject<BlockEntityType<CanasBoxBlockEntity>> BOX_BLOCK_ENTITY = BLOCK_ENTITIES.register("canas_box",
            () -> BlockEntityType.Builder.of(CanasBoxBlockEntity::new, BOX.get()).build(null));

    private ModBlocks() {
    }
}
