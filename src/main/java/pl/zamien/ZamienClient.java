package pl.zamien;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ZamienClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SwapStore.load();

        // Klawisz K otwiera GUI (mozna zmienic w ustawieniach sterowania)
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.zamien.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K,
                KeyBinding.Category.create(Identifier.of("zamien", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SwapStore.tick(client.player);

            while (open.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new SwapScreen());
                }
            }
        });
    }
}
