package net.night.ipreforged.mixin;

import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//? if =1.20.1 {
/*import net.minecraft.server.network.ServerGamePacketListenerImpl;
*///?} else {
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
//?}

//? if =1.20.1 {
/*@Mixin(ServerGamePacketListenerImpl.class)
*///?} else {
@Mixin(ServerCommonPacketListenerImpl.class)
//?}
public interface ServerListenerAccessor {

    @Accessor("connection")
    Connection ipreforged$connection();
}
