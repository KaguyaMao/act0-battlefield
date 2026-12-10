package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;

/** Bounded list codec shared by the formation DTOs: a hostile length prefix cannot allocate huge lists. */
final class NetLists {
   /** Generous bound for item snapshots (gun attachment NBT can be a few KB). */
   static final int MAX_SNBT_CHARS = 262144;

   private NetLists() {
   }

   static <T> void write(FriendlyByteBuf buf, List<T> list, BiConsumer<T, FriendlyByteBuf> encoder) {
      buf.writeVarInt(list.size());
      for (T item : list) {
         encoder.accept(item, buf);
      }
   }

   static <T> List<T> read(FriendlyByteBuf buf, int max, Function<FriendlyByteBuf, T> decoder) {
      int size = buf.readVarInt();
      if (size < 0 || size > max) {
         throw new IllegalArgumentException("list size " + size + " exceeds " + max);
      }

      List<T> out = new ArrayList<>(size);
      for (int i = 0; i < size; i++) {
         out.add(decoder.apply(buf));
      }

      return out;
   }
}
