package org.shee33.act0.battlefield.formation;

import java.nio.charset.StandardCharsets;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;

/**
 * Upper bound on the bytes a formation takes in the loadout sync packet
 * ({@code FormationLoadoutDto}), so validation can refuse formations that could not be sent.
 *
 * <p>Minecraft 1.20.1 refuses clientbound custom payloads over 1,048,576 bytes
 * ({@code ClientboundCustomPayloadPacket}); a larger loadout would fail to encode and drop the
 * player. The budget leaves a quarter of that as margin.
 *
 * <p>The bound mirrors the encoder field by field: every string costs its UTF-8 bytes plus a
 * VarInt length prefix (at most 5 bytes), every VarInt at most 5 bytes, a boolean 1, an int 4.
 * Values chosen per viewer (counts, refusal reason, picked option) use their largest form.
 */
public final class FormationPayloadBudget {
   /** Minecraft 1.20.1 clientbound custom payload limit in bytes. */
   public static final int CLIENTBOUND_PAYLOAD_LIMIT = 1_048_576;
   /** Budget for one formation's loadout snapshot (768 KiB). */
   public static final int MAX_LOADOUT_BYTES = 786_432;
   private static final int VARINT_MAX = 5;
   private static final int INT_BYTES = 4;
   private static final int BOOLEAN_BYTES = 1;
   /** Longest refusal reason {@link ClassLimits} produces, in UTF-8 bytes, rounded up. */
   private static final int REASON_MAX_BYTES = 64;

   private FormationPayloadBudget() {
   }

   /** Worst-case encoded size of the formation's loadout snapshot for any viewer. */
   public static long estimateLoadoutBytes(FormationDef def) {
      long longestClassId = 0;
      for (FormationClassDef classDef : def.classes()) {
         longestClassId = Math.max(longestClassId, utf8(classDef.id()));
      }

      long total = BOOLEAN_BYTES + string(def.id()) + string(def.name()) + INT_BYTES + longestClassId + VARINT_MAX + VARINT_MAX;
      for (FormationClassDef classDef : def.classes()) {
         total += classBytes(classDef);
      }

      return total;
   }

   private static long classBytes(FormationClassDef classDef) {
      long total = string(classDef.id()) + string(classDef.name()) + string(classDef.description());
      total += string(classDef.role().id()) + string(classDef.effectiveIcon());
      total += 4L * VARINT_MAX + BOOLEAN_BYTES + REASON_MAX_BYTES + VARINT_MAX;
      LoadoutPresetDef.ArmorSet armor = classDef.armor();
      total += VARINT_MAX + string(armor.helmet()) + string(armor.chest()) + string(armor.legs()) + string(armor.boots());
      total += VARINT_MAX;
      for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
         SlotPool pool = classDef.pool(slot);
         if (!pool.isEmpty()) {
            total += slotBytes(slot, pool);
         }
      }

      return total;
   }

   private static long slotBytes(LoadoutSlot slot, SlotPool pool) {
      long longestOptionId = 0;
      long options = 0;
      for (SlotOption option : pool.options()) {
         longestOptionId = Math.max(longestOptionId, utf8(option.id()));
         options += string(option.id()) + string(option.itemId()) + string(option.label());
         options += 2L * VARINT_MAX + string(option.nbt());
      }

      return string(slot.id()) + BOOLEAN_BYTES + longestOptionId + VARINT_MAX + VARINT_MAX + options;
   }

   private static long string(String value) {
      return utf8(value) + VARINT_MAX;
   }

   private static long utf8(String value) {
      return value == null ? 0 : value.getBytes(StandardCharsets.UTF_8).length;
   }
}
