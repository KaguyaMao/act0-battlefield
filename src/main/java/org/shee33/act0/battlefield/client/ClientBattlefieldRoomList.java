package org.shee33.act0.battlefield.client;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import org.shee33.act0.battlefield.client.screen.BattlefieldRoomBrowserScreen;
import org.shee33.act0.battlefield.network.BattlefieldRoomDto;

public final class ClientBattlefieldRoomList {
   private static volatile List<BattlefieldRoomDto> rooms = List.of();
   private static final Set<String> favorites = new LinkedHashSet<>();

   private ClientBattlefieldRoomList() {
   }

   public static void accept(List<BattlefieldRoomDto> newRooms) {
      rooms = newRooms;
      if (Minecraft.m_91087_().f_91080_ instanceof BattlefieldRoomBrowserScreen screen) {
         screen.onRoomsUpdated();
      }
   }

   public static void openBrowser() {
      Minecraft mc = Minecraft.m_91087_();
      if (!(mc.f_91080_ instanceof BattlefieldRoomBrowserScreen)) {
         mc.m_91152_(new BattlefieldRoomBrowserScreen());
      }
   }

   public static List<BattlefieldRoomDto> rooms() {
      return rooms;
   }

   public static boolean isFavorite(String roomKey) {
      return favorites.contains(roomKey);
   }

   public static void toggleFavorite(String roomKey) {
      if (!favorites.remove(roomKey)) {
         favorites.add(roomKey);
      }
   }
}
