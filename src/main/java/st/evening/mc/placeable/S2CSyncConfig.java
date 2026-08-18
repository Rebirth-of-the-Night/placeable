package st.evening.mc.placeable;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import org.jspecify.annotations.Nullable;

public class S2CSyncConfig implements IMessage {
    @SuppressWarnings("NotNullFieldNotInitialized")
    private PlaceableConfig config;

    public S2CSyncConfig() {}

    public S2CSyncConfig(final PlaceableConfig config) {
        this.config = config;
    }

    @Override
    public void toBytes(final ByteBuf buf) {
        config.writeToNetwork(new PacketBuffer(buf));
    }

    @Override
    public void fromBytes(final ByteBuf buf) {
        config = PlaceableConfig.readFromNetwork(new PacketBuffer(buf));
    }

    public static class Handler implements IMessageHandler<S2CSyncConfig, IMessage> {
        @Nullable
        @Override
        public IMessage onMessage(final S2CSyncConfig message, final MessageContext ctx) {
            Minecraft.getMinecraft().addScheduledTask(() -> // might be data races on the game thread?
                    Placeable.INSTANCE.receiveConfigSync(message.config));
            return null;
        }
    }
}
