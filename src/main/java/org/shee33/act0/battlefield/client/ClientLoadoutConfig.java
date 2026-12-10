package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import org.shee33.act0.battlefield.network.LoadoutConfigDto;

public final class ClientLoadoutConfig {
   @Nullable
   private static volatile LoadoutConfigDto config;

   public static void accept(LoadoutConfigDto dto) {
      config = dto;
   }

   @Nullable
   public static LoadoutConfigDto get() {
      return config;
   }

   public static void clear() {
      config = null;
   }

   private ClientLoadoutConfig() {
   }
}
