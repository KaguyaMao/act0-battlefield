package org.shee33.act0.battlefield.client;

import java.util.List;

public final class ClientHud {
   private static volatile boolean show = false;
   private static volatile String title = "";
   private static volatile List<String> lines = List.of();

   private ClientHud() {
   }

   public static void accept(boolean show, String title, List<String> lines) {
      ClientHud.show = show;
      ClientHud.title = title != null ? title : "";
      ClientHud.lines = lines != null ? lines : List.of();
   }

   public static boolean isShown() {
      return show;
   }

   public static String title() {
      return title;
   }

   public static List<String> lines() {
      return lines;
   }
}
