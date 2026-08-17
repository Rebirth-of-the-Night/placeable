package st.evening.mc.blockitemtweaker;

import com.google.gson.JsonSyntaxException;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public enum ConfigUtils {
    ;

    public static Item loadItem(final String itemId) {
        final Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId));
        if (item == null || item == Items.AIR) {
            throw new JsonSyntaxException("Unknown item: " + itemId);
        }
        return item;
    }

    public static Item readItemFromNetwork(final short itemId) {
        final Item item = Item.getItemById(itemId);
        //noinspection ConstantValue
        if (item == null) {
            throw new IllegalStateException("Unknown item ID: " + itemId);
        }
        return item;
    }

    public static Block loadBlock(final String blockId) {
        final Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(blockId));
        if (block == null || block == Blocks.AIR) {
            throw new JsonSyntaxException("Unknown block: " + blockId);
        }
        return block;
    }

    public static ItemBlock loadBlockItem(final String blockId) {
        final Block block = loadBlock(blockId);
        final Item item = Item.getItemFromBlock(block);
        if (!(item instanceof ItemBlock)) {
            throw new IllegalStateException("Block has no associated block item: " + block.getRegistryName());
        }
        return (ItemBlock) item;
    }

    public static ItemBlock readBlockItemFromNetwork(final short blockId) {
        final Block block = Block.getBlockById(blockId);
        //noinspection ConstantValue
        if (block == null) {
            throw new IllegalStateException("Unknown block ID: " + blockId);
        }
        final Item item = Item.getItemFromBlock(block);
        if (!(item instanceof ItemBlock)) {
            throw new IllegalStateException("Block has no associated block item: " + block.getRegistryName());
        }
        return (ItemBlock) item;
    }

    public static IBlockState readBlockStateFromNetwork(final int stateId) {
        return Block.getStateById(stateId); // this just throws NPE if the block doesn't exist... oh well
    }
}
