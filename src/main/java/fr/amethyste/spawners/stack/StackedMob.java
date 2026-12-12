package fr.amethyste.spawners.stack;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

/**
 * Une pile : un mob visible + la file des mobs suivants (leur état complet,
 * pour garder les variantes comme la couleur d'un mouton). Tout vit en mémoire.
 */
public class StackedMob {

    private final EntityType type;
    private Mob visible;
    private UUID visibleId;
    private final Deque<byte[]> queued = new ArrayDeque<>();

    public StackedMob(EntityType type, Mob visible) {
        this.type = type;
        setVisible(visible);
    }

    public EntityType type() { return type; }
    public Mob visible() { return visible; }
    public UUID visibleId() { return visibleId; }
    public Deque<byte[]> queued() { return queued; }

    public void setVisible(Mob mob) {
        this.visible = mob;
        this.visibleId = mob.getUniqueId();
    }

    /** Nombre total de mobs dans la pile, visible compris. */
    public int count() {
        return 1 + queued.size();
    }
}
