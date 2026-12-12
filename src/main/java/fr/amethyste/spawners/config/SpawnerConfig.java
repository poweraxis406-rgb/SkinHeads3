package fr.amethyste.spawners.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.LinkedHashMap;
import java.util.Map;

/** Lit config.yml et garde raretés, spawners et items aléatoires en mémoire. */
public class SpawnerConfig {

    private final JavaPlugin plugin;
    private final Map<String, RarityDefinition> rarities = new LinkedHashMap<>();
    private final Map<String, SpawnerDefinition> spawners = new LinkedHashMap<>();
    private final Map<String, RandomDefinition> randoms = new LinkedHashMap<>();

    public SpawnerConfig(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        rarities.clear();
        spawners.clear();
        randoms.clear();

        loadRarities();
        loadSpawners();
        loadRandoms();

        plugin.getLogger().info(rarities.size() + " raretés, " + spawners.size()
                + " spawners, " + randoms.size() + " spawners aléatoires chargés.");
    }

    private void loadRarities() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("rarities");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(id);
            if (s == null) continue;
            rarities.put(id, new RarityDefinition(
                    id,
                    s.getStringList("header"),
                    s.getString("tooltip-style", "")));
        }
    }

    private void loadSpawners() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("spawners");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(id);
            if (s == null) continue;

            EntityType entity = parseEntity(s.getString("entity", ""));
            if (entity == null) {
                plugin.getLogger().warning("Spawner " + id + " ignoré : type de mob invalide.");
                continue;
            }
            String rarity = s.getString("rarity", "");
            if (!rarities.containsKey(rarity)) {
                plugin.getLogger().warning("Spawner " + id + " ignoré : rareté inconnue '" + rarity + "'.");
                continue;
            }
            Material material = parseMaterial(s.getString("base-material", "SPAWNER"));
            if (material == null) {
                plugin.getLogger().warning("Spawner " + id + " ignoré : base-material invalide.");
                continue;
            }
            spawners.put(id, new SpawnerDefinition(
                    id, entity,
                    s.getString("name", id),
                    rarity,
                    s.getInt("weight", 1),
                    material,
                    s.getString("item-model", ""),
                    s.getInt("custom-model-data", 0),
                    s.getStringList("lore")));
        }
    }

    private void loadRandoms() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("random-spawners");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(id);
            if (s == null) continue;

            String rarity = s.getString("rarity", "");
            if (!rarities.containsKey(rarity)) {
                plugin.getLogger().warning("Aléatoire " + id + " ignoré : rareté inconnue '" + rarity + "'.");
                continue;
            }
            Material material = parseMaterial(s.getString("base-material", "PAPER"));
            if (material == null) {
                plugin.getLogger().warning("Aléatoire " + id + " ignoré : base-material invalide.");
                continue;
            }
            if (spawners.containsKey(id)) {
                plugin.getLogger().warning("Aléatoire " + id + " ignoré : même id qu'un spawner.");
                continue;
            }
            randoms.put(id, new RandomDefinition(
                    id,
                    s.getString("pool", "all"),
                    s.getString("name", id),
                    rarity,
                    material,
                    s.getString("item-model", ""),
                    s.getInt("custom-model-data", 0),
                    s.getString("empty-message", "&cAucun spawner disponible."),
                    s.getStringList("lore")));
        }
    }

    private static EntityType parseEntity(String raw) {
        try {
            return EntityType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Material parseMaterial(String raw) {
        return Material.matchMaterial(raw.trim());
    }

    public Map<String, SpawnerDefinition> spawners() { return spawners; }
    public Map<String, RandomDefinition> randoms() { return randoms; }
    public SpawnerDefinition spawner(String id) { return spawners.get(id); }
    public RandomDefinition random(String id) { return randoms.get(id); }
    public RarityDefinition rarity(String id) { return rarities.get(id); }
}
