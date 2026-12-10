# 修改与新增文件

工作目录：`/Users/mac/Desktop/Clivune`。保留原 Android / Compose 工程与包名。

## 修改

| 文件 | 内容 |
|---|---|
| `app/build.gradle.kts` | Room、DataStore、ViewModel 依赖；minSdk 28；BuildConfig |
| `gradle.properties` | 构建 JVM 堆调整为 4 GiB，支持本地 R8/Lint 检查 |
| `app/src/main/java/com/example/clivune/MainActivity.kt` | 原生应用入口，生命周期 ViewModel；Debug 独立演示启动参数 |
| `app/src/main/java/com/example/clivune/ui/theme/Color.kt` | Midnight Motion 颜色令牌 |
| `app/src/main/java/com/example/clivune/ui/theme/Theme.kt` | 深浅色 Material 3 映射，消除模板选中颜色 |
| `app/src/main/java/com/example/clivune/ui/theme/Type.kt` | 字体层级及系统 sans-serif 回退 |
| `app/src/main/AndroidManifest.xml` | 关闭自动备份，配置文件分享 FileProvider；无多余权限 |
| `app/src/main/res/values/strings.xml` | 英文 UI_COPY、plural、星期、设计布局及待确认提示资源 |
| `app/src/main/res/xml/backup_rules.xml` | 排除应用私有数据库、草稿、设置等自动备份 |
| `app/src/main/res/xml/data_extraction_rules.xml` | 云备份/设备迁移排除规则 |

## 新增实现

| 文件（Java 包目录 `app/src/main/java/com/example/clivune/` 下） | 内容 |
|---|---|
| `core/Journal.kt` | 不可变实体、草稿、统计、排序、过滤、校验、事件保存与身份迁移、虚构演示数据 |
| `data/JournalDatabase.java` | Room 表、外键、DAO |
| `data/JournalRepository.kt` | 事务、验证、草稿及 DataStore；普通/演示库隔离 |
| `data/BackupCodec.kt` | 自有 JSON 的流式编解码与统一边界校验 |
| `catalog/CatalogProvider.kt` | 搜索边界、明确不可用的生产适配及虚构演示适配 |
| `ui/JournalViewModel.kt` | 加载/失败/保存状态、持久化草稿与搜索防抖 |
| `ui/ClivuneApp.kt` | 路由、系统返回、草稿守卫、SAF 和 Sharesheet |
| `ui/ClivuneModal.kt` | M01–M10 及变体 |
| `ui/Components.kt` | 统一组件、独立海报/背景电光、原创几何封面、无障碍语义 |
| `ui/UiCopy.kt` | 静态资源引用表，避免 Release 资源收缩丢失动态文案 |
| `ui/WallScreens.kt` | P01/P02/P07/P08 |
| `ui/EditorScreens.kt` | P03/P04/P05/P06 |
| `ui/DiaryRecapScreens.kt` | P09/P10/P11 |
| `ui/SettingsScreens.kt` | P12/P13/P14 三内容变体 |
| `ui/RecapRenderer.kt` | 本地文字 PNG；预览与输出同源 |

另外新增 `app/src/main/res/xml/file_paths.xml`，仅允许分享缓存目录下的纪念卡。

## 新增验证和交付说明

- `app/src/test/java/com/example/clivune/core/JournalTest.kt`
- `app/src/androidTest/java/com/example/clivune/JournalIntegrationTest.kt`
- `app/src/androidTest/java/com/example/clivune/JournalFlowTest.kt`
- `scripts/capture_android.py`
- `README.md`：项目入口、构建及独立演示启动说明。
- `docs/IMPLEMENTATION.md`：P/M 入口、交互、架构与业务未决项。
- `docs/UI_ACCEPTANCE_REPORT.md`：逐项对照原验收清单，区分实现、实测和未验证。
- `docs/VERIFICATION.md`：实际构建、测试和截图检查结果。
- `docs/verification/screenshots/`：Android 原始截图。
- `docs/verification/logs/`：最终构建和测试日志。

原始设计 HTML 与交付包未修改。没有添加真实电影海报、网络字体、API key、账号、广告或付费服务。


## 2026-12-08 online search update

See [ONLINE_SEARCH.md](ONLINE_SEARCH.md) for the complete added/modified file list and the source, network and device verification limits. Earlier build results describe the earlier offline-only version.


## 2026-12-09 imported poster test catalogue

See [SITE_TEST_CATALOG.md](SITE_TEST_CATALOG.md) for new/changed files, the 129-movie Debug-only snapshot, and actual Samsung device verification.


## Overseas English localisation

See [ENGLISH_LOCALIZATION.md](ENGLISH_LOCALIZATION.md) for the English glossary, data/read-path changes, real English poster replacement, tests and known data limitations.


## Settings / Your data saved-movie icons

Updated SettingsScreens, ClivuneApp, Components, UiCopy and strings; added SettingsMovieIconsTest and SavedMovieThumbnailTest. See the final section of [SITE_TEST_CATALOG.md](SITE_TEST_CATALOG.md) and `docs/verification/settings-icons/` for device proof.
