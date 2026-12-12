package fr.amethyste.spawners;

import fr.amethyste.spawners.command.SpawnersCommand;
import fr.amethyste.spawners.config.SpawnerConfig;
import fr.amethyste.spawners.engine.SpawnEngine;
import fr.amethyste.spawners.item.RandomPicker;
import fr.amethyste.spawners.item.SpawnerItemFactory;
import fr.amethyste.spawners.listener.RandomSpawnerListener;
import fr.amethyste.spawners.listener.SpawnerListener;
import fr.amethyste.spawners.listener.StackListener;
import fr.amethyste.spawners.stack.StackManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class AmethysteSpawners extends JavaPlugin {

    private StackManager stacks;
    private SpawnEngine engine;

    @Override
    public void onEnable() {
        SpawnerConfig config = new SpawnerConfig(this);
        config.load();

        SpawnerItemFactory items = new SpawnerItemFactory(this, config);
        RandomPicker picker = new RandomPicker(config);
        stacks = new StackManager(this);

        getServer().getPluginManager().registerEvents(new SpawnerListener(config, items), this);
        getServer().getPluginManager().registerEvents(new RandomSpawnerListener(config, items, picker), this);
        getServer().getPluginManager().registerEvents(new StackListener(stacks), this);

        PluginCommand command = getCommand("spawners");
        if (command != null) {
            SpawnersCommand executor = new SpawnersCommand(config, items);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        engine = new SpawnEngine(this, stacks);
        engine.start();
    }

    @Override
    public void onDisable() {
        if (engine != null) engine.stop();
        // Les piles ne survivent pas à un arrêt : on retire tous les mobs sans IA.
        if (stacks != null) stacks.destroyAll();
    }
}
