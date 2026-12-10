package org.shee33.act0.battlefield.formation;

import java.util.Objects;
import javax.annotation.Nullable;

/**
 * One item a player may pick for a class slot (BF4 "customize" entry).
 *
 * <p>Meaning of {@code itemId} depends on the slot, matching the legacy preset format:
 * weapon slots (primary/secondary) hold a TaCZ gun id such as {@code tacz:ak47};
 * every other slot holds an item registry id.
 *
 * @param id     stable key inside its pool; stored in player picks, so renaming it resets those picks
 * @param itemId TaCZ gun id (weapon slots) or item registry id (other slots); never blank
 * @param label  optional display text or translation key; blank means "use the item's own name"
 * @param ammo   virtual (dummy) ammo for TaCZ guns, in rounds; 0 keeps the gun's own default
 * @param count  stack size for non-weapon items, 1..64; ignored for guns
 * @param nbt    optional SNBT snapshot: gun attachment data for guns, full ItemStack tag otherwise
 */
public record SlotOption(String id, String itemId, String label, int ammo, int count, @Nullable String nbt) {
   public static final int MAX_AMMO = 9999;
   public static final int MAX_COUNT = 64;

   public SlotOption {
      Objects.requireNonNull(id, "id");
      Objects.requireNonNull(itemId, "itemId");
      id = id.trim();
      itemId = itemId.trim();
      label = label == null ? "" : label.trim();
      nbt = nbt == null || nbt.isBlank() ? null : nbt.trim();
   }

   /** Name shown when the option has no explicit label. */
   public String displayLabelOr(String fallback) {
      return this.label.isEmpty() ? fallback : this.label;
   }

   public SlotOption withId(String newId) {
      return new SlotOption(newId, this.itemId, this.label, this.ammo, this.count, this.nbt);
   }

   public SlotOption withLabel(String newLabel) {
      return new SlotOption(this.id, this.itemId, newLabel, this.ammo, this.count, this.nbt);
   }

   public SlotOption withAmmo(int newAmmo) {
      return new SlotOption(this.id, this.itemId, this.label, newAmmo, this.count, this.nbt);
   }

   public SlotOption withCount(int newCount) {
      return new SlotOption(this.id, this.itemId, this.label, this.ammo, newCount, this.nbt);
   }
}
