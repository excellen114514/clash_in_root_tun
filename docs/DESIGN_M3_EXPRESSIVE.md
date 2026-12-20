# Material 3 Expressive 界面设计说明

本文档说明 Root TUN Clash 界面层（`com.roottun.clash.ui`）的 Expressive 设计令牌、组件与
逐条规范对照。界面代码只通过这些令牌与组件取色、取形状、取动效。

## 1. 设计令牌

| 令牌 | 位置 | 说明 |
| --- | --- | --- |
| 色彩 | `ui/theme/Theme.kt` · `Spec2025Schemes` | MaterialKolor `SchemeTonalSpot` + `ColorSpec.SPEC_2025` 从种子色 / 壁纸生成全部颜色角色；动态取色（Android 12+）、深色模式、高对比度 |
| 动效 | `ui/theme/Motion.kt` · `Motion` / `ReducedMotionScheme` | 主题内 `MotionScheme.expressive()`；`Motion.spatial()/fastSpatial()/slowSpatial()` 与 `Motion.effects()/fastEffects()/slowEffects()` 是唯一的动效入口 |
| 形状 | `ui/theme/Shape.kt` · `ExpressiveShapes` | 圆角层级来自 `MaterialTheme.shapes`（跟随「圆角」设置）；按钮 / 切换按钮 / 芯片 / 图标按钮 / 列表项 / 卡片 / 对话框 / 输入框 / 菜单 / 工具栏各自的静止、按压、选中形状 |
| 排版 | `ui/theme/Type.kt` · `ExpressiveTypography` | Roboto Flex 可变字体（wght / wdth / GRAD 轴）；`FlexText` 正文、`FlexDisplay` 标题；全部 `…Emphasized` 强调样式 |
| 卡片外观 | `ui/theme/Theme.kt` · `LocalCardStyle` | 填充 / 色调 / 描边三种卡片样式，设置页与各页 `SectionCard` 共用 |
| 减少动态效果 | `LocalReducedMotion` | 系统动画缩放为 0 或设置页「减弱动态效果」开启时为 true |

令牌之外的约束：界面中不出现 `Color(0x…)`、`Color.White` 等硬编码颜色，不出现 `tween()` /
`LinearEasing` 等固定时长或线性动画；颜色一律取 `MaterialTheme.colorScheme.*` 角色。

## 2. 组件库（`ui/components`）

| 文件 | 组件 | 表达要点 |
| --- | --- | --- |
| `Actions.kt` | `PrimaryButton` / `TonalButton` / `OutlinedActionButton` / `TextActionButton` / `DestructiveTextButton` | 统一 `ExpressiveShapes.button()`（静止胶囊、按压收紧）；主按钮用中等尺寸（56dp）+ `labelLargeEmphasized`；破坏性动作使用错误色 |
| | `ToolbarIconButton` | 形变图标按钮（按压收紧） |
| | `ExpressiveSplitButton` | `SplitButtonLayout`：主操作保持最高强调；尾部按钮展开菜单时形状形变为全圆；菜单项使用统一菜单形状，破坏性项用错误色 |
| | `SingleChoiceButtonGroup` / `ExpressiveButtonGroup` | 连接式 `ButtonGroup`：选中项收紧为方形；放不下的项进入溢出菜单。`expandedRatio = 0f`，避免按压时相邻按钮被压缩导致中文标签折行 / 竖排 |
| | `ExpressiveFilterChip` | 形变 `FilterChip`：未选圆角矩形、选中胶囊、按压收紧；选中标签切换为强调字重 |
| | `ExpressiveSwitch` | 拇指带状态图标的开关，开 / 关形变由 M3 开关弹簧驱动 |
| | `SwitchSettingRow` | 基于 `ListItem(checked)`：整行可点（Switch 语义），开启时胶囊形变 + 色调容器，不占用强调色 |
| `Containers.kt` | `ExpressiveCard` / `SectionCard` | 卡片形状 `ExpressiveShapes.card()`，分区标题带 heading 语义与强调字重，容器颜色跟随卡片样式 |
| | `segmentedItemShapes` / `SegmentedRow` / `SegmentedInfoList` | 分段式列表：首 / 中 / 尾项不同圆角；静态信息行同样分段呈现 |
| | `ExpressiveTopBar` | 紧凑顶部栏，标题 `titleLargeEmphasized` |
| | `ExpressiveFloatingToolbar` | `HorizontalFloatingToolbar` + FAB，展开 / 收起由工具栏弹簧驱动 |
| | `ExpressiveTextField` | 统一输入框形状，错误态才使用错误色 |
| | `ExpressiveDialog` | 基于 `BasicAlertDialog` 的对话框：容器形状 `ExpressiveShapes.dialog()`，进入 / 退出为弹簧缩放 + 透明度；确认 / 取消通过 `dismiss` 回调保证退出动画播完再关闭 |
| `Feedback.kt` | `WavyLinearProgress` / `WavyCircularProgress` | 波浪形进度（确定 / 不确定） |
| | `ExpressiveLoading` | 形变加载指示器 `LoadingIndicator` |
| | `StatusBadge` | `MaterialShapes` 多边形形变：运行中 `Cookie9Sided`、启停中 `Sunny`、错误 `SoftBurst`、停止 `Pill`；容器色调同步过渡 |
| | `animatedPolygonMorph` / `rememberPolygonMorph` | `graphics-shapes` Morph 包装为 Compose Shape，进度由弹簧驱动 |

主题层还提供 `animateShapeAsState`（两个圆角形状之间的弹簧形变）与
`PolygonMorphShape`（多边形形变），用于自定义容器的状态切换。

## 3. 页面与组件覆盖

| 页面 / 文件 | 使用的 Expressive 组件 | 注意力层级 |
| --- | --- | --- |
| 应用外壳 `ui/AppRoot.kt` | `NavigationBar`（M3 Expressive 指示器）+ 选中标签强调字重；页面切换为空间 / 效果弹簧 | 当前分区的导航项与内容 |
| 状态 `screens/HomeScreen.kt` | `LargeFlexibleTopAppBar`（滚动收起）、`StatusBadge`、`ExpressiveSplitButton`、`SegmentedInfoList`、`SwitchSettingRow`、`ExpressiveButtonGroup`、`WavyLinearProgress` | 状态卡片 → 分离按钮主操作（启动 / 停止）；流量数字用强调字重 |
| 订阅 `screens/SubscriptionsScreen.kt` | 选中卡片形状形变 + 色调过渡、`ExpressiveDialog`（添加 / 删除确认）、`ExpressiveTextField`、`ExpressiveSwitch`、`ToolbarIconButton`、`ExtendedFloatingActionButton`（胶囊） | 活动订阅卡片与主操作「添加订阅」 |
| 节点 `screens/NodesScreen.kt` | 策略组卡片展开时形状形变 + 标题强调、`SegmentedListItem` 成员列表、`ExpressiveFloatingToolbar`（滚动收起）、`ExpressiveLoading`、`WavyLinearProgress` | 当前策略组 / 当前节点与测速结果 |
| 日志 `screens/LogConsoleScreen.kt` | `ExpressiveFilterChip` 级别过滤、`ExpressiveSwitch`、`ExpressiveLoading`、`ToolbarIconButton`、日志行 `animateItem()` | 错误级别用错误色，其余用信息色 / 第三色 |
| 设置 `screens/SettingsScreen.kt` | `SegmentedButton` 分区切换、`SingleChoiceButtonGroup`、`ExpressiveFilterChip`（基准色 / DNS 预设）、`ExpressiveTextField`、`SectionCard`、`SwitchSettingRow`、`WavyLinearProgress` | 分区标题与关键设置项 |
| 应用分流 `screens/AppRoutingSettings.kt` | `SegmentedListItem`（勾选 / 选中）、`SegmentedRow` + `ListItem`、`ExpressiveFilterChip`、`ExpressiveTextField`、`SingleChoiceButtonGroup`、`WavyLinearProgress`、`SwitchSettingRow` | 工作模式、已选数量与保存按钮 |
| 内核更新 `screens/KernelUpdateSettings.kt` | `SectionCard`、`SwitchSettingRow`、`WavyLinearProgress` | 更新结果与检查按钮 |

## 4. 规范逐条对照

1. **动效**：所有过渡走 `Motion`（空间 / 效果弹簧）；组件自带的形状、指示器、菜单、对话
   框形变全部基于主题 `MotionScheme`；`AnimatedContent` / `AnimatedVisibility` 的 transitionSpec
   在组合期读取弹簧规格（返回类型为 `FiniteAnimationSpec`），没有固定时长动画。
2. **排版**：可变字体 Roboto Flex；`display*` / `headline*` / `title*` 使用 `FlexDisplay`（较宽、
   较高 GRAD），正文使用 `FlexText`；`…Emphasized` 变体只出现在主操作、标题、选中态、层级标签。
3. **形状**：扩展形状库 `ExpressiveShapes` 覆盖所有容器与控件；按压 / 选中 / 展开 / 切换都有
   目标形状，组件负责弹簧形变；状态徽标使用多边形形变。
4. **色彩**：动态取色 + SPEC_2025 角色；不使用硬编码颜色；强调色只用于主操作与关键状态；
   错误色只在错误信息、超时测速、破坏性操作（删除 / 清空）中使用。
5. **组件表达**：分离按钮、按钮组、形变切换按钮 / 芯片、波浪形进度指示器、分段式列表、
   灵活工具栏、形变加载指示器均已落地并复用同一套令牌。
6. **层级与注意力**：每个页面只有一个最高强调动作（启动 / 停止、添加订阅、保存等），
   次级信息用色调容器 / 次要文字色表达，避免所有元素同等强调。
7. **一致性与可访问性**：所有控件共用同一套令牌与交互节奏；触控目标不小于 48dp（图标按钮、
   芯片、列表项由 M3 最小交互尺寸保证）；开关 / 复选 / 单选 / 展开状态都有对应语义
   （`Role.Switch`、`Role.Checkbox`、`Role.RadioButton`、`stateDescription`）；
   `LocalReducedMotion` 同时响应系统设置与应用内「减弱动态效果」。
8. **全局约束**：`ui/` 下全部现有页面与组件均已重写，没有保留旧版样式。

## 5. 依赖与构建

`app/build.gradle.kts` 显式固定：

- `androidx.compose.material3:material3:1.5.0-alpha18`（Expressive 组件所在的版本线）
- `androidx.compose.ui/ui-graphics/ui-text/ui-tooling-preview/foundation/animation/runtime:1.11.0-beta02`
- `androidx.graphics:graphics-shapes:1.0.1`（`Morph` / `RoundedPolygon`）
- `androidx.compose.material:material-icons-core:1.7.8`（material3 1.5 不再传递图标集）

说明：`material3` 1.5.0 稳定版要求 compileSdk 37 与 AGP 9.1，本项目仍以 compileSdk 35 /
AGP 8.9.2 构建，因此选用仍兼容该工具链的最新 Expressive 版本线。若后续升级到 compileSdk 37 +
AGP 9.1，只需把版本号切到 `1.5.0`（及对应 Compose BOM）即可，组件 API 兼容。
