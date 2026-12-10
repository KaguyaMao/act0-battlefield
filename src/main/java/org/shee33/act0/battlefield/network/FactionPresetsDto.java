package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record FactionPresetsDto(String factionId, List<ClassPresetsDto> classes) {
   private static final int MAX_CLASSES = 16;

   public void encode(FriendlyByteBuf buf) {
      buf.m_130070_(this.factionId);
      buf.m_130130_(this.classes.size());

      for (ClassPresetsDto c : this.classes) {
         c.encode(buf);
      }
   }

   public static FactionPresetsDto decode(FriendlyByteBuf buf) {
      String factionId = buf.m_130277_();
      int n = Math.max(0, Math.min(buf.m_130242_(), 16));
      List<ClassPresetsDto> classes = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         classes.add(ClassPresetsDto.decode(buf));
      }

      return new FactionPresetsDto(factionId, classes);
   }
}
