package st.evening.mc.blockitemtweaker;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import org.jspecify.annotations.Nullable;

public class S2CSyncBlockItemConfig implements IMessage {
    @SuppressWarnings("NotNullFieldNotInitialized")
    private BlockItemConfig config;

    public S2CSyncBlockItemConfig() {}

    public S2CSyncBlockItemConfig(final BlockItemConfig config) {
        this.config = config;
    }

    @Override
    public void toBytes(final ByteBuf buf) {
        config.writeToNetwork(new PacketBuffer(buf));
    }

    @Override
    public void fromBytes(final ByteBuf buf) {
        config = BlockItemConfig.readFromNetwork(new PacketBuffer(buf));
    }

    public static class Handler implements IMessageHandler<S2CSyncBlockItemConfig, IMessage> {
        @Nullable
        @Override
        public IMessage onMessage(final S2CSyncBlockItemConfig message, final MessageContext ctx) {
            Minecraft.getMinecraft().addScheduledTask(() -> // might be data races on the game thread?
                    BlockItemTweaker.INSTANCE.receiveConfigSync(message.config));
            return null;
        }
    }
}
