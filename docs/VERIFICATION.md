# 构建、测试与截图记录

检查日期：2026-12-02。当前界面为 A — Midnight Motion。这里记录已经发生的检查，不代表发布验收。

## 构建

- `assembleDebug`：通过，最终综合检查也包含该构建；当前可安装交付包为 `app/build/outputs/apk/debug/app-debug.apk`。
- `testDebugUnitTest`：12 项通过，0 失败。其中 11 项为新增核心规则测试，1 项为原模板测试。
- `connectedDebugAndroidTest`：13 项通过，0 失败。其中新增 7 项存储/备份集成测试、5 项界面流程测试，另有 1 项原模板测试。
- `lintDebug`：通过，0 Error、24 Warning。警告包括可升级依赖、资源读取方式和原模板遗留资源等，不将 Warning 写成全无问题。
- `assembleRelease`：曾成功生成 unsigned APK；它不是已签名发布包，也不是发布许可。交付以当前 Debug 包复核界面。
- 最后一轮 P12/P13/P14 视图分组、信息标题/分段切换，以及危险操作样式、手动表单错误聚焦、日历触控、主题系统栏图标、海报外部留白及收藏选中状态适配调整后，重新执行 `assembleDebug` 通过。随后针对返回影墙的搜索/滚动状态保留增加设备测试，并完成最终一轮构建、单元、设备和 Lint 综合回归。

综合回归日志：[build-tests-lint.log](verification/logs/build-tests-lint.log)。最后视图构建日志：[delivery-ui-build.log](verification/logs/delivery-ui-build.log)。原始 JUnit XML 同目录保存。没有生成覆盖率报告，不宣称达到了 80% 覆盖率。

核心测试包含：一片一卡、未知日期置底、期间最新评分筛选再计算全部期间次数、11 月 5 星 0/0 与 4 星 3/4、月报榜单与心情、12 月空月、固定 UUID 幂等保存、删除最后事件、身份迁移保留事件与收藏、未来日期/非法评分、10000 条限制下可编辑、跨月编辑、缺失/变化草稿转新事件、供应商原始年份与手动年份边界。

设备集成包含：JSON 备份往返与私人内容保留、排除图片/简介/草稿、拒绝不支持版本/未知字段/错误类型/损坏内容/外键与孤立电影、空备份有效、Room 失败保留旧库/草稿事务、文字位图尺寸。界面流程包含影墙模式与三 Tab、未知日期重看不复制电影、同名不同年份选择确认，以及返回影墙后恢复片名搜索、滚动后的可见坐标；每条流程重置独立演示夹具。

## 实际截图设备

- Android 15 / API 35，VidBento_API_35 ATD。
- 720×1600 px，320 dpi，相当于 360×800dp。
- 横屏：1600×720 px。
- 深色、浅色；系统字体 100% 和 200%。

ATD 默认 `debug.hwui.drawing_enabled=0`，最初的黑屏截图已排除。启用绘制后重新生成当前截图。未通过修图补画界面、键盘或光效。模拟器 GPU 日志出现过 ColorBuffer 警告，因此不将本机截图等同于真机逐像素视觉签收。

## 截图索引与观察

| 内容 | 原始截图 | 检查结果/限制 |
|---|---|---|
| 影墙横向与边缘电光 | [P02-final](verification/screenshots/P02-final.png)、[滚动后](verification/screenshots/P02-carousel-scrolled.png) | 紧凑多卡、片名在下方，蓝紫光从封面周边透出；没有光层覆盖封面 |
| 两列网格与列表 | [Grid](verification/screenshots/P02-grid.png)、[List](verification/screenshots/P02-list.png) | 同一组电影及统计；可纵向浏览 |
| 浅色 | [P02-light](verification/screenshots/P02-light.png) | 浅色表面及可读文字；图中存在测试草稿提示，属于实际草稿状态 |
| 记录表单 | [P05](verification/screenshots/P05.png) | 摘要、日期、可空评分、一句话和更多详情；保存固定可见 |
| 键盘占位 | [P05-keyboard](verification/screenshots/P05-keyboard.png) | 保存位于 IME 占位上方；该 ATD 的输入法是空白实现，不能据此宣称真实键盘已全量验收 |
| 200% 字体表单 | [P05-font200](verification/screenshots/P05-font200.png) | 标题/日期折行，Clear rating 独立换行；固定尺寸星形与读屏标签；表单可滚动，保存可见 |
| 200% 日历 | [P11-font200](verification/screenshots/P11-font200.png) | 宽日历可横向浏览；可切 Timeline；并非把全部七列缩小塞入窄屏 |
| 横屏表单 | [P05-landscape](verification/screenshots/P05-landscape.png) | 保存仍可见；其余字段通过滚动访问 |
| 电影档案 | [P07](verification/screenshots/P07.png) | 独立事件、标题旁收藏、三项摘要、紧凑记录和 Log again |
| 月报 | [P09](verification/screenshots/P09.png) | 4 films / 5 viewings；三部电影均取 11 月最近的 4/5 |
| 纪念卡 | [P10](verification/screenshots/P10.png) | 默认无片名、海报、同行或笔记；预览/输出同一位图 |
| 系统分享 | [Sharesheet](verification/screenshots/system-sharesheet.png) | 实际 Android 系统面板、正确 PNG 预览及渠道；未发送，取消返回应用 |
| 筛选、草稿、月份、未知日期 | [M01](verification/screenshots/M01-filters.png)、[M02](verification/screenshots/M02-draft.png)、[M07](verification/screenshots/M07-month.png)、[M10](verification/screenshots/M10-undated.png) | 部分关键弹层截图；其余变体不据此声称全部人工验收 |
| 信息三内容 | [Privacy](verification/screenshots/P14.png)、[Credits](verification/screenshots/P14-credits.png)、[Help](verification/screenshots/P14-help.png) | 本地内容、供应商未决说明、无伪造隐私/支持地址 |

P01–P14 的正常页面原始截图均在 [screenshots](verification/screenshots/) 下，以 P 编号命名。页面/弹层完整实现入口见 [IMPLEMENTATION.md](IMPLEMENTATION.md)。

补充截图：[手动标题错误及首错聚焦](verification/screenshots/P06-title-error.png)、[整片删除确认](verification/screenshots/M04-delete-film.png)、[全库删除确认](verification/screenshots/M09-delete-all.png)。删除只打开确认并取消，没有执行删除。

返回位置另做了实际触摸对照：[scroll-return.json](verification/scroll-return.json)。Quiet Orbit 标题在进入/返回后的坐标一致（`[48,1085][268,1118]`）；对应 [进入前](verification/screenshots/P02-return-before.png) / [返回后](verification/screenshots/P02-return-after.png) 为原始截图。

## 未通过或尚未验证

- 设计参考的浏览器控制服务不可用；本轮依据完整 HTML/CSS 与原生截图检查结构、颜色、比例，不宣称完成浏览器像素差分验收。
- SAF 完整端到端操作：ATD 缺少 DocumentsUI；Android 37 完整镜像有 DocumentsUI，但本机出现 System UI 无响应和系统服务重启。没有把保存/恢复 Intent 发起当作成功。需要稳定完整镜像或真机验证保存、恢复、取消、URI 失效和文件提供方差异。
- 完整 TalkBack 操作、600dp+、全部错误弹层变体、真实输入法、OEM 自动备份/设备迁移排除、磁盘满/进程中断/断电、长笔记 256MiB 压力与1000/10000事件设备性能，尚未全部实测。
- 正式数据接口、真实海报、缓存撤回、署名、隐私/支持链接仍待业务确认，不能联调或签收真实服务。

用户指出的首轮视觉偏差已列入 [UI_ACCEPTANCE_REPORT.md](UI_ACCEPTANCE_REPORT.md)，并区分已修正内容和仍需复核的事项。
