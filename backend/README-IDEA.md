# IntelliJ IDEA 打开 backend（已预配置）

## 一点 Open 就闪退？（IDEA 2022.3 常见）

**原因**：IDEA 自带 Maven 缺少 `plexus-interpolation.jar`，打开含 `pom.xml` 的项目时会崩溃。

**一键修复**（在项目 `backend` 目录）：

```bat
fix-idea-maven.bat
```

或 **`open-idea.bat`**（会先执行修复再启动 IDEA）。

脚本会：

1. 从本机 Apache Maven 补全 IDEA 内置 Maven 缺失的 jar  
2. 在 `.idea/misc.xml` 中指定外部 Maven（默认 `E:/GDBYwork/weifuwu/software/apache-maven-3.9.6`）  
3. 关闭 Maven 自动导入，清理损坏缓存  

修复后 **Open → 只选 `backend` 文件夹** → Trust Project → Maven 面板 **Reload**。

---

## Maven 里 `study-room-backend` 是灰色？

表示该 Maven 工程被 **Ignored（忽略）** 了，不会生成模块，Run 里也会 `module not specified`。

**任选一种方式恢复：**

**方式 A（推荐）**

1. 右侧 **Maven** 面板 → 右键灰色的 **`study-room-backend`**
2. 若有 **Unignore Projects** / **取消忽略** → 点它
3. 再点 **Reload** 刷新

**方式 B**

1. **File → Settings → Build, Execution, Deployment → Build Tools → Maven → Ignored Files**
2. 列表里若有 **`pom.xml`** 或 **`study-room-backend`** → 选中 → 点 **-** 删掉
3. **Apply → OK** → Maven 面板 **Reload**

恢复后 `study-room-backend` 应为正常黑色，左侧出现模块，再配 Run 的 Module 与 JDK 17。

---

## Maven 工具窗口是灰色？（IDEA 2022.3 常见）

按顺序做：

1. **View → Tool Windows → Maven**，确保已勾选（显示 Maven 面板）
2. **Settings → Plugins**，搜索 **Maven**，勾选启用 → 重启 IDEA
3. **Settings → Build, Execution, Deployment → Build Tools → Maven**
   - **Maven home path**：选 **Bundled (Maven 3)** 或本机 Maven 3.6+
   - **JDK for importer**：选 **JDK 17**（与项目一致）
4. **File → Project Structure → Project**
   - **SDK**：选 **17** 或 **Amazon Corretto 17** 等（没有就 **Add SDK → Download JDK → 17**）
   - **Language level**：**17**
5. 在项目树里 **右键 `pom.xml` → Add as Maven Project**（没有此项则 **+ → Import Module → Maven**）
6. 打开右侧 **Maven** 面板，点 **Reload**（刷新图标）

仍灰色：运行 **`clean-idea-cache.bat`** 后重新 **Open** 本目录。

### Run 配置里「module not specified」、主类变红？

说明 **Maven 还没导入成功**，IDEA 里没有 `study-room-backend` 模块，所以找不到 `StudyRoomApplication`。

另外截图里 **JRE 是 temurin-1.8** 也不对，Spring Boot 3 必须用 **JDK 17**。

**处理顺序：**

1. **File → Project Structure → Project → SDK** 改为 **JDK 17**（不要用 1.8）
2. 右键 **`pom.xml` → Add as Maven Project**
3. Maven 面板 **Reload**，等索引完成
4. 左侧应出现 **`study-room-backend`** 模块；`StudyRoomApplication.java` 不再报红
5. **Run → Edit Configurations**：
   - **Module** 选 **`study-room-backend`**
   - **JRE** 选 **17**
   - 若 Spring Boot 类型仍异常，改用 **`StudyRoomApplication (Application)`** 运行配置（Community 版可用）

---

## 一键打开（推荐）

1. 双击 **`open-idea.bat`**（自动修复 Maven + 用 IDEA 打开本目录）
2. 若仍异常，再双击 **`clean-idea-cache.bat`** 后重试 **`open-idea.bat`**
3. 在 IDEA 中：
   - 点 **Trust Project**
   - **File → Project Structure → Project SDK** 选 **JDK 17**
   - 右侧 **Maven** 面板点 **Reload**（首次已关闭自动导入，避免闪退）
   - 安装并启用 **Lombok** 插件，开启 **Annotation Processors**
   - 运行 **StudyRoomApplication**

## 不用 IDEA 启动后端

双击 **`run.bat`**，或：

```bat
mvn spring-boot:run
```

启动后访问 **Web 管理后台**：http://localhost:8080/admin/login（`admin` / `admin123`）

## 本机数据库密码与 application.yml 不同

```bat
copy application-local.yml.example src\main\resources\application-local.yml
```

编辑其中的密码，Run Configuration 里 **Active profiles** 填 `local`。

## 仍闪退

1. **Help → Change Memory Settings** ≥ 2048MB  
2. 欢迎页 **Invalidate Caches → Invalidate and Restart**  
3. 将 `backend` 复制到纯英文路径如 `E:\dev\study-room-backend` 再打开  
4. **Help → Show Log in Explorer** 查看 `idea.log` 最后 30 行
