package org.shee33.act0.battlefield.formation;

import java.util.function.Function;
import javax.annotation.Nullable;

/**
 * Per-side and per-squad class caps (Espetro's {@code maxPlayers} / {@code max_per_squad}).
 *
 * <p>Counts passed in must exclude the asking player, so a player already in a class can always
 * keep it and re-selecting it is never refused.
 */
public final class ClassLimits {
   private ClassLimits() {
   }

   /**
    * @param selectable  whether the player may take this class now
    * @param sideCount   players of the side in this class (excluding the asking player)
    * @param squadCount  players of the asking player's squad in this class (excluding them); 0 without squad
    * @param reason      short refusal reason, empty when selectable
    */
   public record Availability(boolean selectable, int sideCount, int squadCount, String reason) {
   }

   public static Availability check(FormationClassDef def, int sideCount, int squadCount, boolean inSquad) {
      if (def.maxPlayers() > 0 && sideCount >= def.maxPlayers()) {
         return new Availability(false, sideCount, squadCount, "本方已满 " + def.maxPlayers() + " 人");
      }

      if (inSquad && def.maxPerSquad() > 0 && squadCount >= def.maxPerSquad()) {
         return new Availability(false, sideCount, squadCount, "本小队已满 " + def.maxPerSquad() + " 人");
      }

      return new Availability(true, sideCount, squadCount, "");
   }

   /**
    * The class a player ends up in: the preferred one when it is in the formation and has room,
    * otherwise the first class with room in formation order. Validation guarantees at least one
    * unlimited class, so the result is only null for an invalid (empty) formation.
    */
   @Nullable
   public static FormationClassDef assign(FormationDef formation, @Nullable String preferredClassId, Function<FormationClassDef, Availability> availability) {
      FormationClassDef preferred = formation.classDef(preferredClassId);
      if (preferred != null && availability.apply(preferred).selectable()) {
         return preferred;
      }

      for (FormationClassDef def : formation.classes()) {
         if (availability.apply(def).selectable()) {
            return def;
         }
      }

      return formation.classes().isEmpty() ? null : formation.classes().get(formation.classes().size() - 1);
   }
}
