package pl.zamien;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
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
import java.util.UUID;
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
    /** wyrzucony przedmiot (UUID) -> opis przedmiotu */
    private static final Map<UUID, String> GROUND = new HashMap<>();
    private static final Path GROUND_FILE = FabricLoader.getInstance().getConfigDir().resolve("zamien_ziemia.json");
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

    /** Tekstura zmienia sie w rece, w ekwipunku i na ziemi - tylko dla wybranego przedmiotu. */
    public static boolean isSwapped(PlayerEntity player, LivingEntity holder, ItemStack stack,
                                    ModelTransformationMode mode) {
        if (stack.isEmpty()) return false;

        if (mode == ModelTransformationMode.GROUND) {
            // Tylko ten wyrzucony przedmiot, ktory zapamietalismy
            for (UUID id : GROUND.keySet()) {
                ItemEntity item = findItem(player, id);
                if (item != null && item.getStack() == stack) {
                    return key(stack).equals(GROUND.get(id));
                }
            }
            return false;
        }

        // Reka i ekwipunek: tylko moje przedmioty
        if (SWAPPED.isEmpty() || holder != player) return false;

        // Dokladnie ten egzemplarz, ktory lezy w moim ekwipunku
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getStack(slot) == stack) {
                String wanted = key(stack);
                if (wanted.equals(SWAPPED.get(slot))) return true;
                // Wlasnie przelozony tutaj, zanim tick() zapisal nowy slot
                return !SWAPPED.containsKey(slot)
                        && previous != null && !wanted.equals(previous[slot])
                        && isMoving(inventory, wanted);
            }
        }

        // Przedmiot przeciagany myszka
        if (mode == ModelTransformationMode.GUI) {
            return MinecraftClient.getInstance().currentScreen instanceof HandledScreen<?> screen
                    && screen.getScreenHandler().getCursorStack() == stack
                    && isMoving(inventory, key(stack));
        }

        // Widok z pierwszej osoby moze przez chwile trzymac starsza kopie przedmiotu
        boolean right = mode == ModelTransformationMode.FIRST_PERSON_RIGHT_HAND;
        boolean left = mode == ModelTransformationMode.FIRST_PERSON_LEFT_HAND;
        if (!right && !left) return false;

        boolean mainHand = right == (player.getMainArm() == Arm.RIGHT);
        int slot = mainHand ? inventory.selectedSlot : PlayerInventory.OFF_HAND_SLOT;
        return key(stack).equals(SWAPPED.get(slot));
    }

    /** Czy zamieniony przedmiot o takim opisie wlasnie opuscil swoj slot? */
    private static boolean isMoving(PlayerInventory inventory, String wanted) {
        for (Map.Entry<Integer, String> entry : SWAPPED.entrySet()) {
            if (entry.getValue().equals(wanted) && !wanted.equals(key(inventory.getStack(entry.getKey())))) {
                return true;
            }
        }
        return false;
    }

    private static ItemEntity findItem(PlayerEntity player, UUID id) {
        for (ItemEntity item : player.getWorld().getEntitiesByClass(
                ItemEntity.class, player.getBoundingBox().expand(128), e -> e.getUuid().equals(id))) {
            return item;
        }
        return null;
    }

    /** Zamieniony przedmiot zniknal z ekwipunku - sprawdzamy, czy wlasnie wypadl obok mnie. */
    private static boolean trackDrop(PlayerEntity player, String wanted) {
        for (Map.Entry<UUID, String> entry : GROUND.entrySet()) {
            if (entry.getValue().equals(wanted) && findItem(player, entry.getKey()) != null) return false;
        }
        for (ItemEntity item : player.getWorld().getEntitiesByClass(
                ItemEntity.class, player.getBoundingBox().expand(5), e -> e.age < 40)) {
            if (wanted.equals(key(item.getStack()))) {
                GROUND.values().removeIf(wanted::equals);
                GROUND.put(item.getUuid(), wanted);
                return true;
            }
        }
        return false;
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
                boolean moved = false;
                for (int to = 0; to < current.length; to++) {
                    if (wanted.equals(current[to]) && !wanted.equals(previous[to]) && !SWAPPED.containsKey(to)) {
                        SWAPPED.remove(from);
                        SWAPPED.put(to, wanted);
                        changed = true;
                        moved = true;
                        break;
                    }
                }
                if (!moved && trackDrop(player, wanted)) changed = true;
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
        String removed = SWAPPED.remove(player.getInventory().selectedSlot);
        if (removed != null) GROUND.values().removeIf(removed::equals);
        save();
    }

    public static void load() {
        read(FILE, new TypeToken<Map<Integer, String>>() {}, SWAPPED);
        read(GROUND_FILE, new TypeToken<Map<UUID, String>>() {}, GROUND);
    }

    private static <K> void read(Path file, TypeToken<Map<K, String>> type, Map<K, String> target) {
        if (!Files.exists(file)) return;
        try {
            Map<K, String> saved = GSON.fromJson(Files.readString(file), type.getType());
            if (saved != null) target.putAll(saved);
        } catch (IOException | RuntimeException e) {
            System.err.println("[zamien] Nie mozna wczytac " + file + ": " + e);
        }
    }

    private static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(SWAPPED));
            Files.writeString(GROUND_FILE, GSON.toJson(GROUND));
        } catch (IOException e) {
            System.err.println("[zamien] Nie mozna zapisac " + FILE + ": " + e);
        }
    }
}
