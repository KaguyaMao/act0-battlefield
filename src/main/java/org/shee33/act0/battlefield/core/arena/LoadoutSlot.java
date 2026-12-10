package org.shee33.act0.battlefield.core.arena;

import java.util.List;
import javax.annotation.Nullable;

public enum LoadoutSlot {
   PRIMARY("primary", "主武器", 0),
   SECONDARY("secondary", "副武器", 1),
   MELEE("melee", "近战", 2),
   GADGET_1("gadget1", "道具1", 3),
   GADGET_2("gadget2", "道具2", 4),
   GADGET_3("gadget3", "道具3", 5);

   private final String id;
   private final String displayName;
   private final int hotbarIndex;

   LoadoutSlot(String id, String displayName, int hotbarIndex) {
      this.id = id;
      this.displayName = displayName;
      this.hotbarIndex = hotbarIndex;
   }

   public String id() {
      return this.id;
   }

   public String displayName() {
      return this.displayName;
   }

   public int hotbarIndex() {
      return this.hotbarIndex;
   }

   public boolean isGadget() {
      return this == GADGET_1 || this == GADGET_2 || this == GADGET_3;
   }

   public boolean isWeapon() {
      return !this.isGadget();
   }

   public static List<LoadoutSlot> gadgetSlots() {
      return List.of(GADGET_1, GADGET_2, GADGET_3);
   }

   @Nullable
   public static LoadoutSlot byId(@Nullable String id) {
      if (id == null) {
         return null;
      }

      for (LoadoutSlot slot : values()) {
         if (slot.id.equalsIgnoreCase(id)) {
            return slot;
         }
      }

      return null;
   }

   @Nullable
   public static LoadoutSlot byHotbarIndex(int index) {
      for (LoadoutSlot slot : values()) {
         if (slot.hotbarIndex == index) {
            return slot;
         }
      }

      return null;
   }
}
