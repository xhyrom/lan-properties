package dev.xhyrom.lanprops.common.mixin;

import io.netty.channel.Channel;
import net.minecraft.network.NetworkManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(NetworkManager.class)
public interface NetworkManagerAccessor {
    @Accessor("channel")
    Channel lan_properties$channel();
}
