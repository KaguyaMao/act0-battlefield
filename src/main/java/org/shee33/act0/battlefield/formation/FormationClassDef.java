package org.shee33.act0.battlefield.formation;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;

/**
 * A class (兵种) defined by one formation.
 *
 * <p>Abilities such as revive or resupply are driven by the items a player holds, not by the class;
 * {@code role} only chooses the default icon and how bots fill the formation.
 *
 * @param id          key unique inside the formation ({@code [A-Za-z0-9_]}); stored in player picks
 * @param name        display name, e.g. "机枪手"
 * @param description one or two lines shown in the class list
 * @param icon        icon key; blank means the role's icon
 * @param role        base role used for the default icon and bot behaviour
 * @param maxPlayers  limit per side (whole team); 0 = unlimited
 * @param maxPerSquad limit per squad; 0 = unlimited
 * @param slots       item pool per loadout slot; missing slots are empty
 * @param armor       armour equipped on deploy (not player-customisable)
 */
public record FormationClassDef(
   String id,
   String name,
   String description,
   String icon,
   SoldierClass role,
   int maxPlayers,
   int maxPerSquad,
   Map<LoadoutSlot, SlotPool> slots,
   LoadoutPresetDef.ArmorSet armor
) {
   public FormationClassDef {
      Objects.requireNonNull(id, "id");
      id = id.trim();
      name = name == null ? "" : name.trim();
      description = description == null ? "" : description.trim();
      icon = icon == null ? "" : icon.trim();
      role = role == null ? SoldierClass.DEFAULT : role;
      armor = armor == null ? LoadoutPresetDef.ArmorSet.EMPTY : armor;
      slots = slots == null || slots.isEmpty() ? Map.of() : Collections.unmodifiableMap(new EnumMap<>(slots));
   }

   public SlotPool pool(LoadoutSlot slot) {
      SlotPool pool = this.slots.get(slot);
      return pool == null ? SlotPool.EMPTY : pool;
   }

   /** Icon key the client should draw: the explicit icon, else the role id. */
   public String effectiveIcon() {
      return this.icon.isEmpty() ? this.role.id() : this.icon;
   }

   /** True when no slot offers any item, i.e. the class would deploy empty-handed. */
   public boolean hasNoItems() {
      for (SlotPool pool : this.slots.values()) {
         if (!pool.isEmpty()) {
            return false;
         }
      }

      return this.armor.isEmpty();
   }

   public FormationClassDef withSlot(LoadoutSlot slot, SlotPool pool) {
      Map<LoadoutSlot, SlotPool> next = new EnumMap<>(LoadoutSlot.class);
      next.putAll(this.slots);
      if (pool == null || pool.isEmpty() && pool.defaultOptionId().isEmpty()) {
         next.remove(slot);
      } else {
         next.put(slot, pool);
      }

      return new FormationClassDef(this.id, this.name, this.description, this.icon, this.role, this.maxPlayers, this.maxPerSquad, next, this.armor);
   }
}
