package me.matl114.slimecustomclickgui.gui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import me.matl114.gui.FilterService;
import me.matl114.hacks.api.BaseModule;
import me.matl114.hacks.api.ModuleGroup;
import me.matl114.hacks.modules.HackModules;
import me.matl114.hacks.modules.task.ClickGui;
import me.matl114.managers.config.FlagRef;
import me.matl114.utils.ChatUtils;
import net.minecraft.text.Text;

/** The modules that can be shown, by group, with the user's favourites and the search over them. */
final class ModuleCatalog {
    /** One module; {@code flag} is null when the module cannot be switched on and off. */
    record Entry(BaseModule module, String key, Text name, List<Text> description, Text summary, FlagRef flag) {
        boolean enabled() {
            return this.flag != null && this.flag.get();
        }
    }

    record Section(Text title, List<Entry> entries) {
        long enabledCount() {
            return this.entries.stream().filter(Entry::enabled).count();
        }
    }

    private final Map<String, Section> groups = new LinkedHashMap<>();
    private final Set<String> favorites;

    ModuleCatalog(ClickGui clickGui, Collection<String> favorites) {
        this.favorites = new LinkedHashSet<>(favorites);
        for (String id : clickGui.getModules()) {
            ModuleGroup group = HackModules.getModuleGroup(id);
            if (group == null) continue;
            List<Entry> entries =
                    clickGui.getShowModuleList(group).map(module -> entry(clickGui, module)).toList();
            if (entries.isEmpty()) continue;
            this.groups.put(id, new Section(
                    Text.translatableWithFallback("widget.click-gui.module-group-name." + id, id), entries));
        }
    }

    private static Entry entry(ClickGui clickGui, BaseModule module) {
        String key = clickGui.getSliderMetaKey(module);
        List<Text> description =
                ChatUtils.parseTooltipsTranslation("widget.click-gui.module-name." + key + ".tooltips", "");
        int settings = module.getEditableConfig().size();
        Text summary;
        if (!description.isEmpty()) {
            summary = Text.literal(description.stream().map(Text::getString).collect(Collectors.joining(" ")));
        } else if (settings > 0) {
            summary = Text.translatable("custom-gui.card.settings", settings);
        } else {
            // Shown only because the module adds widgets of its own.
            summary = Text.translatable("custom-gui.card.panel");
        }
        return new Entry(module, key, clickGui.getModuleName(module), description, summary, module.getBindFlag());
    }

    Map<String, Section> groups() {
        return this.groups;
    }

    Entry find(String key) {
        for (Section section : this.groups.values()) {
            for (Entry entry : section.entries()) if (entry.key().equals(key)) return entry;
        }
        return null;
    }

    boolean isFavorite(Entry entry) {
        return this.favorites.contains(entry.key());
    }

    void toggleFavorite(Entry entry) {
        if (!this.favorites.remove(entry.key())) this.favorites.add(entry.key());
    }

    List<String> favorites() {
        return List.copyOf(this.favorites);
    }

    /** Every group reduced to the entries that match; groups without a match are left out. */
    List<Section> filtered(Predicate<Entry> filter) {
        List<Section> result = new ArrayList<>();
        for (Section section : this.groups.values()) {
            List<Entry> entries = section.entries().stream().filter(filter).toList();
            if (!entries.isEmpty()) result.add(new Section(section.title(), entries));
        }
        return result;
    }

    /** Modules whose name matches first (pinyin included), then those whose description or settings match. */
    List<Section> search(String query) {
        String lower = query.toLowerCase(Locale.ROOT);
        List<Entry> byName = new ArrayList<>();
        List<Entry> byContent = new ArrayList<>();
        for (Section section : this.groups.values()) {
            for (Entry entry : section.entries()) {
                if (FilterService.nameMatch(entry.name().getString(), query)
                        || FilterService.nameMatch(entry.module().getName(), query)) {
                    byName.add(entry);
                } else if (entry.summary().getString().toLowerCase(Locale.ROOT).contains(lower)
                        || entry.module().getEditableConfig().stream().anyMatch(config -> ChatUtils.parseTranslation(
                                config.keyName()).toLowerCase(Locale.ROOT).contains(lower))) {
                    byContent.add(entry);
                }
            }
        }
        List<Section> result = new ArrayList<>();
        if (!byName.isEmpty()) result.add(new Section(Text.translatable("custom-gui.search.by-name"), byName));
        if (!byContent.isEmpty()) result.add(new Section(Text.translatable("custom-gui.search.by-content"), byContent));
        return result;
    }
}
