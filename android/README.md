# 自习室预约 Android 原生版

自习室预约 Android 原生客户端，与 `backend/` Spring Boot API 全量联调（已移除 React Web 端）。

## 技术栈

- Java（无 Kotlin）
- 传统 XML 布局（无 Jetpack Compose）
- Gradle Wrapper 本地构建
- 国内镜像源（阿里云 + 腾讯云 Gradle 分发）

## 环境要求

- **Android Studio**：Flamingo (2022.2.1) 或更新（推荐 Giraffe 2022.3.1+）
- **JDK**：17
- 本项目当前为 **AGP 8.0.2 + Gradle 8.0**（适配较旧版 Android Studio；升级 Studio 后可再提高 AGP）

## 与后端联调

App 已对接 Spring Boot API：登录/注册、自习室、选座预约、订单、消息、违规、收藏、改密等均走真实接口，无本地 Mock 订单数据。

1. 电脑先启动后端（IDEA 或 `backend/run.bat`），保证 http://localhost:8080 可访问
2. **模拟器**默认请求 `http://10.0.2.2:8080/api`（见 `ApiConfig.java`）
3. **真机**请把 `ApiConfig.BASE_URL` 改成电脑局域网 IP，例如 `http://192.168.1.100:8080/api`
4. Android Studio 重新 **Run** 安装 App（不是只点热重载旧包）

注册需填写 **用户名**；不存在账号将无法登录。

## 在 Android Studio 中打开

1. 打开 Android Studio
2. 选择 **Open**，选中本目录 `android` 文件夹（不要选上一级含 React 的根目录）
3. 等待 Gradle Sync 完成（首次会自动下载 Gradle 与依赖到本地）
4. 连接设备或启动模拟器，点击 Run

## 命令行构建

```bat
cd android
gradlew.bat assembleDebug
```

APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

## 页面与功能

| 页面 | 说明 |
|------|------|
| 登录 / 注册 | 调用后端 API，错误账号无法登录 |
| 首页 | 快捷入口、热门自习室 |
| 自习室列表 | 筛选、分组 |
| 自习室详情 | 收藏、预约入口 |
| 选座 | 日期/时段/座位图 |
| 订单 | 四状态 Tab、操作按钮 |
| 消息 | 未读计数、消息列表 |
| 个人中心 | 统计、菜单、退出 |
| 设置 | 深色模式、多语言、清除缓存 |
| 修改密码 / 违规 / 规则 / 帮助 | 完整子页面 |
