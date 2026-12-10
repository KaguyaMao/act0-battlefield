package org.shee33.act0.battlefield.formation;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import javax.annotation.Nullable;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.FactionNames;

/**
 * A formation (编制): a named order of battle that one side fields for a whole match.
 *
 * <p>Follows Espetro's split between the formation id (file name) and {@code factionId}
 * (the country/organisation it belongs to). The second side to vote may not pick a formation
 * with the same {@code factionId} as the first side's result (exact string comparison).
 *
 * @param id          file name without {@code .json}; {@code [a-z0-9_-]}
 * @param name        full display name (≤ {@link #MAX_NAME_LENGTH})
 * @param shortName   HUD/scoreboard name (≤ {@link FactionNames#MAX_LENGTH}); falls back to a cut of {@code name}
 * @param description shown on the vote card
 * @param factionId   affiliation used for the same-faction exclusion; never blank
 * @param color       RGB 0xRRGGBB accent colour of cards and banners
 * @param icon        short text/emoji badge shown on cards
 * @param image       optional texture resource location for the vote card; blank = none
 * @param maps        arena keys this formation may appear on; empty = every map
 * @param sides       match sides that may field it; empty = both (Breakthrough: ALPHA attacks)
 * @param classes     classes in display order; at least one
 */
public record FormationDef(
   String id,
   String name,
   String shortName,
   String description,
   String factionId,
   int color,
   String icon,
   String image,
   Set<String> maps,
   Set<Faction> sides,
   List<FormationClassDef> classes
) {
   public static final int MAX_NAME_LENGTH = 32;
   public static final int DEFAULT_COLOR = 0x5B8BD9;

   public FormationDef {
      Objects.requireNonNull(id, "id");
      id = id.trim();
      name = name == null ? "" : name.trim();
      shortName = shortName == null || shortName.isBlank() ? cut(name, FactionNames.MAX_LENGTH) : shortName.trim();
      description = description == null ? "" : description.trim();
      factionId = factionId == null ? "" : factionId;
      color = color & 0xFFFFFF;
      icon = icon == null ? "" : icon.trim();
      image = image == null ? "" : image.trim();
      // Keep insertion/ordinal order so JSON written back is stable between saves.
      maps = maps == null ? Set.of() : Collections.unmodifiableSet(new LinkedHashSet<>(maps));
      sides = sides == null || sides.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(sides));
      classes = classes == null ? List.of() : List.copyOf(classes);
   }

   @Nullable
   public FormationClassDef classDef(@Nullable String classId) {
      if (classId == null) {
         return null;
      }

      for (FormationClassDef def : this.classes) {
         if (def.id().equals(classId)) {
            return def;
         }
      }

      return null;
   }

   /** Whether this formation may appear on the given arena (map) key. */
   public boolean allowsMap(@Nullable String arenaKey) {
      return this.maps.isEmpty() || arenaKey != null && this.maps.contains(arenaKey);
   }

   public boolean allowsSide(Faction side) {
      return this.sides.isEmpty() || this.sides.contains(side);
   }

   /** Same affiliation in Espetro's sense: exact, case-sensitive {@code faction_id} match. */
   public boolean sameFactionAs(@Nullable FormationDef other) {
      return other != null && this.factionId.equals(other.factionId);
   }

   public FormationDef withId(String newId) {
      return new FormationDef(newId, this.name, this.shortName, this.description, this.factionId, this.color, this.icon, this.image, this.maps, this.sides, this.classes);
   }

   public FormationDef withClasses(List<FormationClassDef> newClasses) {
      return new FormationDef(this.id, this.name, this.shortName, this.description, this.factionId, this.color, this.icon, this.image, this.maps, this.sides, newClasses);
   }

   public static String cut(String text, int maxLength) {
      if (text == null) {
         return "";
      }

      String trimmed = text.trim();
      return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
   }
}
