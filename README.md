# ACT0-Battlefield 0.2.48 反编译源码

本目录由用户提供的 `aew1_battlefield-0-2.2.48.jar` 静态提取并反编译整理；工作副本统一命名为 `act0_battlefield-0.2.48.jar`，用于阅读、检索和兼容性分析。

当前构建的安装、开局和操作步骤见 [网页版使用手册](docs/使用手册.html) 或 [Markdown 使用文档](docs/使用文档.md)。

## 目录

- `src/main/java/`：从 357 个 `.class` 文件反编译出的 240 个顶层 `.java` 文件；内部类已合并进所属顶层源码。
- `src/main/resources/`：从原 JAR 原样提取的 36 个非 class 文件，包括 `META-INF`、语言文件、模型、贴图、着色器和数据包内容。

## 重要说明

1. 这是**反编译结果**，不是作者发布的原始工程。
2. 原始注释、部分局部变量名、Gradle 构建脚本和开发环境配置无法从 JAR 恢复。
3. ACT0 自身的类名、字段名和方法名大多可读；部分 Minecraft/Forge 调用仍是 `m_12345_()`、`f_12345_` 一类运行时映射名。
4. 当前工作副本已补齐 Forge 1.20.1 的构建配置，可通过 Gradle Wrapper 构建。
5. 原 JAR 的许可元数据为 `All Rights Reserved`。请只在你有权进行分析、修改或使用的范围内使用这些内容，不要擅自重新发布他人的代码或资源。

## 提取信息

- 模组：ACT0-Battlefield
- 模组版本：0.2.48
- Minecraft：1.20.1
- 加载器：Forge 47+
- Java class major：61（Java 17）
- 原 JAR SHA-256：`f52b7a4bde998d4a785149ea7db8faf27b874359168753b514a16ee4dc6bf2d7`
- 反编译器：Vineflower 1.12.0

完整的数量核对与限制见同级分析目录中的 `SOURCE_EXTRACTION.md`。
