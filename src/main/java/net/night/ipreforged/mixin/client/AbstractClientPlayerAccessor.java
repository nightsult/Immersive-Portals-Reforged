package net.night.ipreforged.mixin.client;

//? if <1.21.2 {
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractClientPlayer.class)
public interface AbstractClientPlayerAccessor {

    @Mutable
    @Accessor("clientLevel")
    void ipreforged$setClientLevel(ClientLevel level);
}
//?} else {
/*import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(AbstractClientPlayer.class)
public interface AbstractClientPlayerAccessor {
}
*///?}
