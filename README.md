# NAS 相册 Android APP

轻量级相册查看器，封装 WebView 打开 NAS 上的相册网站。

## 功能

- 📱 支持手机和平板自适应布局
- 🔄 下拉刷新
- ⬅️ 返回键支持网页导航
- 🔗 外链自动跳转系统浏览器
- 🌙 深色主题（和 NAS 相册网站一致）
- 📶 HTTP 明文访问支持（NAS 内网）
- 📐 横屏适配（平板横屏体验更佳）

## 配合使用

本 APP 是 **NASGallery Android 客户端**，配合 [web 前端](https://github.com/raoyong1985/web) 使用：

| 项目 | 作用 |
|------|------|
| **NASGallery**（本项目） | Android 原生客户端，适合手机/平板 |
| **[web](https://github.com/raoyong1985/web)** | Web 版，适合浏览器直接访问 |

### 典型场景

- **手机/平板**：安装 NASGallery，获得原生 App 体验
- **电脑浏览器**：直接打开 NAS 地址访问 [web 前端](https://github.com/raoyong1985/web)
- **外出时**：通过内网穿透后，两端均可远程访问

## 构建方法

1. 用 Android Studio 打开 `NASGallery` 文件夹
2. 等待 Gradle 同步完成
3. 点击 ▶️ 运行 或 Build → Build Bundle(s) / APK(s) → Build APK(s)

## 修改 NAS 地址

编辑 `MainActivity.kt` 中的：
```kotlin
private const val NAS_URL = "http://192.168.50.100"
```

## 要求

- Android Studio Hedgehog (2023.1.1) 或更新
- minSdk 24 (Android 7.0)
- targetSdk 34 (Android 14)
