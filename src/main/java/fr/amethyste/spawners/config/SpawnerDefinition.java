package fr.amethyste.spawners.config;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.util.List;

/** Un spawner obtenable, tel que défini dans la section "spawners" de la config. */
public record SpawnerDefinition(
        String id,
        EntityType entity,
        String name,
        String rarityId,
        int weight,
        Material baseMaterial,
        String itemModel,
        int customModelData,
        List<String> lore
) {}
