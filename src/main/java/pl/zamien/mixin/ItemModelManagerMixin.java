package pl.zamien.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.util.HeldItemContext;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.zamien.SwapStore;
import pl.zamien.Sword;

@Mixin(ItemModelManager.class)
public class ItemModelManagerMixin {
    // Podmieniamy tylko KOPIE do rysowania - prawdziwy przedmiot sie nie zmienia.
    @ModifyVariable(
            method = "update(Lnet/minecraft/client/render/item/ItemRenderState;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/world/World;Lnet/minecraft/util/HeldItemContext;I)V",
            at = @At("HEAD"),
            argsOnly = true)
    private ItemStack zamien$swapModel(ItemStack stack,
                                       ItemRenderState state, ItemStack original, ItemDisplayContext mode,
                                       World world, HeldItemContext holder, int seed) {
        // Na ziemi entity jest puste, dlatego sprawdzanie jest w SwapStore
        ClientPlayerEntity me = MinecraftClient.getInstance().player;
        if (me == null) return stack;
        Sword sword = SwapStore.textureFor(me, holder instanceof LivingEntity living ? living : null, stack, mode);
        if (sword == null) return stack;

        ItemStack copy = stack.copy();
        copy.set(DataComponentTypes.ITEM_MODEL, sword.model);
        return copy;
    }
}
