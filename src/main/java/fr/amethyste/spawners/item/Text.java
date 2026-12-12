package fr.amethyste.spawners.item;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.lang.reflect.Method;

/**
 * Convertit un texte de config en Component.
 * - remplace les glyphes ItemsAdder (:nom:) si ItemsAdder est présent ;
 * - accepte les codes "&" (style de tes items) ou le MiniMessage ;
 * - désactive l'italique par défaut (on le remet avec &o dans les descriptions).
 */
public final class Text {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private static boolean glyphLookupDone;
    private static Method glyphMethod;

    private Text() {}

    public static Component parse(String raw) {
        String s = glyphs(raw == null ? "" : raw);
        Component c = s.indexOf('&') >= 0 ? LEGACY.deserialize(s) : MINI.deserialize(s);
        return c.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /** Remplace les :glyphes: ItemsAdder par leur caractère. Sans ItemsAdder, ne change rien. */
    public static String glyphs(String s) {
        if (!glyphLookupDone) {
            glyphLookupDone = true;
            try {
                Class<?> wrapper = Class.forName("dev.lone.itemsadder.api.FontImageWrapper");
                glyphMethod = wrapper.getMethod("replaceFontImages", String.class);
            } catch (Throwable ignored) {
                glyphMethod = null;
            }
        }
        if (glyphMethod == null || s.indexOf(':') < 0) return s;
        try {
            Object result = glyphMethod.invoke(null, s);
            return result == null ? s : result.toString();
        } catch (Throwable t) {
            return s;
        }
    }
}
