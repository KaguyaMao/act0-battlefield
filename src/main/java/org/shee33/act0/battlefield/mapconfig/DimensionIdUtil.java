package org.shee33.act0.battlefield.mapconfig;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import org.shee33.act0.battlefield.Act0Battlefield;

/**
 * 确定性的战场维度 ID 生成与校验工具（对齐 Espetro DimensionIdUtil）。
 */
public final class DimensionIdUtil {
   public static final String NAMESPACE = Act0Battlefield.MODID;
   public static final String RESERVED_EDIT_PATH = "edit";

   private DimensionIdUtil() {
   }

   public static ResourceLocation generate(String mapFolderName) {
      String slug = PathSafety.slugify(mapFolderName);
      if (slug.isEmpty() || RESERVED_EDIT_PATH.equals(slug)) {
         slug = "map_" + PathSafety.stableShortHash(mapFolderName);
      }

      return new ResourceLocation(NAMESPACE, slug);
   }

   public static Optional<String> validateManualId(String raw, @Nullable Set<String> alreadyUsed) {
      if (raw == null || raw.isBlank()) {
         return Optional.of("dimension_id 为空");
      }

      String id = raw.trim().toLowerCase(Locale.ROOT);
      ResourceLocation rl = ResourceLocation.tryParse(id);
      if (rl == null) {
         return Optional.of("dimension_id 不是合法 ResourceLocation: " + raw);
      }

      String ns = rl.getNamespace();
      if ("minecraft".equals(ns) || "forge".equals(ns)) {
         return Optional.of("dimension_id 不得使用 minecraft/forge 命名空间: " + raw);
      }

      if (NAMESPACE.equals(ns) && RESERVED_EDIT_PATH.equals(rl.getPath())) {
         return Optional.of("dimension_id 不得占用保留的编辑维度: " + rl);
      }

      if (alreadyUsed != null && alreadyUsed.contains(rl.toString())) {
         return Optional.of("dimension_id 冲突: " + rl);
      }

      return Optional.empty();
   }

   @Nullable
   public static ResourceLocation parseOrNull(@Nullable String raw) {
      if (raw == null || raw.isBlank()) {
         return null;
      }

      return ResourceLocation.tryParse(raw.trim().toLowerCase(Locale.ROOT));
   }
}
