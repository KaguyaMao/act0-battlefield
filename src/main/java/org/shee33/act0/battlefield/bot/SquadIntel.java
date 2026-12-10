package org.shee33.act0.battlefield.bot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class SquadIntel {
   public static final int TTL_TICKS = 40;
   public static final double POSITION_GRID_BLOCKS = 8.0;
   private final Map<UUID, SquadIntel.Contact> contacts = new HashMap<>();

   public void report(UUID enemyId, double x, double y, double z, long tick) {
      if (enemyId != null) {
         this.contacts.put(enemyId, new SquadIntel.Contact(enemyId, snapToGrid(x), snapToGrid(y), snapToGrid(z), tick + 40L));
      }
   }

   public Optional<SquadIntel.Contact> lookup(UUID enemyId, long tick) {
      SquadIntel.Contact contact = this.contacts.get(enemyId);
      return contact != null && contact.isActive(tick) ? Optional.of(contact) : Optional.empty();
   }

   public List<SquadIntel.Contact> active(long tick) {
      List<SquadIntel.Contact> out = new ArrayList<>();

      for (SquadIntel.Contact contact : this.contacts.values()) {
         if (contact.isActive(tick)) {
            out.add(contact);
         }
      }

      return out;
   }

   public int pruneExpired(long tick) {
      int before = this.contacts.size();
      this.contacts.entrySet().removeIf(e -> !e.getValue().isActive(tick));
      return before - this.contacts.size();
   }

   public int size() {
      return this.contacts.size();
   }

   public void clear() {
      this.contacts.clear();
   }

   public static double snapToGrid(double value) {
      return Math.floor(value / 8.0) * 8.0 + 4.0;
   }

   public record Contact(UUID enemyId, double x, double y, double z, long expiresAtTick) {
      public boolean isActive(long tick) {
         return tick < this.expiresAtTick;
      }
   }
}
