package org.shee33.act0.battlefield.dimension;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.shee33.act0.battlefield.Act0Battlefield;
import org.shee33.act0.battlefield.mapconfig.ActiveMapConfig;
import org.shee33.act0.battlefield.mapconfig.ExternalMapBootstrap;
import org.slf4j.Logger;

/**
 * 在启动期通过内存 {@code SERVER_DATA} 数据包动态注册 {@code Act0Dimensions.json} 中的所有可用战场维度。
 * 不向世界存档写入任何 datapack 文件，设计完全对齐 Espetro DimensionPackBootstrap。
 */
@Mod.EventBusSubscriber(modid = Act0Battlefield.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DimensionPackBootstrap {
   public static final String PACK_ID = "act0_battlefield_dimensions_runtime";
   private static final Logger LOGGER = LogUtils.getLogger();

   private DimensionPackBootstrap() {
   }

   @SubscribeEvent
   public static void onAddPackFinders(AddPackFindersEvent event) {
      if (event.getPackType() != PackType.SERVER_DATA) {
         return;
      }

      ExternalMapBootstrap.bootstrapIfNeeded();
      Map<String, byte[]> dimensionResources = new LinkedHashMap<>();
      for (ActiveMapConfig map : ExternalMapBootstrap.getUsableMaps()) {
         if (map.dimensionJson == null || map.dimensionJson.isBlank()) {
            continue;
         }
         String path = "data/" + map.dimensionId.getNamespace() + "/dimension/" + map.dimensionId.getPath() + ".json";
         dimensionResources.put(path.toLowerCase(Locale.ROOT), map.dimensionJson.getBytes(StandardCharsets.UTF_8));
      }

      int count = dimensionResources.size();
      if (count == 0) {
         LOGGER.info("[ACT0 维度] Act0Dimensions.json 暂无外部注册地图，跳过内存维度注入。");
      }

      event.addRepositorySource(consumer -> {
         Pack.ResourcesSupplier resources = new MemoryDimensionPackResources(dimensionResources);
         Pack pack = Pack.readMetaAndCreate(
            PACK_ID,
            Component.literal("ACT0-Battlefield Dimensions"),
            true,
            resources,
            PackType.SERVER_DATA,
            Pack.Position.TOP,
            PackSource.BUILT_IN
         );
         if (pack != null) {
            consumer.accept(pack);
            LOGGER.info("[ACT0 维度] 已注入内存 SERVER_DATA 包: {} ({} 个战场维度)", PACK_ID, count);
         } else {
            LOGGER.error("[ACT0 维度] 无法创建内存维度数据包（Pack.readMetaAndCreate 返回 null）");
         }
      });
   }

   public static final class MemoryDimensionPackResources implements Pack.ResourcesSupplier {
      private final Map<String, byte[]> dimensionResources;

      public MemoryDimensionPackResources(Map<String, byte[]> dimensionResources) {
         this.dimensionResources = Map.copyOf(dimensionResources);
      }

      @Override
      public PackResources open(String id) {
         return new MemoryPackResources(id, this.dimensionResources);
      }
   }

   private static final class MemoryPackResources implements PackResources {
      private static final String PACK_MCMETA = """
         {
           "pack": {
             "description": "ACT0-Battlefield runtime dimensions",
             "pack_format": 15
           }
         }
         """;

      private final String packId;
      private final Map<String, byte[]> dimensionResources;

      private MemoryPackResources(String packId, Map<String, byte[]> dimensionResources) {
         this.packId = packId;
         this.dimensionResources = dimensionResources;
      }

      @Nullable
      @Override
      public IoSupplier<InputStream> getRootResource(String... pathParts) {
         String joined = String.join("/", pathParts);
         if ("pack.mcmeta".equals(joined)) {
            return () -> new ByteArrayInputStream(PACK_MCMETA.getBytes(StandardCharsets.UTF_8));
         }
         return null;
      }

      @Nullable
      @Override
      public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
         if (type != PackType.SERVER_DATA) {
            return null;
         }
         String path = ("data/" + location.getNamespace() + "/" + location.getPath()).toLowerCase(Locale.ROOT);
         byte[] content = this.dimensionResources.get(path);
         return content == null ? null : () -> new ByteArrayInputStream(content);
      }

      @Override
      public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
         if (type != PackType.SERVER_DATA) {
            return;
         }
         String prefix = ("data/" + namespace + "/" + path).toLowerCase(Locale.ROOT);
         for (Map.Entry<String, byte[]> entry : this.dimensionResources.entrySet()) {
            String dimPath = entry.getKey();
            if (dimPath.startsWith(prefix)) {
               String withoutData = dimPath.substring("data/".length());
               int slash = withoutData.indexOf('/');
               if (slash < 0) {
                  continue;
               }
               String ns = withoutData.substring(0, slash);
               String rest = withoutData.substring(slash + 1);
               if (ns.equals(namespace) && rest.startsWith(path.isEmpty() ? "" : path)) {
                  ResourceLocation rl = new ResourceLocation(ns, rest);
                  byte[] content = entry.getValue();
                  output.accept(rl, () -> new ByteArrayInputStream(content));
               }
            }
         }
      }

      @Override
      public Set<String> getNamespaces(PackType type) {
         if (type != PackType.SERVER_DATA) {
            return Set.of();
         }
         Set<String> namespaces = new LinkedHashSet<>();
         for (String p : this.dimensionResources.keySet()) {
            String[] parts = p.split("/");
            if (parts.length >= 2) {
               namespaces.add(parts[1]);
            }
         }
         return namespaces;
      }

      @Nullable
      @Override
      public <T> T getMetadataSection(MetadataSectionSerializer<T> deserializer) {
         if ("pack".equals(deserializer.getMetadataSectionName())) {
            try {
               JsonObject obj = JsonParser.parseString(PACK_MCMETA).getAsJsonObject();
               return deserializer.fromJson(obj.getAsJsonObject("pack"));
            } catch (Exception e) {
               return null;
            }
         }
         return null;
      }

      @Override
      public String packId() {
         return this.packId;
      }

      @Override
      public void close() {
      }
   }
}
