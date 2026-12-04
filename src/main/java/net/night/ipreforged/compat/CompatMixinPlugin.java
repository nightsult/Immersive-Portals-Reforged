package net.night.ipreforged.compat;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.io.IOException;
import java.util.List;
import java.util.Set;

public final class CompatMixinPlugin implements IMixinConfigPlugin {

    private static final Logger LOG = LoggerFactory.getLogger("Reforged");
    private static final String MIXINS = "net.night.ipreforged.mixin.";

    private static final Set<String> VANILLA_TERRAIN_ONLY = Set.of(
        MIXINS + "client.LevelRendererViewMixin",
        MIXINS + "client.SharedCullingExtractorMixin",
        MIXINS + "client.SharedCullingGraphMixin",
        MIXINS + "client.SharedCullingMixin",
        MIXINS + "client.TerrainGridExtractorMixin",
        MIXINS + "client.TerrainGridRendererMixin",
        MIXINS + "client.TerrainTaskCameraMixin",
        MIXINS + "client.TerrainTaskMixin"
    );

    private static final List<String> TERRAIN_REPLACERS = List.of(
        "net.caffeinemc.mods.sodium.client.SodiumClientMod",
        "me.jellysquid.mods.sodium.client.SodiumClientMod",
        "org.embeddedt.embeddium.impl.Embeddium",
        "net.vulkanmod.Initializer"
    );

    private static boolean terrainReplaced;

    public static boolean terrainReplaced() {
        return terrainReplaced;
    }

    @Override
    public void onLoad(String mixinPackage) {
        for (String name : TERRAIN_REPLACERS) {
            if (present(name)) {
                terrainReplaced = true;
                LOG.info("Vanilla's terrain renderer is replaced ({}): its portal-view hooks are left out", name);
                return;
            }
        }
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return !(terrainReplaced && VANILLA_TERRAIN_ONLY.contains(mixinClassName));
    }

    private static boolean present(String className) {
        try {
            MixinService.getService().getBytecodeProvider().getClassNode(className);
            return true;
        } catch (ClassNotFoundException | IOException e) {
            return false;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
