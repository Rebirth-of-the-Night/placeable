package st.evening.mc.blockitemtweaker;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.JsonUtils;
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

    public static IBlockState readBlockStateFromNetwork(final int stateId) {
        return Block.getStateById(stateId); // this just throws NPE if the block doesn't exist... oh well
    }

    public static Item loadItemOrBlockItem(final JsonObject dto) {
        if (dto.has("block")) {
            if (dto.has("item")) throw new JsonSyntaxException("Only one of \"block\" or \"item\" should be present!");
            final Block block = loadBlock(JsonUtils.getString(dto, "block"));
            final Item item = Item.getItemFromBlock(block);
            if (item == Items.AIR) {
                throw new JsonSyntaxException("Block has no associated item: " + block.getRegistryName());
            }
            return item;
        } else if (dto.has("item")) {
            return loadItem(JsonUtils.getString(dto, "item"));
        } else {
            throw new JsonSyntaxException("Expected a \"block\" or \"item\"!");
        }
    }
}
