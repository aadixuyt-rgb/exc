package pl.zamien;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public class SwapScreen extends Screen {
    private String message = "";

    public SwapScreen() {
        super(Text.literal("Zamień teksturę"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 60;
        int y = height / 2 - 22;

        for (Sword sword : Sword.values()) {
            Text label = Text.literal("Zamień " + sword.label).formatted(sword.color);
            addDrawableChild(ButtonWidget.builder(label, button -> change(sword))
                    .dimensions(x, y, 120, 20).build());
            y += 22;
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Przywróć"), button -> change(null))
                .dimensions(x, y + 4, 120, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Zamknij"), button -> close())
                .dimensions(x, y + 26, 120, 20).build());
    }

    /** sword == null przywraca zwykly wyglad */
    private void change(Sword sword) {
        if (client == null || client.player == null) return;

        ItemStack held = client.player.getMainHandStack();
        if (held.isEmpty()) {
            message = "Nic nie trzymasz w ręce!";
            return;
        }
        if (sword != null) {
            SwapStore.add(client.player, sword);
            message = "Zamieniono na " + sword.label + "!";
        } else {
            SwapStore.remove(client.player);
            message = "Przywrócono!";
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 70, 0xFFFFFF);
        if (client != null && client.player != null) {
            context.drawItem(client.player.getMainHandStack(), width / 2 - 8, height / 2 - 57);
        }
        context.drawCenteredTextWithShadow(textRenderer, message, width / 2, height / 2 - 36, 0xFFFF55);

        // Obok kazdego guzika podglad miecza
        int y = height / 2 - 20;
        for (Sword sword : Sword.values()) {
            ItemStack icon = new ItemStack(Items.NETHERITE_SWORD);
            icon.set(DataComponentTypes.ITEM_MODEL, sword.model);
            context.drawItem(icon, width / 2 - 82, y);
            y += 22;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
