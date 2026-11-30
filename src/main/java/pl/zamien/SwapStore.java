package pl.zamien;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Pamieta, ktore przedmioty zostaly zamienione (zapis w config/zamien.json). */
public final class SwapStore {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("zamien.json");
    private static final Set<String> SWAPPED = new HashSet<>();

    private SwapStore() {}

    /** Typ + nazwa + enchanty. Wytrzymalosc pomijamy, zeby tekstura nie znikala po uzyciu. */
    private static String key(ItemStack stack) {
        Text name = stack.get(DataComponentTypes.CUSTOM_NAME);
        String enchants = stack.getEnchantments().getEnchantmentEntries().stream()
                .map(e -> e.getKey().getIdAsString() + ":" + e.getIntValue())
                .sorted()
                .collect(Collectors.joining(","));
        return Registries.ITEM.getId(stack.getItem())
                + "|" + (name == null ? "" : name.getString())
                + "|" + enchants;
    }

    public static boolean isSwapped(ItemStack stack) {
        return !SWAPPED.isEmpty() && !stack.isEmpty() && SWAPPED.contains(key(stack));
    }

    public static void add(ItemStack stack) {
        SWAPPED.add(key(stack));
        save();
    }

    public static void remove(ItemStack stack) {
        SWAPPED.remove(key(stack));
        save();
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            String[] keys = new Gson().fromJson(Files.readString(FILE), String[].class);
            if (keys != null) SWAPPED.addAll(Arrays.asList(keys));
        } catch (IOException | RuntimeException e) {
            System.err.println("[zamien] Nie mozna wczytac " + FILE + ": " + e);
        }
    }

    private static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(SWAPPED));
        } catch (IOException e) {
            System.err.println("[zamien] Nie mozna zapisac " + FILE + ": " + e);
        }
    }
}
