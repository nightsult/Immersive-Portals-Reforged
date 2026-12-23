package net.night.ipreforged.content;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.night.ipreforged.portal.PortalHelperBlock;
import net.night.ipreforged.portal.PortalLightBlock;
import net.night.ipreforged.portal.PortalEntity;

import java.util.function.Supplier;

//? if >=1.21.2 {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.night.ipreforged.bridge.Ids;
*///?} else {
import net.night.ipreforged.Reforged;
//?}

public final class ReforgedContent {

    public static final String PORTAL = "portal";
    public static final String PORTAL_LIGHT = "portal_light";
    public static final String PORTAL_HELPER = "portal_helper";

    private static Supplier<EntityType<PortalEntity>> portalType;
    private static Supplier<? extends Block> portalLight;
    private static Supplier<? extends Block> portalHelper;
    private static Supplier<? extends Item> portalHelperItem;

    private ReforgedContent() {
    }

    public static EntityType<PortalEntity> createPortalType() {
        EntityType.Builder<PortalEntity> builder = EntityType.Builder.<PortalEntity>of(PortalEntity::new, MobCategory.MISC)
            .sized(0.1F, 0.1F)
            .noSummon()
            .fireImmune()
            .clientTrackingRange(16)
            .updateInterval(20);
        //? if >=1.21.2 {
        /*return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, Ids.make(PORTAL)));
        *///?} else {
        return builder.build(Reforged.MOD_ID + ":" + PORTAL);
        //?}
    }

    public static void bindPortalType(Supplier<EntityType<PortalEntity>> holder) {
        portalType = holder;
    }

    public static EntityType<PortalEntity> portalType() {
        if (portalType == null) {
            throw new IllegalStateException("portal entity type not registered yet");
        }
        return portalType.get();
    }

    public static Block createPortalLight() {
        BlockBehaviour.Properties properties = PortalLightBlock.gateProperties();
        //? if >=1.21.2 {
        /*properties.setId(ResourceKey.create(Registries.BLOCK, Ids.make(PORTAL_LIGHT)));
        *///?}
        return new PortalLightBlock(properties);
    }

    public static Block createPortalHelper() {
        BlockBehaviour.Properties properties = PortalHelperBlock.helperProperties();
        //? if >=1.21.2 {
        /*properties.setId(ResourceKey.create(Registries.BLOCK, Ids.make(PORTAL_HELPER)));
        *///?}
        return new PortalHelperBlock(properties);
    }

    public static Item createPortalHelperItem() {
        Item.Properties properties = new Item.Properties();
        //? if >=1.21.2 {
        /*properties.setId(ResourceKey.create(Registries.ITEM, Ids.make(PORTAL_HELPER))).useBlockDescriptionPrefix();
        *///?}
        return new BlockItem(portalHelper(), properties);
    }

    public static void bindPortalHelper(Supplier<? extends Block> block, Supplier<? extends Item> item) {
        portalHelper = block;
        portalHelperItem = item;
    }

    public static Block portalHelper() {
        if (portalHelper == null) {
            throw new IllegalStateException("portal helper block not registered yet");
        }
        return portalHelper.get();
    }

    public static Item portalHelperItem() {
        return portalHelperItem.get();
    }

    public static void bindPortalLight(Supplier<? extends Block> holder) {
        portalLight = holder;
    }

    public static Block portalLight() {
        if (portalLight == null) {
            throw new IllegalStateException("gate light block not registered yet");
        }
        return portalLight.get();
    }
}
