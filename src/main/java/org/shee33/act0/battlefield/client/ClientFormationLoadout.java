package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import org.shee33.act0.battlefield.network.FormationLoadoutDto;

/** Client copy of the viewer's formation classes, head-counts and per-slot picks. */
public final class ClientFormationLoadout {
   @Nullable
   private static volatile FormationLoadoutDto loadout;

   private ClientFormationLoadout() {
   }

   public static void accept(FormationLoadoutDto dto) {
      loadout = dto.active() ? dto : null;
      FormationScreens.onLoadoutChanged();
   }

   /** Null when the viewer's side has no formation (legacy presets apply). */
   @Nullable
   public static FormationLoadoutDto current() {
      return loadout;
   }

   @Nullable
   public static FormationLoadoutDto.ClassView classView(@Nullable String classId) {
      FormationLoadoutDto dto = loadout;
      if (dto == null || classId == null) {
         return null;
      }

      for (FormationLoadoutDto.ClassView view : dto.classes()) {
         if (view.id().equals(classId)) {
            return view;
         }
      }

      return null;
   }

   public static void clear() {
      loadout = null;
   }
}
