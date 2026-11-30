package pl.zamien.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.zamien.SwapStore;

@Mixin(ItemModelManager.class)
public class ItemModelManagerMixin {
    @Unique
    private static final Identifier ZAMIEN_MODEL = Identifier.of("zamien", "exca");

    // Podmieniamy tylko KOPIE do rysowania - prawdziwy przedmiot sie nie zmienia.
    @ModifyVariable(
            method = "update(Lnet/minecraft/client/render/item/ItemRenderState;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ModelTransformationMode;Lnet/minecraft/world/World;Lnet/minecraft/entity/LivingEntity;I)V",
            at = @At("HEAD"),
            argsOnly = true)
    private ItemStack zamien$swapModel(ItemStack stack,
                                       ItemRenderState state, ItemStack original, ModelTransformationMode mode,
                                       World world, LivingEntity entity, int seed) {
        // Tylko przedmioty rysowane dla mnie - inni gracze i moby maja zwykla teksture
        ClientPlayerEntity me = MinecraftClient.getInstance().player;
        if (me == null || entity != me) return stack;
        if (!SwapStore.isSwapped(me, stack, mode)) return stack;

        ItemStack copy = stack.copy();
        copy.set(DataComponentTypes.ITEM_MODEL, ZAMIEN_MODEL);
        return copy;
    }
}
