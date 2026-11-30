package pl.zamien;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public class SwapScreen extends Screen {
    private String message = "";

    public SwapScreen() {
        super(Text.literal("Zamień teksturę"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 60;
        int y = height / 2;

        addDrawableChild(ButtonWidget.builder(Text.literal("Zamień"), button -> change(true))
                .dimensions(x, y, 120, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Przywróć"), button -> change(false))
                .dimensions(x, y + 24, 120, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Zamknij"), button -> close())
                .dimensions(x, y + 48, 120, 20).build());
    }

    private void change(boolean swap) {
        if (client == null || client.player == null) return;

        ItemStack held = client.player.getMainHandStack();
        if (held.isEmpty()) {
            message = "Nic nie trzymasz w ręce!";
            return;
        }
        if (swap) {
            SwapStore.add(client.player);
            message = "Zamieniono!";
        } else {
            SwapStore.remove(client.player);
            message = "Przywrócono!";
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 50, 0xFFFFFF);
        if (client != null && client.player != null) {
            context.drawItem(client.player.getMainHandStack(), width / 2 - 8, height / 2 - 32);
        }
        context.drawCenteredTextWithShadow(textRenderer, message, width / 2, height / 2 - 12, 0xFFFF55);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
