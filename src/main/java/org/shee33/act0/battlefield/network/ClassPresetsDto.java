package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record ClassPresetsDto(String classId, String selectedPresetId, List<LoadoutPresetPreviewDto> presets) {
   private static final int MAX_PRESETS = 64;

   public void encode(FriendlyByteBuf buf) {
      buf.m_130070_(this.classId);
      buf.m_130070_(this.selectedPresetId);
      buf.m_130130_(this.presets.size());

      for (LoadoutPresetPreviewDto p : this.presets) {
         p.encode(buf);
      }
   }

   public static ClassPresetsDto decode(FriendlyByteBuf buf) {
      String classId = buf.m_130277_();
      String selectedPresetId = buf.m_130277_();
      int n = Math.max(0, Math.min(buf.m_130242_(), 64));
      List<LoadoutPresetPreviewDto> presets = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         presets.add(LoadoutPresetPreviewDto.decode(buf));
      }

      return new ClassPresetsDto(classId, selectedPresetId, presets);
   }
}
