package fr.amethyste.spawners.item;

import fr.amethyste.spawners.config.RandomDefinition;
import fr.amethyste.spawners.config.RarityDefinition;
import fr.amethyste.spawners.config.SpawnerConfig;
import fr.amethyste.spawners.config.SpawnerDefinition;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/** Construit les items (spawners et spawners aléatoires) à partir de la config. */
public class SpawnerItemFactory {

    private final SpawnerConfig config;
    private final NamespacedKey spawnerKey;
    private final NamespacedKey randomKey;

    public SpawnerItemFactory(JavaPlugin plugin, SpawnerConfig config) {
        this.config = config;
        this.spawnerKey = new NamespacedKey(plugin, "spawner_id");
        this.randomKey = new NamespacedKey(plugin, "random_id");
    }

    /** Clé utilisée à la fois sur l'item et sur le bloc spawner posé. */
    public NamespacedKey spawnerKey() {
        return spawnerKey;
    }

    public ItemStack create(SpawnerDefinition def) {
        return build(def.baseMaterial(), def.name(), def.rarityId(), def.itemModel(),
                def.customModelData(), def.lore(), spawnerKey, def.id());
    }

    public ItemStack createRandom(RandomDefinition def) {
        return build(def.baseMaterial(), def.name(), def.rarityId(), def.itemModel(),
                def.customModelData(), def.lore(), randomKey, def.id());
    }

    public String readSpawnerId(ItemStack item) {
        return read(item, spawnerKey);
    }

    public String readRandomId(ItemStack item) {
        return read(item, randomKey);
    }

    private String read(ItemStack item, NamespacedKey key) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    private ItemStack build(Material material, String name, String rarityId, String itemModel,
                            int customModelData, List<String> loreLines, NamespacedKey key, String id) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Text.parse(name));

        // Même ordre que les outils : en-tête de rareté (rareté + étoiles + décalage), puis description.
        List<Component> lore = new ArrayList<>();
        RarityDefinition rarity = config.rarity(rarityId);
        if (rarity != null) {
            for (String line : rarity.header()) lore.add(Text.parse(line));
        }
        for (String line : loreLines) lore.add(Text.parse(line));
        meta.lore(lore);

        if (rarity != null && !rarity.tooltipStyle().isEmpty()) {
            NamespacedKey style = NamespacedKey.fromString(rarity.tooltipStyle());
            if (style != null) meta.setTooltipStyle(style);
        }
        if (itemModel != null && !itemModel.isEmpty()) {
            NamespacedKey model = NamespacedKey.fromString(itemModel);
            if (model != null) meta.setItemModel(model);
        }
        if (customModelData > 0) {
            CustomModelDataComponent cmd = meta.getCustomModelDataComponent();
            cmd.setFloats(List.of((float) customModelData));
            meta.setCustomModelDataComponent(cmd);
        }

        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }
}
