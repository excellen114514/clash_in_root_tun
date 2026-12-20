package com.roottun.clash.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roottun.clash.BuildConfig
import com.roottun.clash.core.AppSettings
import com.roottun.clash.core.Dns
import com.roottun.clash.core.ProxyCore
import com.roottun.clash.core.ShizukuManager
import com.roottun.clash.core.SubscriptionFetcher
import com.roottun.clash.ui.components.ExpressiveFilterChip
import com.roottun.clash.ui.components.ExpressiveTextField
import com.roottun.clash.ui.components.ExpressiveTopBar
import com.roottun.clash.ui.components.SectionCard
import com.roottun.clash.ui.components.SingleChoiceButtonGroup
import com.roottun.clash.ui.components.SwitchSettingRow
import com.roottun.clash.ui.components.TextActionButton
import com.roottun.clash.ui.components.TonalButton
import com.roottun.clash.ui.components.WavyLinearProgress
import com.roottun.clash.ui.theme.Motion
import com.roottun.clash.ui.theme.Spec2025Schemes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 主题基准色（种子色）：界面颜色全部由动态取色引擎从种子生成，这里只是种子数据。 */
private val seedPresets = listOf(
    "青碧" to 0xFF006A6A, "靛蓝" to 0xFF3355A2, "紫罗兰" to 0xFF6B4E9B,
    "赤霞" to 0xFF9B3F4E, "松柏" to 0xFF2F6B4F, "鎏金" to 0xFF8A6A22,
)

private val corners = listOf(
    AppSettings.CornerStyle.DEFAULT to "默认",
    AppSettings.CornerStyle.ROUND to "圆润",
    AppSettings.CornerStyle.SHARP to "方正",
)

private val cardStyles = listOf(
    AppSettings.CardStyle.FILLED to "填充",
    AppSettings.CardStyle.TONAL to "色调",
    AppSettings.CardStyle.OUTLINED to "描边",
)

private val settingsTabs = listOf("风格化", "配置功能")

@Composable
internal fun SettingsScreen(core: ProxyCore) {
    val settings by AppSettings.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val spatial = Motion.spatial<IntOffset>()
    val effects = Motion.effects<Float>()
    val fastEffects = Motion.fastEffects<Float>()

    Scaffold(
        topBar = { ExpressiveTopBar(title = "设置") },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // 分段式切换：两个分区用同一组形状语言，选中段由弹簧形变。
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                settingsTabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = tab == index,
                        onClick = { tab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = settingsTabs.size),
                        label = {
                            Text(
                                label,
                                style = if (tab == index) {
                                    MaterialTheme.typography.labelLargeEmphasized
                                } else {
                                    MaterialTheme.typography.labelLarge
                                },
                            )
                        },
                    )
                }
            }
            AnimatedContent(
                targetState = tab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    (fadeIn(effects) + slideInHorizontally(spatial) { it / 12 }) togetherWith
                        fadeOut(fastEffects)
                },
                label = "设置分区",
            ) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (page == 0) StyleTab(settings) else ConfigTab(core, settings, snackbar)
                }
            }
        }
    }
}

@Composable
private fun StyleTab(settings: AppSettings.State) {
    SectionCard("外观") {
        SwitchSettingRow(
            title = "动态取色",
            subtitle = "Android 12 及以上使用壁纸配色；关闭后使用下方基准色。",
            checked = settings.dynamicColor,
            onToggle = { AppSettings.update { it.copy(dynamicColor = !it.dynamicColor) } },
        )
        Text("深色模式", style = MaterialTheme.typography.titleSmall)
        SingleChoiceButtonGroup(
            options = listOf(
                AppSettings.DarkMode.SYSTEM to "跟随系统",
                AppSettings.DarkMode.LIGHT to "浅色",
                AppSettings.DarkMode.DARK to "深色",
            ),
            selected = settings.darkMode,
            onSelect = { mode -> AppSettings.update { it.copy(darkMode = mode) } },
        )
        Text("色彩对比度", style = MaterialTheme.typography.titleSmall)
        SingleChoiceButtonGroup(
            options = listOf(
                AppSettings.Contrast.STANDARD to "标准",
                AppSettings.Contrast.HIGH to "高对比",
            ),
            selected = settings.contrast,
            onSelect = { value -> AppSettings.update { it.copy(contrast = value) } },
        )
        SwitchSettingRow(
            title = "减弱动态效果",
            subtitle = "与系统「减少动态效果」设置叠加：所有弹簧改为无回弹的临界阻尼。",
            checked = settings.reduceMotion,
            onToggle = { AppSettings.update { it.copy(reduceMotion = !it.reduceMotion) } },
        )
    }

    SectionCard("主题基准色") {
        Text(
            "仅关闭动态取色时生效；所有颜色角色由 SPEC_2025 引擎生成。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            seedPresets.forEach { (name, value) ->
                val selected = settings.seedArgb == value
                // 色块显示的是该种子经动态取色引擎生成的主色，而不是直接使用种子值。
                val swatch = remember(value) {
                    Spec2025Schemes.build(value, isDark = false).primary
                }
                ExpressiveFilterChip(
                    selected = selected,
                    onClick = { AppSettings.update { it.copy(seedArgb = value) } },
                    label = name,
                    leadingIcon = {
                        Box(
                            modifier = Modifier.size(18.dp).clip(CircleShape).background(swatch),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    },
                )
            }
        }
    }

    SectionCard("形状与卡片") {
        Text("圆角", style = MaterialTheme.typography.titleSmall)
        SingleChoiceButtonGroup(
            options = corners,
            selected = settings.cornerStyle,
            onSelect = { value -> AppSettings.update { it.copy(cornerStyle = value) } },
        )
        Text("卡片样式", style = MaterialTheme.typography.titleSmall)
        SingleChoiceButtonGroup(
            options = cardStyles,
            selected = settings.cardStyle,
            onSelect = { value -> AppSettings.update { it.copy(cardStyle = value) } },
        )
        Text(
            "圆角与卡片样式会立即应用到所有页面的容器与控件。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ConfigTab(core: ProxyCore, settings: AppSettings.State, snackbar: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    var taps by remember { mutableIntStateOf(0) }

    AppRoutingSettings(core, showShizuku = settings.shizukuUnlocked)
    DnsSettings(settings)
    SectionCard("网络与 TUN") {
        SwitchSettingRow(
            title = "手工策略路由",
            subtitle = "auto-route 未建立策略路由时，使用独立路由表。",
            checked = settings.manualPolicyRouting,
            onToggle = { AppSettings.update { it.copy(manualPolicyRouting = !it.manualPolicyRouting) } },
        )
        SwitchSettingRow(
            title = "应用自身流量绕过 TUN",
            subtitle = "订阅拉取和控制请求不经过代理内核。",
            checked = settings.bypassOwnTraffic,
            onToggle = { AppSettings.update { it.copy(bypassOwnTraffic = !it.bypassOwnTraffic) } },
        )
        SwitchSettingRow(
            title = "阻断其他应用访问本机代理端口",
            subtitle = "限制其他应用连接本机的代理与 DNS 端口。",
            checked = settings.blockLocalProxyPorts,
            onToggle = { AppSettings.update { it.copy(blockLocalProxyPorts = !it.blockLocalProxyPorts) } },
        )
        SwitchSettingRow(
            title = "TUN strict-route",
            subtitle = "启用严格路由。部分设备可能不兼容。",
            checked = settings.strictRoute,
            onToggle = { AppSettings.update { it.copy(strictRoute = !it.strictRoute) } },
        )
        Text("TUN 协议栈", style = MaterialTheme.typography.titleSmall)
        SingleChoiceButtonGroup(
            options = listOf("gvisor" to "gvisor", "system" to "system"),
            selected = settings.tunStack,
            onSelect = { stack -> AppSettings.update { it.copy(tunStack = stack) } },
        )
        Text("TUN MTU 上限", style = MaterialTheme.typography.titleSmall)
        SingleChoiceButtonGroup(
            options = listOf(1280 to "1280", 1400 to "1400", 1500 to "1500"),
            selected = settings.tunMtu,
            onSelect = { mtu -> AppSettings.update { it.copy(tunMtu = mtu) } },
        )
        Text(
            "下次启动内核时生效。若小请求正常但大文件上传卡住，可尝试 1280。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    SectionCard("订阅请求") {
        var input by rememberSaveable(settings.subscriptionUserAgent) { mutableStateOf(settings.subscriptionUserAgent) }
        Text(
            "服务端可能按 User-Agent 返回不同配置。修改后请重新拉取订阅。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ExpressiveTextField(
            value = input,
            onValueChange = { input = it },
            label = "User-Agent",
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TonalButton(
                label = "保存",
                enabled = input != settings.subscriptionUserAgent,
                onClick = {
                    input = input.trim().ifBlank { SubscriptionFetcher.DEFAULT_USER_AGENT }
                    AppSettings.update { it.copy(subscriptionUserAgent = input) }
                },
            )
            TextActionButton(
                label = "恢复默认",
                onClick = {
                    input = SubscriptionFetcher.DEFAULT_USER_AGENT
                    AppSettings.update { it.copy(subscriptionUserAgent = SubscriptionFetcher.DEFAULT_USER_AGENT) }
                },
            )
        }
    }
    KernelUpdateSettings()
    if (settings.shizukuUnlocked) {
        ShizukuTunSettings(onHide = {
            AppSettings.update { it.copy(shizukuUnlocked = false) }
            scope.launch { snackbar.showSnackbar("已隐藏实验功能") }
        })
    }
    SectionCard(
        title = "关于",
        onClick = {
            if (settings.shizukuUnlocked) return@SectionCard
            taps += 1
            if (taps >= 5) {
                AppSettings.update { it.copy(shizukuUnlocked = true) }
                taps = 0
                scope.launch { snackbar.showSnackbar("已显示实验功能") }
            }
        },
    ) {
        InfoRow("版本", BuildConfig.VERSION_NAME)
        Text(
            "本应用不创建 VpnService：TUN 设备与路由规则全部通过 root shell 由 mihomo 内核建立，" +
                "因此系统不会出现任何 VPN 连接。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text("代理内核：mihomo", style = MaterialTheme.typography.bodyMedium)
        Text("开发者：ExceSama、GPT、DeepSeek", style = MaterialTheme.typography.bodyMedium)
        if (!settings.shizukuUnlocked && taps in 1..4) {
            Text(
                "再点击 ${5 - taps} 次显示实验功能",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DnsSettings(settings: AppSettings.State) {
    var draft by rememberSaveable(settings.customDns) { mutableStateOf(settings.customDns) }
    val entries = draft.split(',', '\n', '，').map { it.trim() }.filter { it.isNotEmpty() }
    val invalid = entries.filterNot { Dns.isValidEntry(it) }
    val changed = draft.trim() != settings.customDns

    SectionCard("DNS") {
        Text(
            "当前：${Dns.summary(settings)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                AppSettings.DnsPreset.CN to "国内优化",
                AppSettings.DnsPreset.GOOGLE to "Google",
                AppSettings.DnsPreset.CLOUDFLARE to "Cloudflare",
                AppSettings.DnsPreset.CUSTOM to "自定义",
            ).forEach { (preset, label) ->
                ExpressiveFilterChip(
                    selected = settings.dnsPreset == preset,
                    onClick = { AppSettings.update { it.copy(dnsPreset = preset) } },
                    label = label,
                )
            }
        }
        if (settings.dnsPreset == AppSettings.DnsPreset.CUSTOM) {
            ExpressiveTextField(
                value = draft,
                onValueChange = { draft = it },
                label = "自定义 DNS",
                placeholder = "https://dns.google/dns-query, 8.8.8.8",
                supportingText = if (invalid.isEmpty()) {
                    "每行或用逗号分隔；支持 IP、https://（DoH）、tls://（DoT）"
                } else {
                    "无法识别：${invalid.take(3).joinToString("、")}"
                },
                isError = invalid.isNotEmpty(),
                singleLine = false,
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TonalButton(
                    label = "保存",
                    enabled = changed && invalid.isEmpty() && entries.isNotEmpty(),
                    onClick = {
                        AppSettings.update { it.copy(customDns = draft.trim()) }
                        draft = draft.trim()
                    },
                )
                TextActionButton(
                    label = "清空",
                    onClick = {
                        draft = ""
                        AppSettings.update { it.copy(customDns = "") }
                    },
                )
            }
        }
        val effective = Dns.nameservers(settings.copy(customDns = draft, dnsPreset = settings.dnsPreset))
        Text(
            "生效顺序：${effective.joinToString(" → ")}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "TUN 内 any:53 由内核劫持，系统 DNS 设置无需修改；节点域名始终用国内 DNS 解析，" +
                "避免自定义 DoH 在隧道建立前不可达。下次启动内核时生效。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ShizukuTunSettings(onHide: () -> Unit) {
    val shizuku by ShizukuManager.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf("") }

    fun run(action: suspend () -> String?) {
        if (busy) return
        busy = true
        scope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { action() } }
                .getOrElse { "操作失败：${it.message}" }
            message = result ?: "Shizuku UserService 不可用；请确认 Shizuku 已运行并已授权。"
            busy = false
        }
    }

    SectionCard("Shizuku 实验功能") {
        Text(
            "通过 Shizuku UserService 调用隐藏的 TestNetworkManager.createTunInterface，" +
                "与 Shizzi / HotspotXray 同类路径。创建的是热点/网络共享测试 TUN，" +
                "不接管本机应用；本机透明代理仍需 root。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!shizuku.installed) {
            Text("未检测到 Shizuku。", style = MaterialTheme.typography.bodySmall)
        } else {
            Text(
                when {
                    !shizuku.running -> "Shizuku 未运行"
                    !shizuku.permission -> "Shizuku 已运行，尚未授权"
                    else -> "Shizuku 已授权（uid=${shizuku.uid ?: "?"}，${if (shizuku.isRoot) "root" else "shell"}）"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            when {
                !shizuku.running -> TonalButton(
                    label = "打开 Shizuku 并启动服务",
                    onClick = { ShizukuManager.openManager() },
                )
                !shizuku.permission -> TonalButton(
                    label = "授权 Shizuku",
                    onClick = { ShizukuManager.requestPermission() },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TonalButton(
                    label = "检测能力",
                    enabled = shizuku.permission && !busy,
                    onClick = { run { ShizukuManager.probeTun() } },
                )
                TonalButton(
                    label = "创建测试 TUN",
                    enabled = shizuku.permission && !busy,
                    onClick = { run { ShizukuManager.createTun() } },
                )
                TextActionButton(
                    label = "销毁",
                    enabled = shizuku.permission && !busy,
                    onClick = { run { ShizukuManager.destroyTun() } },
                )
            }
            if (busy) WavyLinearProgress(modifier = Modifier.fillMaxWidth())
            if (message.isNotEmpty()) {
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            shizuku.error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        TextActionButton(label = "隐藏实验功能", onClick = onHide)
    }
}
