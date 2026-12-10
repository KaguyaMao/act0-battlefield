package org.shee33.act0.battlefield.core.arena;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.annotation.Nullable;

public record LoadoutPresetDef(
   String id,
   String displayName,
   Map<LoadoutSlot, String> slots,
   Map<LoadoutSlot, Integer> ammo,
   Map<LoadoutSlot, String> gunNbt,
   Map<LoadoutSlot, String> slotNames,
   LoadoutPresetDef.ArmorSet armor
) {
   public static final List<LoadoutSlot> PRESET_SLOTS = List.of(
      LoadoutSlot.PRIMARY, LoadoutSlot.SECONDARY, LoadoutSlot.MELEE, LoadoutSlot.GADGET_1, LoadoutSlot.GADGET_2, LoadoutSlot.GADGET_3
   );

   public LoadoutPresetDef {
      Objects.requireNonNull(id, "id must not be null");
      displayName = displayName == null ? "" : displayName.trim();
      Objects.requireNonNull(slots, "slots must not be null");
      Objects.requireNonNull(ammo, "ammo must not be null");
      Objects.requireNonNull(gunNbt, "gunNbt must not be null");
      Objects.requireNonNull(slotNames, "slotNames must not be null");
      armor = armor == null ? LoadoutPresetDef.ArmorSet.EMPTY : armor;
      slots = copyEnum(slots);
      ammo = copyEnum(ammo);
      gunNbt = copyEnum(gunNbt);
      slotNames = copyEnum(slotNames);
   }

   private static <K extends Enum<K>, V> Map<K, V> copyEnum(Map<K, V> src) {
      return src.isEmpty() ? Map.of() : Collections.unmodifiableMap(new EnumMap<>(src));
   }

   @Nullable
   public String slot(LoadoutSlot slot) {
      return this.slots.get(slot);
   }

   public int ammoOf(LoadoutSlot slot) {
      Integer a = this.ammo.get(slot);
      return a == null ? 0 : a;
   }

   public static boolean isWeaponSlot(LoadoutSlot slot) {
      return slot == LoadoutSlot.PRIMARY || slot == LoadoutSlot.SECONDARY;
   }

   public LoadoutPresetDef withSlot(LoadoutSlot slot, @Nullable String itemId) {
      Map<LoadoutSlot, String> nextSlots = new EnumMap<>(LoadoutSlot.class);
      nextSlots.putAll(this.slots);
      Map<LoadoutSlot, Integer> nextAmmo = new EnumMap<>(LoadoutSlot.class);
      nextAmmo.putAll(this.ammo);
      Map<LoadoutSlot, String> nextGunNbt = new EnumMap<>(LoadoutSlot.class);
      nextGunNbt.putAll(this.gunNbt);
      Map<LoadoutSlot, String> nextSlotNames = new EnumMap<>(LoadoutSlot.class);
      nextSlotNames.putAll(this.slotNames);
      if (itemId != null && !itemId.isBlank()) {
         nextSlots.put(slot, itemId.trim());
      } else {
         nextSlots.remove(slot);
         nextAmmo.remove(slot);
         nextGunNbt.remove(slot);
         nextSlotNames.remove(slot);
      }

      return new LoadoutPresetDef(this.id, this.displayName, nextSlots, nextAmmo, nextGunNbt, nextSlotNames, this.armor);
   }

   @Nullable
   public String gunNbtOf(LoadoutSlot slot) {
      return this.gunNbt.get(slot);
   }

   public LoadoutPresetDef withGunNbt(LoadoutSlot slot, @Nullable String snbt) {
      Map<LoadoutSlot, String> nextGunNbt = new EnumMap<>(LoadoutSlot.class);
      nextGunNbt.putAll(this.gunNbt);
      if (snbt != null && !snbt.isBlank()) {
         nextGunNbt.put(slot, snbt.trim());
      } else {
         nextGunNbt.remove(slot);
      }

      return new LoadoutPresetDef(this.id, this.displayName, this.slots, this.ammo, nextGunNbt, this.slotNames, this.armor);
   }

   @Nullable
   public String slotNameOf(LoadoutSlot slot) {
      return this.slotNames.get(slot);
   }

   public LoadoutPresetDef withSlotName(LoadoutSlot slot, @Nullable String descriptionId) {
      Map<LoadoutSlot, String> nextSlotNames = new EnumMap<>(LoadoutSlot.class);
      nextSlotNames.putAll(this.slotNames);
      if (descriptionId != null && !descriptionId.isBlank()) {
         nextSlotNames.put(slot, descriptionId.trim());
      } else {
         nextSlotNames.remove(slot);
      }

      return new LoadoutPresetDef(this.id, this.displayName, this.slots, this.ammo, this.gunNbt, nextSlotNames, this.armor);
   }

   public LoadoutPresetDef withAmmo(LoadoutSlot slot, int count) {
      if (!isWeaponSlot(slot)) {
         return this;
      }

      Map<LoadoutSlot, Integer> nextAmmo = new EnumMap<>(LoadoutSlot.class);
      nextAmmo.putAll(this.ammo);
      if (count <= 0) {
         nextAmmo.remove(slot);
      } else {
         nextAmmo.put(slot, count);
      }

      return new LoadoutPresetDef(this.id, this.displayName, this.slots, nextAmmo, this.gunNbt, this.slotNames, this.armor);
   }

   public LoadoutPresetDef withArmor(LoadoutPresetDef.ArmorSet newArmor) {
      return new LoadoutPresetDef(
         this.id, this.displayName, this.slots, this.ammo, this.gunNbt, this.slotNames, newArmor == null ? LoadoutPresetDef.ArmorSet.EMPTY : newArmor
      );
   }

   public LoadoutPresetDef withDisplayName(String newName) {
      String n = newName == null ? "" : newName.trim();
      return n.equals(this.displayName) ? this : new LoadoutPresetDef(this.id, n, this.slots, this.ammo, this.gunNbt, this.slotNames, this.armor);
   }

   public boolean isEmpty() {
      return this.slots.isEmpty() && this.gunNbt.isEmpty() && this.slotNames.isEmpty() && this.armor.isEmpty();
   }

   public record ArmorSet(@Nullable String helmet, @Nullable String chest, @Nullable String legs, @Nullable String boots) {
      public static final LoadoutPresetDef.ArmorSet EMPTY = new LoadoutPresetDef.ArmorSet(null, null, null, null);

      public static LoadoutPresetDef.ArmorSet of(@Nullable String helmet, @Nullable String chest, @Nullable String legs, @Nullable String boots) {
         return new LoadoutPresetDef.ArmorSet(blankToNull(helmet), blankToNull(chest), blankToNull(legs), blankToNull(boots));
      }

      public boolean isEmpty() {
         return this.helmet == null && this.chest == null && this.legs == null && this.boots == null;
      }

      @Nullable
      private static String blankToNull(@Nullable String s) {
         return s != null && !s.isBlank() ? s.trim() : null;
      }
   }
}
