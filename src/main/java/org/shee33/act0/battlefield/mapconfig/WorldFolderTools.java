package org.shee33.act0.battlefield.mapconfig;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * {@code Act0World/} 下地图目录的枚举与按序号改名工具（对齐 Espetro WorldFolderTools）。
 * 存在非 UTF-8 损坏目录名时，允许管理员先按序号枚举，再改名为合法 ASCII 目录名。
 */
public final class WorldFolderTools {
   private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9_-]{1,64}");

   private WorldFolderTools() {
   }

   public record Entry(int index, Path path, String display, boolean nameValid) {
   }

   public static List<Entry> list(Path root) throws IOException {
      List<Path> dirs = new ArrayList<>();
      if (Files.isDirectory(root)) {
         try (DirectoryStream<Path> stream = Files.newDirectoryStream(root)) {
            for (Path path : stream) {
               if (Files.isDirectory(path)) {
                  dirs.add(path);
               }
            }
         }
      }

      dirs.sort(Comparator.comparing(path -> String.valueOf(path.getFileName())));
      List<Entry> entries = new ArrayList<>(dirs.size());
      int index = 0;
      for (Path dir : dirs) {
         String name;
         boolean valid = true;
         try {
            name = dir.getFileName().toString();
            valid = !name.isEmpty() && name.indexOf('\uFFFD') < 0;
         } catch (RuntimeException ex) {
            name = "<无法解码>";
            valid = false;
         }

         if (!valid) {
            name = "<名称不是合法 UTF-8: " + name.length() + " 个替换字符>";
         }

         entries.add(new Entry(index++, dir, name, valid));
      }

      return entries;
   }

   public static boolean isValidNewName(String name) {
      return name != null && SAFE_NAME.matcher(name).matches();
   }

   public static Path rename(Path root, int index, String newName) throws IOException {
      List<Entry> entries = list(root);
      if (index < 0 || index >= entries.size()) {
         throw new IllegalArgumentException("目录序号越界：可选 0.." + (entries.size() - 1));
      }

      if (!isValidNewName(newName)) {
         throw new IllegalArgumentException("新名称只能包含字母、数字、下划线与短横线（1-64 字符）");
      }

      Path source = entries.get(index).path();
      Path target = root.resolve(newName);
      if (Files.exists(target)) {
         throw new IOException("目标已存在：" + newName);
      }

      Files.move(source, target);
      return target;
   }
}
