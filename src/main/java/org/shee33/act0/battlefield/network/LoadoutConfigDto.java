package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record LoadoutConfigDto(List<String> mapNames, String mapName, String selectedClassId, String factionId, List<FactionPresetsDto> factions) {
   private static final int MAX_MAPS = 256;
   private static final int MAX_FACTIONS = 8;

   public void encode(FriendlyByteBuf buf) {
      buf.m_130130_(this.mapNames.size());

      for (String name : this.mapNames) {
         buf.m_130070_(name);
      }

      buf.m_130070_(this.mapName);
      buf.m_130070_(this.selectedClassId);
      buf.m_130070_(this.factionId);
      buf.m_130130_(this.factions.size());

      for (FactionPresetsDto f : this.factions) {
         f.encode(buf);
      }
   }

   public static LoadoutConfigDto decode(FriendlyByteBuf buf) {
      int mapCount = Math.max(0, Math.min(buf.m_130242_(), 256));
      List<String> mapNames = new ArrayList<>(mapCount);

      for (int i = 0; i < mapCount; i++) {
         mapNames.add(buf.m_130277_());
      }

      String mapName = buf.m_130277_();
      String selectedClassId = buf.m_130277_();
      String factionId = buf.m_130277_();
      int factionCount = Math.max(0, Math.min(buf.m_130242_(), 8));
      List<FactionPresetsDto> factions = new ArrayList<>(factionCount);

      for (int i = 0; i < factionCount; i++) {
         factions.add(FactionPresetsDto.decode(buf));
      }

      return new LoadoutConfigDto(mapNames, mapName, selectedClassId, factionId, factions);
   }

   public static LoadoutConfigDto empty() {
      return new LoadoutConfigDto(List.of(), "", "", "", List.of());
   }

   public boolean isEmpty() {
      return this.mapNames.isEmpty();
   }
}
