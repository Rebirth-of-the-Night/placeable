package st.evening.mc.blockitemtweaker;

import com.google.common.base.Optional;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BlockItemConfig {
    private static final Pattern itemIdPattern = Pattern.compile("((?:[^:]+:)?[^:]+)(?::(\\d+))?");

    public final Map<Item, SubMap> normalEntries = new IdentityHashMap<>();
    public final Map<Item, SubMap> sneakingEntries = new IdentityHashMap<>();

    @Nullable
    public Entry findEntry(final ItemStack stack, final boolean sneaking) {
        if (stack.isEmpty()) return null;
        if (sneaking) {
            final Entry entry = findEntry(sneakingEntries, stack);
            if (entry != null) return entry;
        }
        return findEntry(normalEntries, stack);
    }

    @Nullable
    private static Entry findEntry(final Map<Item, SubMap> entries, final ItemStack stack) {
        final BlockItemConfig.SubMap subMap = entries.get(stack.getItem());
        return subMap != null ? subMap.findEntry(stack.getMetadata()) : null;
    }

    public boolean load(final Logger logger, final JsonObject dto) {
        normalEntries.clear();
        sneakingEntries.clear();
        boolean success = true;
        if (dto.has("normal")) {
            success &= loadEntries(logger, normalEntries, JsonUtils.getJsonObject(dto, "normal"));
        }
        if (dto.has("sneaking")) {
            success &= loadEntries(logger, sneakingEntries, JsonUtils.getJsonObject(dto, "sneaking"));
        }
        return success;
    }

    private static boolean loadEntries(final Logger logger, final Map<Item, SubMap> entries,
                                       final JsonObject dto) {
        boolean success = true;
        for (final Map.Entry<String, JsonElement> datumDto : dto.entrySet()) {
            final Matcher itemIdMatcher = itemIdPattern.matcher(datumDto.getKey());
            if (!itemIdMatcher.matches()) {
                logger.warn("Illegal item ID: {}", datumDto.getKey());
                success = false;
            }
            try {
                final Item item = ConfigUtils.loadItem(itemIdMatcher.group(1));
                final String metaString = itemIdMatcher.group(2);
                final BlockItemConfig.SubMap subMap = entries.computeIfAbsent(item, k -> new BlockItemConfig.SubMap());
                if (metaString != null) {
                    subMap.metaEntries.put(
                            Integer.parseInt(metaString, 10), BlockItemConfig.Entry.parse(datumDto.getValue()));
                } else {
                    subMap.wildcardEntry = BlockItemConfig.Entry.parse(datumDto.getValue());
                }
            } catch (final JsonSyntaxException e) {
                logger.warn("Could not load entry for item: {}", datumDto.getKey(), e);
                success = false;
            }
        }
        return success;
    }

    public void writeToNetwork(final PacketBuffer buf) {
        buf.writeVarInt(normalEntries.size());
        for (final Map.Entry<Item, SubMap> subMapEntry : normalEntries.entrySet()) {
            buf.writeShort(Item.getIdFromItem(subMapEntry.getKey()));
            subMapEntry.getValue().writeToNetwork(buf);
        }
        buf.writeVarInt(sneakingEntries.size());
        for (final Map.Entry<Item, SubMap> subMapEntry : sneakingEntries.entrySet()) {
            buf.writeShort(Item.getIdFromItem(subMapEntry.getKey()));
            subMapEntry.getValue().writeToNetwork(buf);
        }
    }

    public static BlockItemConfig readFromNetwork(final PacketBuffer buf) {
        final BlockItemConfig result = new BlockItemConfig();
        for (int i = buf.readVarInt(); i > 0; i--) {
            result.normalEntries.put(
                    ConfigUtils.readItemFromNetwork(buf.readShort()), BlockItemConfig.SubMap.readFromNetwork(buf));
        }
        for (int i = buf.readVarInt(); i > 0; i--) {
            result.sneakingEntries.put(
                    ConfigUtils.readItemFromNetwork(buf.readShort()), BlockItemConfig.SubMap.readFromNetwork(buf));
        }
        return result;
    }

    public static class SubMap {
        @Nullable
        private Entry wildcardEntry = null;

        private final Int2ObjectMap<Entry> metaEntries = new Int2ObjectOpenHashMap<>();

        @Nullable
        public Entry findEntry(final int meta) {
            final BlockItemConfig.Entry entry = metaEntries.get(meta);
            //noinspection ConstantValue
            return entry != null ? entry : wildcardEntry;
        }

        public void writeToNetwork(final PacketBuffer buf) {
            if (wildcardEntry != null) {
                buf.writeVarInt(1 | (metaEntries.size() << 1));
                wildcardEntry.writeToNetwork(buf);
            } else {
                buf.writeVarInt(metaEntries.size() << 1);
            }
            for (final Int2ObjectMap.Entry<Entry> entry : metaEntries.int2ObjectEntrySet()) {
                buf.writeShort(entry.getIntKey());
                entry.getValue().writeToNetwork(buf);
            }
        }

        public static SubMap readFromNetwork(final PacketBuffer buf) {
            final SubMap result = new SubMap();
            final int k = buf.readVarInt();
            if ((k & 1) != 0) {
                result.wildcardEntry = Entry.readFromNetwork(buf);
            }
            for (int i = k >>> 1; i > 0; i--) {
                result.metaEntries.put(buf.readShort(), Entry.readFromNetwork(buf));
            }
            return result;
        }
    }

    public interface Entry {
        static Entry parse(final JsonElement dto) {
            if (dto.isJsonPrimitive()) {
                return HeldItem.parse(dto.getAsString());
            } else if (dto.isJsonObject()) {
                final JsonObject entryDto = dto.getAsJsonObject();
                if (!entryDto.has("mode")) {
                    return HeldItem.parse(entryDto);
                }
                final String mode = JsonUtils.getString(entryDto, "mode");
                switch (mode) {
                    case "direct":
                        return Direct.parse(entryDto);
                    case "held_item":
                        return HeldItem.parse(entryDto);
                    case "set_item":
                        return SetItem.parse(entryDto);
                    default:
                        throw new JsonSyntaxException("Unknown block placement mode: " + mode);
                }
            } else {
                throw new JsonSyntaxException("Expected a string or a JSON object, but got: " + dto);
            }
        }

        static Entry readFromNetwork(final PacketBuffer buf) {
            final int k = buf.readByte();
            switch (k) {
                case 0:
                    return Direct.readFromNetwork(buf);
                case 1:
                    return HeldItem.readFromNetwork(buf);
                case 2:
                    return SetItem.readFromNetwork(buf);
                default:
                    throw new IllegalStateException("Bad entry ordinal: " + k);
            }
        }

        boolean tryPlace(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing face,
                         float hitX, float hitY, float hitZ);

        void writeToNetwork(PacketBuffer buf);

        class Direct implements Entry {
            public static Direct parse(final JsonObject dto) {
                final Block block = ConfigUtils.loadBlock(JsonUtils.getString(dto, "block"));
                IBlockState state = block.getDefaultState();
                if (dto.has("state")) {
                    final BlockStateContainer stateContainer = block.getBlockState();
                    final JsonObject stateDto = JsonUtils.getJsonObject(dto, "state");
                    for (final Map.Entry<String, JsonElement> propEntry : stateDto.entrySet()) {
                        final String propName = propEntry.getKey();
                        final IProperty<?> property = stateContainer.getProperty(propName);
                        if (property == null) {
                            throw new JsonSyntaxException(
                                    "Block " + block.getRegistryName() + " has no such property: " + propName);
                        }
                        state = withParsedProperty(state, property, propEntry.getValue());
                    }
                }
                return new Direct(state);
            }

            private static <T extends Comparable<T>> IBlockState withParsedProperty(final IBlockState state,
                                                                                    final IProperty<T> property,
                                                                                    final JsonElement dto) {
                if (!dto.isJsonPrimitive()) {
                    throw new JsonSyntaxException("Expected a string for block " + state.getBlock() +
                            " property " + property.getName() + ", but got: " + dto);
                }
                final String value = dto.getAsString();
                final Optional<T> parsed = property.parseValue(value);
                if (!parsed.isPresent()) {
                    throw new JsonSyntaxException(
                            "Invalid value for block " + state.getBlock() +
                                    " property " + property.getName() + ": " + value);
                }
                return state.withProperty(property, parsed.get());
            }

            private final IBlockState state;

            public Direct(final IBlockState state) {
                this.state = state;
            }

            @Override
            public boolean tryPlace(final EntityPlayer player, final World world, final BlockPos pos,
                                    final EnumHand hand, final EnumFacing face,
                                    final float hitX, final float hitY, final float hitZ) {
                // adapted from ItemBlock#onItemUse
                IBlockState existingState = world.getBlockState(pos);
                final BlockPos placePos = existingState.getBlock().isReplaceable(world, pos) ? pos : pos.offset(face);
                ItemStack heldStack = player.getHeldItem(hand);
                if (heldStack.isEmpty() || !player.canPlayerEdit(placePos, face, heldStack)
                        || !world.mayPlace(state.getBlock(), placePos, false, face, player)) {
                    return false;
                }
                if (world.setBlockState(placePos, state, 11)) {
                    if (player instanceof EntityPlayerMP) {
                        CriteriaTriggers.PLACED_BLOCK.trigger((EntityPlayerMP) player, placePos, heldStack);
                    }
                    final IBlockState placedState = world.getBlockState(placePos);
                    final SoundType sound = placedState.getBlock().getSoundType(placedState, world, placePos, player);
                    world.playSound(player, placePos, sound.getPlaceSound(), SoundCategory.BLOCKS,
                            (sound.getVolume() + 1F) / 2F, sound.getPitch() * 0.8F);
                    heldStack.shrink(1);
                }
                return true;
            }

            @Override
            public void writeToNetwork(final PacketBuffer buf) {
                buf.writeByte(0);
                buf.writeInt(Block.getStateId(state));
            }

            public static Direct readFromNetwork(final PacketBuffer buf) {
                return new Direct(ConfigUtils.readBlockStateFromNetwork(buf.readInt()));
            }
        }

        class HeldItem implements Entry {
            public static HeldItem parse(final String itemId) {
                return new HeldItem(ConfigUtils.loadItem(itemId));
            }

            public static HeldItem parse(final JsonObject dto) {
                return new HeldItem(ConfigUtils.loadItemOrBlockItem(dto));
            }

            private final Item item;

            public HeldItem(final Item item) {
                this.item = item;
            }

            @Override
            public boolean tryPlace(final EntityPlayer player, final World world, final BlockPos pos,
                                    final EnumHand hand, final EnumFacing face,
                                    final float hitX, final float hitY, final float hitZ) {
                if (item instanceof ItemBlock) {
                    if (!((ItemBlock) item).canPlaceBlockOnSide(world, pos, face, player, player.getHeldItem(hand))) {
                        return false;
                    }
                }
                return item.onItemUse(player, world, pos, hand, face, hitX, hitY, hitZ) == EnumActionResult.SUCCESS;
            }

            @Override
            public void writeToNetwork(final PacketBuffer buf) {
                buf.writeByte(1);
                buf.writeShort(Item.getIdFromItem(item));
            }

            public static HeldItem readFromNetwork(final PacketBuffer buf) {
                return new HeldItem(ConfigUtils.readItemFromNetwork(buf.readShort()));
            }
        }

        class SetItem implements Entry {
            public static SetItem parse(final JsonObject dto) {
                return new SetItem(
                        ConfigUtils.loadItemOrBlockItem(dto),
                        dto.has("meta") ? JsonUtils.getInt(dto, "meta") : null);
            }

            private final Item item;

            @Nullable
            private final Integer meta;

            public SetItem(final Item item, final @Nullable Integer meta) {
                this.item = item;
                this.meta = meta;
            }

            @Override
            public boolean tryPlace(final EntityPlayer player, final World world, final BlockPos pos,
                                    final EnumHand hand, final EnumFacing face,
                                    final float hitX, final float hitY, final float hitZ) {
                if (item instanceof ItemBlock) {
                    if (!((ItemBlock) item).canPlaceBlockOnSide(world, pos, face, player, player.getHeldItem(hand))) {
                        return false;
                    }
                }
                boolean ok = false;
                final ItemStack origStack = player.getHeldItem(hand);
                try {
                    setHeldItemQuietly(player, hand,
                            new ItemStack(item, origStack.getCount(), meta != null ? meta : origStack.getMetadata()));
                    ok = item.onItemUse(player, world, pos, hand, face, hitX, hitY, hitZ) == EnumActionResult.SUCCESS;
                } finally {
                    if (ok) {
                        final ItemStack newHeldItem = player.getHeldItem(hand);
                        origStack.setCount(newHeldItem.getCount());
                        setHeldItemQuietly(player, hand, origStack);
                    } else {
                        setHeldItemQuietly(player, hand, origStack);
                    }
                }
                return ok;
            }

            private static void setHeldItemQuietly(final EntityPlayer player, final EnumHand hand,
                                                   final ItemStack stack) {
                final InventoryPlayer inv = player.inventory;
                switch (hand) {
                    case MAIN_HAND:
                        inv.mainInventory.set(inv.currentItem, stack);
                        break;
                    case OFF_HAND:
                        inv.offHandInventory.set(0, stack);
                        break;
                }
            }

            @Override
            public void writeToNetwork(final PacketBuffer buf) {
                buf.writeByte(2);
                buf.writeShort(Item.getIdFromItem(item));
                if (meta != null) {
                    buf.writeVarInt(1 | (meta << 1));
                } else {
                    buf.writeVarInt(0);
                }
            }

            public static SetItem readFromNetwork(final PacketBuffer buf) {
                final Item item = ConfigUtils.readItemFromNetwork(buf.readShort());
                final int k = buf.readVarInt();
                return new SetItem(item, k == 0 ? null : (k >>> 1));
            }
        }
    }
}
