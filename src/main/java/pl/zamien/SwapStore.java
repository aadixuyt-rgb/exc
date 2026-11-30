package pl.zamien;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Arm;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Pamieta, w ktorym slocie lezy zamieniony przedmiot, i idzie za nim po ekwipunku.
 * Zapis w config/zamien.json.
 */
public final class SwapStore {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("zamien.json");
    private static final Gson GSON = new Gson();
    /** slot -> opis przedmiotu */
    private static final Map<Integer, String> SWAPPED = new HashMap<>();
    /** Zawartosc ekwipunku z poprzedniego ticku */
    private static String[] previous;

    private SwapStore() {}

    /** Typ + nazwa + enchanty. Wytrzymalosc pomijamy, zeby tekstura nie znikala po uzyciu. */
    private static String key(ItemStack stack) {
        if (stack.isEmpty()) return "";
        Text name = stack.get(DataComponentTypes.CUSTOM_NAME);
        String enchants = stack.getEnchantments().getEnchantmentEntries().stream()
                .map(e -> e.getKey().getIdAsString() + ":" + e.getIntValue())
                .sorted()
                .collect(Collectors.joining(","));
        return Registries.ITEM.getId(stack.getItem())
                + "|" + (name == null ? "" : name.getString())
                + "|" + enchants;
    }

    public static boolean isSwapped(PlayerEntity player, ItemStack stack, ModelTransformationMode mode) {
        if (SWAPPED.isEmpty() || stack.isEmpty()) return false;
        PlayerInventory inventory = player.getInventory();

        // Dokladnie ten egzemplarz, ktory lezy w moim ekwipunku
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getStack(slot) == stack) {
                return key(stack).equals(SWAPPED.get(slot));
            }
        }

        // Widok z pierwszej osoby moze przez chwile trzymac starsza kopie przedmiotu
        boolean right = mode == ModelTransformationMode.FIRST_PERSON_RIGHT_HAND;
        boolean left = mode == ModelTransformationMode.FIRST_PERSON_LEFT_HAND;
        if (!right && !left) return false;

        boolean mainHand = right == (player.getMainArm() == Arm.RIGHT);
        int slot = mainHand ? inventory.selectedSlot : PlayerInventory.OFF_HAND_SLOT;
        return key(stack).equals(SWAPPED.get(slot));
    }

    /** Co tick: jesli zamieniony przedmiot zostal przelozony, zapamietaj jego nowy slot. */
    public static void tick(PlayerEntity player) {
        if (player == null) {
            previous = null;
            return;
        }
        PlayerInventory inventory = player.getInventory();
        String[] current = new String[inventory.size()];
        for (int slot = 0; slot < current.length; slot++) {
            current[slot] = key(inventory.getStack(slot));
        }

        if (previous != null) {
            boolean changed = false;
            for (Map.Entry<Integer, String> entry : Map.copyOf(SWAPPED).entrySet()) {
                int from = entry.getKey();
                String wanted = entry.getValue();
                if (from < current.length && wanted.equals(current[from])) continue;

                // Szukamy slotu, w ktorym taki przedmiot wlasnie sie pojawil
                for (int to = 0; to < current.length; to++) {
                    if (wanted.equals(current[to]) && !wanted.equals(previous[to]) && !SWAPPED.containsKey(to)) {
                        SWAPPED.remove(from);
                        SWAPPED.put(to, wanted);
                        changed = true;
                        break;
                    }
                }
            }
            if (changed) save();
        }
        previous = current;
    }

    public static void add(PlayerEntity player) {
        int slot = player.getInventory().selectedSlot;
        SWAPPED.put(slot, key(player.getMainHandStack()));
        save();
    }

    public static void remove(PlayerEntity player) {
        SWAPPED.remove(player.getInventory().selectedSlot);
        save();
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Map<Integer, String> saved = GSON.fromJson(Files.readString(FILE),
                    new TypeToken<Map<Integer, String>>() {}.getType());
            if (saved != null) SWAPPED.putAll(saved);
        } catch (IOException | RuntimeException e) {
            System.err.println("[zamien] Nie mozna wczytac " + FILE + ": " + e);
        }
    }

    private static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(SWAPPED));
        } catch (IOException e) {
            System.err.println("[zamien] Nie mozna zapisac " + FILE + ": " + e);
        }
    }
}
