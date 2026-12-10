package org.shee33.act0.battlefield.formation;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import org.shee33.act0.battlefield.editor.FormationEditorService;
import org.shee33.act0.battlefield.match.MatchFormationSession;
import org.slf4j.Logger;

/**
 * Installs the server-wide {@link FormationRegistry} from
 * {@code config/act0_battlefield/formations/} on server start and drops it on stop.
 *
 * <p>On first start an annotated example is written as {@code *.json.example}: it documents the
 * format without entering the pool until an admin renames it.
 */
public final class FormationLifecycle {
   public static final FormationLifecycle INSTANCE = new FormationLifecycle();
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final String EXAMPLE_RESOURCE = "/act0_battlefield/formations/example_mech_infantry.json";
   private static final String EXAMPLE_FILE = "example_mech_infantry.json.example";

   private FormationLifecycle() {
   }

   public static Path directory() {
      return FMLPaths.CONFIGDIR.get().resolve("act0_battlefield").resolve("formations");
   }

   @SubscribeEvent
   public void onServerAboutToStart(ServerAboutToStartEvent event) {
      Path directory = directory();
      writeExampleIfMissing(directory);
      FormationRegistry registry = FormationRegistry.install(directory);
      logState(registry);
   }

   @SubscribeEvent
   public void onServerStopped(ServerStoppedEvent event) {
      MatchFormationSession.forgetAll();
      FormationRegistry.uninstall();
   }

   /** Drops a half-finished editor upload when its sender leaves. */
   @SubscribeEvent
   public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
      FormationEditorService.forget(event.getEntity().getUUID());
   }

   /** One line per loaded formation and per rejected file, so admins see load results in the log. */
   public static void logState(FormationRegistry registry) {
      LOGGER.info("[ACT0 编制] 已加载 {} 个编制（目录 {}）", registry.all().size(), registry.directory());
      for (Map.Entry<String, List<String>> entry : registry.rejected().entrySet()) {
         LOGGER.warn("[编制拒载] {}: {}", entry.getKey(), String.join("; ", entry.getValue()));
      }
   }

   private static void writeExampleIfMissing(Path directory) {
      Path target = directory.resolve(EXAMPLE_FILE);
      if (Files.exists(target)) {
         return;
      }

      try (InputStream in = FormationLifecycle.class.getResourceAsStream(EXAMPLE_RESOURCE)) {
         if (in == null) {
            LOGGER.warn("[ACT0 编制] 模组内缺少示例编制资源 {}", EXAMPLE_RESOURCE);
            return;
         }

         Files.createDirectories(directory);
         Files.copy(in, target);
      } catch (IOException e) {
         LOGGER.warn("[ACT0 编制] 无法写出示例编制 {}", target, e);
      }
   }
}
