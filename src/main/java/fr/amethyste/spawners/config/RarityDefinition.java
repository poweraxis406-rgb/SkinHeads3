package fr.amethyste.spawners.config;

import java.util.List;

/** Une rareté : lignes d'en-tête du lore (rareté + étoiles + décalage) et style de tooltip. */
public record RarityDefinition(String id, List<String> header, String tooltipStyle) {}
