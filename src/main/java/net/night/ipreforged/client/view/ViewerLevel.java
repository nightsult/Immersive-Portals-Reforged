package net.night.ipreforged.client.view;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.night.ipreforged.mixin.EntityInvoker;

/** While a view is drawn its camera's entity counts as standing in the level shown: mods pick their fog and sky by it. */
final class ViewerLevel implements AutoCloseable {

    private final Entity viewer;
    private final Level home;

    ViewerLevel(Entity viewer, Level shown) {
        this.viewer = viewer;
        this.home = viewer.level();
        ((EntityInvoker) viewer).ipreforged$setLevel(shown);
    }

    @Override
    public void close() {
        ((EntityInvoker) viewer).ipreforged$setLevel(home);
    }
}
