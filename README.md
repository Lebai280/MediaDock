# Mooring

一个自建的 Android 影音客户端：把你自己的 WebDAV / SMB / Emby 媒体库变成海报墙，直接串流播放。最初是为了替掉 VidHub，后来慢慢做成了自己的客户端，平时在自己的手机和平板上用。

应用显示名是 **Mooring**，包名和仓库名仍沿用 MediaDock。

## 能做什么

**媒体库**：扫描远程目录，用 TMDB 刮削海报、简介与演职人员，按类型分行展示；同一部片的多个文件会合并成一个条目。搜索走本地 FTS，支持按类型、地区、年份筛选。

**播放**：基于 Media3/ExoPlayer，支持后台播放、画中画、倍速、音轨与字幕切换、外挂与在线字幕；对 HDR、刷新率、音频声道做设备能力探测，遇到不支持的编码会回退到 FFmpeg 软解。

**个人数据**：收藏、片单、播放进度与历史都按内容身份保存，文件改名或移动后不会错位。

**界面**：浅色与深色、两套强调色、列表密度可选；海报长按可直接收藏或加入片单，删除操作可撤销。

## 数据源与限制

- **正式支持**：WebDAV（OpenList / AList）、SMB、Emby、Jellyfin、本地媒体。
- **实验性**：夸克网盘。用夸克 App 扫码登录，走 TV 端接口列目录并直接播放；接口为第三方逆向，夸克改版时可能失效。
- 单用户、纯本地应用，没有账号体系，也没有云端同步。

## 构建

需要 JDK 21 与 Android SDK 37。SDK 路径写在 `local.properties` 的 `sdk.dir` 里（该文件不入库）。

```bash
./gradlew :app:assembleDebug
```

产物在 `app/build/outputs/apk/debug/`。debug 包的包名是 `com.lovelev.mediadock.debug`，可以和正式包共存。

正式包需要自备签名材料；签名材料在仓库之外，丢了就无法继续发布同一个应用的更新。

跑 instrumentation 测试只能用 debug 包：用同包名、正式签名跑 `connectedAndroidTest`，Gradle 会在结束时卸载正式包并清空数据。

## 技术栈

Kotlin · Jetpack Compose (Material 3) · Media3 · Room · Paging 3 · OkHttp · Coil

模块划分：`:app` 与 `:core:{model, database, network, data}`。依赖版本统一维护在 `gradle/libs.versions.toml`。

## 文档

- 开发记录（决策、踩过的坑、验证结论）：[WORKLOG.md](WORKLOG.md)
- 长期架构与路线图：[ARCHITECTURE.md](ARCHITECTURE.md)

界面相关代码集中在 `ui/theme`（设计令牌）与 `ui/common`（公共组件）。debug 包里有「我的 → 组件画廊」，可以逐个看组件在深/浅色下的样子。

## 许可

GPL-3.0，全文见 [LICENSE](LICENSE)。修改与再分发请遵守协议。
