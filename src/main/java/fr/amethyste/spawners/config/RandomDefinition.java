package fr.amethyste.spawners.config;

import org.bukkit.Material;

import java.util.List;

/** Un item "spawner aléatoire" : tire un spawner dans un pool ("all" ou une rareté). */
public record RandomDefinition(
        String id,
        String pool,
        String name,
        String rarityId,
        Material baseMaterial,
        String itemModel,
        int customModelData,
        String emptyMessage,
        List<String> lore
) {}
