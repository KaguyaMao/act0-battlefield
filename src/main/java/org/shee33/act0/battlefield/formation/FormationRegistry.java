package org.shee33.act0.battlefield.formation;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import org.slf4j.Logger;

/**
 * Server-side store of formations: one JSON file per formation in {@code directory}.
 *
 * <p>Files are the source of truth. {@link #reload()} re-reads the directory; {@link #save} and
 * {@link #delete} write it and update the in-memory view, so editor changes and hand edits
 * followed by a reload converge on the same state. Rejected files are kept in
 * {@link #rejected()} for commands and the editor to show.
 *
 * <p>Thread model: called on the server thread only.
 */
public final class FormationRegistry {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final String EXTENSION = ".json";
   private static final String TRASH_DIR = ".trash";
   private static final DateTimeFormatter TRASH_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

   @Nullable
   private static FormationRegistry instance;

   private final Path directory;
   private final Map<String, FormationDef> formations = new LinkedHashMap<>();
   private final Map<String, List<String>> rejected = new LinkedHashMap<>();
   /** Bumped on every change so clients/sessions can tell their copy is stale. */
   private int revision;

   public FormationRegistry(Path directory) {
      this.directory = directory;
   }

   /** Installs the server-wide registry (called on server start) and loads it. */
   public static FormationRegistry install(Path directory) {
      FormationRegistry registry = new FormationRegistry(directory);
      registry.reload();
      instance = registry;
      return registry;
   }

   public static void uninstall() {
      instance = null;
   }

   /** The server-wide registry, or null before server start / on a pure client. */
   @Nullable
   public static FormationRegistry get() {
      return instance;
   }

   public Path directory() {
      return this.directory;
   }

   public int revision() {
      return this.revision;
   }

   /** Formations that loaded, sorted by id. */
   public List<FormationDef> all() {
      return List.copyOf(this.formations.values());
   }

   @Nullable
   public FormationDef byId(@Nullable String id) {
      return id == null ? null : this.formations.get(id);
   }

   /** File id → problems for files that failed to load in the last reload. */
   public Map<String, List<String>> rejected() {
      return Map.copyOf(this.rejected);
   }

   /** Re-reads every {@code *.json} in the directory; creates the directory when missing. */
   public void reload() {
      this.formations.clear();
      this.rejected.clear();
      try {
         Files.createDirectories(this.directory);
      } catch (IOException e) {
         LOGGER.error("[ACT0 编制] 无法创建编制目录 {}", this.directory, e);
         this.revision++;
         return;
      }

      List<Path> files = new ArrayList<>();
      try (DirectoryStream<Path> stream = Files.newDirectoryStream(this.directory, "*" + EXTENSION)) {
         for (Path file : stream) {
            files.add(file);
         }
      } catch (IOException e) {
         LOGGER.error("[ACT0 编制] 读取编制目录失败 {}", this.directory, e);
      }

      files.sort(null);
      for (Path file : files) {
         this.loadFile(file);
      }

      this.revision++;
      LOGGER.info("[ACT0 编制] 已加载 {} 个编制，拒载 {} 个（目录 {}）", this.formations.size(), this.rejected.size(), this.directory);
   }

   private void loadFile(Path file) {
      String fileName = file.getFileName().toString();
      String id = fileName.substring(0, fileName.length() - EXTENSION.length());
      try {
         String json = Files.readString(file, StandardCharsets.UTF_8);
         FormationDef def = FormationJson.parse(id, json);
         this.formations.put(id, def);
      } catch (FormationException e) {
         this.rejected.put(id, e.problems());
         LOGGER.warn("[ACT0 编制] [编制拒载] {}：{}", fileName, String.join("；", e.problems()));
      } catch (IOException e) {
         this.rejected.put(id, List.of("读取失败：" + e.getMessage()));
         LOGGER.warn("[ACT0 编制] [编制拒载] {} 读取失败", fileName, e);
      }
   }

   /**
    * Validates and writes a formation, replacing any file with the same id.
    *
    * @throws FormationException when the formation breaks a rule (nothing is written)
    * @throws IOException        when the file cannot be written (in-memory state unchanged)
    */
   public void save(FormationDef def) throws FormationException, IOException {
      List<String> problems = FormationJson.validate(def);
      if (!problems.isEmpty()) {
         throw new FormationException(def.id(), problems);
      }

      Files.createDirectories(this.directory);
      Path target = this.fileOf(def.id());
      Path temp = this.directory.resolve("." + def.id() + EXTENSION + ".tmp");
      Files.writeString(temp, FormationJson.write(def), StandardCharsets.UTF_8);
      moveReplacing(temp, target);
      this.formations.put(def.id(), def);
      this.rejected.remove(def.id());
      this.sortById();
      this.revision++;
   }

   /**
    * Moves the formation file into {@code .trash/} (timestamped) instead of deleting it,
    * so an accidental delete from the editor can be undone by hand.
    *
    * @return false when no such formation file exists
    */
   public boolean delete(String id) throws IOException {
      Path source = this.fileOf(id);
      if (!Files.exists(source)) {
         return false;
      }

      Path trash = this.directory.resolve(TRASH_DIR);
      Files.createDirectories(trash);
      String stamp = LocalDateTime.now().format(TRASH_STAMP);
      moveReplacing(source, trash.resolve(id + "-" + stamp + EXTENSION));
      this.formations.remove(id);
      this.rejected.remove(id);
      this.revision++;
      return true;
   }

   private Path fileOf(String id) {
      if (!FormationJson.FORMATION_ID.matcher(id).matches()) {
         // Ids reach here from network packets; never let one escape the directory.
         throw new IllegalArgumentException("illegal formation id: " + id);
      }

      return this.directory.resolve(id + EXTENSION);
   }

   private void sortById() {
      List<Map.Entry<String, FormationDef>> entries = new ArrayList<>(this.formations.entrySet());
      entries.sort(Map.Entry.comparingByKey());
      this.formations.clear();
      for (Map.Entry<String, FormationDef> entry : entries) {
         this.formations.put(entry.getKey(), entry.getValue());
      }
   }

   private static void moveReplacing(Path source, Path target) throws IOException {
      try {
         Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException e) {
         Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
      }
   }
}
