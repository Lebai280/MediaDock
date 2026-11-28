# AGENTS.md — 给 AI 助手的硬约束

先读 `WORKLOG.md` 的「强制约束 / 代码地图 / 问题记录」，再看本文件。冲突时以 WORKLOG 为准。

## 不可违反

1. **401/429 一律不重试**。遇到就按现有逻辑失败退出，不要加自动重试或退避。
2. **数据库只做真迁移**：改 schema 必须走 `MIGRATIONS` 数组 + 单独的迁移守卫（备份 / 校验 / 回滚）；版本号只有一个来源。
3. **不得用同包名 / 正式签名跑 `connectedAndroidTest`**：Gradle 会卸载真机上的正式包并清空数据（2026-10-19 已发生一次）。instrumentation 只跑 debug 包（`com.lovelev.mediadock.debug`）。
4. **不放「点了没反应」的假按钮**。未实现的功能不放进界面。
5. **`local.properties` 是本机配置，不得提交**；WebDAV 地址 / 账号 / TMDB key 不得写进仓库。

## 界面约定

- 颜色：`primary`（亮柠檬绿）**只作色块**（填充按钮、进度条、选中胶囊）；当文字用一律 `tertiary`。改配色后用 WORKLOG 里的对比度脚本跑一遍，全部 ≥ 4.5:1 才算完。
- **禁止裸色值**：feature 代码里不得出现 `Color(0x...)`，只能从 `MaterialTheme.colorScheme` 或 `ui/theme/Overlay.kt` 取。提交前跑 `./gradlew :app:designTokenCheck`，它会把违规文件行号列出来。
- **禁止新增硬编码中文**：新界面文案一律进 `res/values/strings.xml`；跑 `./gradlew :app:hardcodedStringCheck`（存量基线在 `tools/hardcoded_strings_baseline.txt`，只允许变少）。
- 文案：不写复述状态的解释性提示；空状态用最短标签；错误信息写成可操作的话。
- 强调色：两套主题（柠檬绿 / 中性蓝）在 `ui/theme/Theme.kt` 的 `AccentPalette` 里；新增主题只加调色板，不动组件。
- 组件：新界面一律复用 `ui/common` 下的 `PageHeader` / `SectionHeader` / `PosterTile` / `EmptyState` / `StateView` / `InlineNotice`，不要另写一套海报卡或小节标题。
- 海报长按菜单：动作放 `ui/library/PosterActions.kt` 的 `PosterActionsSheet`，不要给海报加常驻按钮。
- **状态**：加载 / 空 / 错误 / 离线一律走 `StateView`；错误必须带出口（重试 / 重新登录 / 返回）。行内提示走 `InlineNotice`，不要裸 `Text`。
- **删除用撤销，不弹确认框**：拿 `LocalSnackbarHost.current`，用 `showUndo(...)`；用户点撤销要把内容真恢复。
- 间距与圆角：用 `ui/theme/Dimens.kt` 里的 `Space` / `Radii` 刻度，动效用 `Motion`，不要随手写 6dp、14dp 或 180ms 这类魔法数。
- 列表行高用 `LocalAppDensity`（舒适 / 紧凑），不要写死行内边距。
- 共享元素：海报与详情页统一用 `sharedPosterModifier(path)`，key 取文件路径；不要为转场往数据层加 ID。
- 预览：组件的视觉改动先在 `ui/preview/UiGalleryPreviews.kt` 加/改 `@Preview`；能交互的状态加进 debug 的「组件画廊」（`ui/preview/UiGalleryScreen.kt`），不要只在预览里存在。
- 详情页与播放页是自绘深色整页，不套 Scaffold 内边距（否则上下露白边）。

## 构建与验证

```bash
export JAVA_HOME="E:\code\tools\jdk21"
export GRADLE_USER_HOME="E:\code\.gradle"
./gradlew :app:assembleDebug
```

- 交付标准不是「编译通过」：装到真机、启动、看一眼实际画面；日志证据要贴。
- 每次改动的决策、结果、踩过的坑写进 `WORKLOG.md`（不记流水账）。
