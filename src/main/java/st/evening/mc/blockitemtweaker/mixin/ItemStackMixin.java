package st.evening.mc.blockitemtweaker.mixin;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import st.evening.mc.blockitemtweaker.BlockItemTweaker;

@Mixin(ItemStack.class)
public class ItemStackMixin {
    @Inject(
            method = "onItemUse(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;" +
                    "Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/EnumHand;Lnet/minecraft/util/EnumFacing;" +
                    "FFF)Lnet/minecraft/util/EnumActionResult;",
            at = @At("HEAD"),
            cancellable = true
    )
    public void onItemUse(final EntityPlayer playerIn, final World worldIn, final BlockPos pos, final EnumHand hand,
                          final EnumFacing side, final float hitX, final float hitY, final float hitZ,
                          final CallbackInfoReturnable<EnumActionResult> ci) {
        if (BlockItemTweaker.INSTANCE.handleItemUse(playerIn, worldIn, pos, hand, side, hitX, hitY, hitZ)) {
            ci.setReturnValue(EnumActionResult.SUCCESS);
        }
    }
}
