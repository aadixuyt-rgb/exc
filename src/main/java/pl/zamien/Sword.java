package pl.zamien;

import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/** Tekstury mieczy do wyboru w GUI. */
public enum Sword {
    CZERWONY("exca", "czerwony", Formatting.RED),
    CZARNY("czarny", "czarny", Formatting.GRAY),
    NIEBIESKI("niebieski", "niebieski", Formatting.AQUA),
    ZIELONY("zielony", "zielony", Formatting.GREEN);

    public final Identifier model;
    public final String label;
    public final Formatting color;

    Sword(String model, String label, Formatting color) {
        this.model = Identifier.of("zamien", model);
        this.label = label;
        this.color = color;
    }
}
