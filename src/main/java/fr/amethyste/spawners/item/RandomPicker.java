package fr.amethyste.spawners.item;

import fr.amethyste.spawners.config.SpawnerConfig;
import fr.amethyste.spawners.config.SpawnerDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Tirage pondéré d'un spawner dans un pool ("all" ou une rareté). */
public class RandomPicker {

    private final SpawnerConfig config;

    public RandomPicker(SpawnerConfig config) {
        this.config = config;
    }

    /** Renvoie null si aucun spawner n'est tirable dans ce pool. */
    public SpawnerDefinition pick(String pool) {
        List<SpawnerDefinition> candidates = new ArrayList<>();
        int total = 0;
        for (SpawnerDefinition def : config.spawners().values()) {
            if (def.weight() <= 0) continue;
            if (!pool.equalsIgnoreCase("all") && !def.rarityId().equalsIgnoreCase(pool)) continue;
            candidates.add(def);
            total += def.weight();
        }
        if (candidates.isEmpty()) return null;

        int roll = ThreadLocalRandom.current().nextInt(total);
        for (SpawnerDefinition def : candidates) {
            roll -= def.weight();
            if (roll < 0) return def;
        }
        return candidates.get(candidates.size() - 1);
    }
}
