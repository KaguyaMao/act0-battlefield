package org.shee33.act0.battlefield.formation;

import java.util.List;
import javax.annotation.Nullable;

/**
 * The items a class may carry in one loadout slot.
 *
 * @param options          pickable items in display order; may be empty only when {@code optional}
 * @param defaultOptionId  option used when the player has made no (valid) pick; blank means the first option,
 *                         or nothing when the pool is optional and empty
 * @param optional         true when the player may leave the slot empty ("无")
 */
public record SlotPool(List<SlotOption> options, String defaultOptionId, boolean optional) {
   public static final SlotPool EMPTY = new SlotPool(List.of(), "", true);

   public SlotPool {
      options = options == null ? List.of() : List.copyOf(options);
      defaultOptionId = defaultOptionId == null ? "" : defaultOptionId.trim();
   }

   public boolean isEmpty() {
      return this.options.isEmpty();
   }

   @Nullable
   public SlotOption option(@Nullable String optionId) {
      if (optionId == null || optionId.isBlank()) {
         return null;
      }

      for (SlotOption option : this.options) {
         if (option.id().equals(optionId)) {
            return option;
         }
      }

      return null;
   }

   /** The option a player without a valid pick receives; null means the slot stays empty. */
   @Nullable
   public SlotOption defaultOption() {
      SlotOption configured = this.option(this.defaultOptionId);
      if (configured != null) {
         return configured;
      }

      return this.options.isEmpty() ? null : this.options.get(0);
   }

   public SlotPool withOptions(List<SlotOption> newOptions) {
      return new SlotPool(newOptions, this.defaultOptionId, this.optional);
   }

   public SlotPool withDefault(String optionId) {
      return new SlotPool(this.options, optionId, this.optional);
   }

   public SlotPool withOptional(boolean newOptional) {
      return new SlotPool(this.options, this.defaultOptionId, newOptional);
   }
}
