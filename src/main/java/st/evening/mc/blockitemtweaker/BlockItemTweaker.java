package st.evening.mc.blockitemtweaker;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = BlockItemTweakerConsts.MOD_ID, version = BlockItemTweakerConsts.VERSION, useMetadata = true)
public class BlockItemTweaker {
    private static final SimpleNetworkWrapper net = NetworkRegistry.INSTANCE
            .newSimpleChannel(BlockItemTweakerConsts.MOD_ID);

    @SuppressWarnings("NotNullFieldNotInitialized")
    @Mod.Instance
    public static BlockItemTweaker INSTANCE;

    @SuppressWarnings("NotNullFieldNotInitialized")
    private BlockItemConfigManager configManager;

    public boolean reloadConfig() {
        return configManager.load();
    }

    public void broadcastConfigSync() {
        configManager.broadcastSync(net);
    }

    public void receiveConfigSync(BlockItemConfig data) {
        configManager.receiveSync(data);
    }

    @Mod.EventHandler
    public void onPreInit(final FMLPreInitializationEvent event) {
        net.registerMessage(new S2CSyncBlockItemConfig.Handler(), S2CSyncBlockItemConfig.class, 0, Side.CLIENT);
        configManager = new BlockItemConfigManager(
                event.getModConfigurationDirectory().toPath().resolve(BlockItemTweakerConsts.MOD_ID + ".json"));
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Mod.EventHandler
    public void onInit(final FMLInitializationEvent event) {
        configManager.load();
    }

    @Mod.EventHandler
    public void onServerStart(final FMLServerStartingEvent event) {
        event.registerServerCommand(new BlockItemCommand());
    }

    @SubscribeEvent
    public void onPlayerConnect(final FMLNetworkEvent.ServerConnectionFromClientEvent event) {
        configManager.sendSync(net, ((NetHandlerPlayServer) event.getHandler()).player);
    }

    @SubscribeEvent
    public void onClientDisconnect(final FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        configManager.clearSync();
    }

    // called from ItemStackMixin
    public boolean handleItemUse(final EntityPlayer player, final World world, final BlockPos pos, final EnumHand hand,
                                 final EnumFacing face, final float hitX, final float hitY, final float hitZ) {
        final BlockItemConfig.Entry entry = configManager.getConfig().findEntry(
                player.getHeldItem(hand), player.isSneaking());
        return entry != null && entry.tryPlace(player, world, pos, hand, face, hitX, hitY, hitZ);
    }
}
