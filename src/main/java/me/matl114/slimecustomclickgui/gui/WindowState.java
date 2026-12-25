package me.matl114.slimecustomclickgui.gui;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;

/**
 * What is remembered between two openings of the GUI.
 *
 * @param bounds window position and size; empty = default size, centred
 * @param view   the selected sidebar entry
 * @param module key of the module shown in the drawer, or an empty string
 */
record WindowState(Optional<Bounds> bounds, String view, String module, List<String> favorites) {
    static final WindowState DEFAULT = new WindowState(Optional.empty(), "", "", List.of());

    record Bounds(int x, int y, int width, int height) {
        static final Codec<Bounds> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        Codec.INT.fieldOf("x").forGetter(Bounds::x),
                        Codec.INT.fieldOf("y").forGetter(Bounds::y),
                        Codec.INT.fieldOf("width").forGetter(Bounds::width),
                        Codec.INT.fieldOf("height").forGetter(Bounds::height))
                .apply(instance, Bounds::new));
    }

    private static final Codec<WindowState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Bounds.CODEC.optionalFieldOf("bounds").forGetter(WindowState::bounds),
                    Codec.STRING.optionalFieldOf("view", "").forGetter(WindowState::view),
                    Codec.STRING.optionalFieldOf("module", "").forGetter(WindowState::module),
                    Codec.STRING.listOf().optionalFieldOf("favorites", List.of()).forGetter(WindowState::favorites))
            .apply(instance, WindowState::new));

    static WindowState read(NbtCompound data) {
        return CODEC.parse(NbtOps.INSTANCE, data).result().orElse(DEFAULT);
    }

    NbtCompound write() {
        return (NbtCompound) CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow();
    }
}
