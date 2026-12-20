package com.roottun.clash.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.roottun.clash.core.ProxyState
import com.roottun.clash.core.ProxyStatus
import com.roottun.clash.core.Subscription
import com.roottun.clash.core.TrafficSnapshot
import com.roottun.clash.core.formatBytes
import com.roottun.clash.core.formatRate
import com.roottun.clash.ui.components.ExpressiveCard
import com.roottun.clash.ui.components.ExpressiveButtonGroup
import com.roottun.clash.ui.components.ExpressiveSplitButton
import com.roottun.clash.ui.components.SegmentedInfoList
import com.roottun.clash.ui.components.SplitMenuItem
import com.roottun.clash.ui.components.StatusBadge
import com.roottun.clash.ui.components.SwitchSettingRow
import com.roottun.clash.ui.components.TonalButton
import com.roottun.clash.ui.components.WavyLinearProgress
import com.roottun.clash.ui.theme.AppIcons
import com.roottun.clash.ui.theme.ExpressiveShapes
import com.roottun.clash.ui.theme.Motion
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: ProxyState,
    subscriptions: List<Subscription>,
    traffic: TrafficSnapshot,
    showTrafficInNotification: Boolean,
    commandsEnabled: Boolean,
    onToggle: () -> Unit,
    onRestart: () -> Unit,
    onRefreshSubscription: () -> Unit,
    onOpenLogs: () -> Unit,
    onRetryRoot: () -> Unit,
    onToggleTrafficNotification: () -> Unit,
) {
    // 大标题灵活工具栏：向下滚动时用弹簧收起，向上滚动时展开。
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Root TUN Clash", style = MaterialTheme.typography.titleLargeEmphasized) },
                subtitle = {
                    Text(
                        text = state.statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusCard(
                state = state,
                commandsEnabled = commandsEnabled,
                onToggle = onToggle,
                onRestart = onRestart,
                onRefreshSubscription = onRefreshSubscription,
                onOpenLogs = onOpenLogs,
                onRetryRoot = onRetryRoot,
            )

            TrafficCard(
                traffic = traffic,
                showInNotification = showTrafficInNotification,
                running = state.running,
                onToggleNotification = onToggleTrafficNotification,
            )

            SubscriptionSummaryCard(
                state = state,
                subscriptions = subscriptions,
            )

            QuickActionsCard(
                commandsEnabled = commandsEnabled,
                onRestart = onRestart,
                onOpenLogs = onOpenLogs,
            )

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StatusCard(
    state: ProxyState,
    commandsEnabled: Boolean,
    onToggle: () -> Unit,
    onRestart: () -> Unit,
    onRefreshSubscription: () -> Unit,
    onOpenLogs: () -> Unit,
    onRetryRoot: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val running = state.running || state.status == ProxyStatus.STARTING
    val spatial = Motion.spatial<IntOffset>()
    val effects = Motion.effects<Float>()
    val fastEffects = Motion.fastEffects<Float>()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.startedAt, state.running) {
        if (state.running && state.startedAt > 0) {
            while (true) {
                now = System.currentTimeMillis()
                delay(1_000)
            }
        }
    }

    ExpressiveCard(
        shape = ExpressiveShapes.heroCard(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = colorScheme.surfaceContainerHigh,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusBadge(status = state.status)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AnimatedContent(
                    targetState = state.statusText,
                    transitionSpec = {
                        (fadeIn(effects) + slideInVertically(spatial) { it / 3 }) togetherWith
                            fadeOut(fastEffects)
                    },
                    label = "启停状态",
                ) { title ->
                    Text(title, style = MaterialTheme.typography.headlineSmallEmphasized)
                }
                Text(
                    text = state.detail.ifBlank {
                        when (state.status) {
                            ProxyStatus.RUNNING -> "mihomo 正在接管 TUN 流量"
                            ProxyStatus.STOPPED -> "打开开关以启动代理"
                            ProxyStatus.ERROR -> "请查看日志控制台中的错误详情"
                            else -> "正在处理…"
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }

        AnimatedVisibility(visible = state.busy, enter = fadeIn(Motion.effects()), exit = fadeOut(Motion.fastEffects())) {
            WavyLinearProgress(modifier = Modifier.fillMaxWidth())
        }

        state.error?.let { message ->
            Surface(
                color = colorScheme.errorContainer,
                contentColor = colorScheme.onErrorContainer,
                shape = ExpressiveShapes.banner(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("启动/运行错误", style = MaterialTheme.typography.labelLargeEmphasized)
                    Text(message, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // 关键操作：分离按钮。主动作保持最高强调，次级动作收进尾部菜单。
        ExpressiveSplitButton(
            primaryLabel = if (running) "停止代理" else "启动代理",
            primaryIcon = if (running) AppIcons.Stop else Icons.Filled.PlayArrow,
            onPrimaryClick = onToggle,
            enabled = commandsEnabled,
            menuItems = listOf(
                SplitMenuItem("重启内核", onRestart, Icons.Filled.Refresh),
                SplitMenuItem("刷新订阅", onRefreshSubscription, Icons.Filled.Refresh),
                SplitMenuItem("打开日志控制台", onOpenLogs),
            ),
        )

        val rows = buildList {
            add("Root 权限" to when (state.rootGranted) {
                true -> "已授权（uid=0）"
                false -> "未授权"
                null -> "检测中…"
            })
            add("TUN 设备" to (state.tunDevice ?: "—"))
            add("内核 PID" to (state.kernelPid?.toString() ?: "—"))
            add("本地监听" to if (state.running) "无（仅 TUN + unix socket）" else "—")
            add("内核版本" to (state.kernelVersion ?: "—"))
            if (state.running && state.startedAt > 0) {
                add("运行时长" to formatDuration(now - state.startedAt))
            }
        }
        SegmentedInfoList(rows = rows)

        if (state.rootGranted == false) {
            Surface(
                color = colorScheme.secondaryContainer,
                contentColor = colorScheme.onSecondaryContainer,
                shape = ExpressiveShapes.banner(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("未获得 Root 权限", style = MaterialTheme.typography.labelLargeEmphasized)
                    Text(
                        "本机 TUN 代理必须 root：请用 Magisk / KernelSU 等授予 su；模拟器（如 MuMu）需先在设置中开启 Root。" +
                            "Shizuku 只能补充应用列表和创建测试 TUN，无法替代 root 接管本机流量。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TonalButton(label = "重新检测 Root 权限", onClick = onRetryRoot)
                }
            }
        }
    }
}

private fun formatDuration(millis: Long): String {
    val seconds = (millis / 1000).coerceAtLeast(0)
    return when {
        seconds < 60 -> "${seconds} 秒"
        seconds < 3600 -> "${seconds / 60} 分 ${seconds % 60} 秒"
        else -> "${seconds / 3600} 时 ${(seconds % 3600) / 60} 分"
    }
}

@Composable
private fun TrafficCard(
    traffic: TrafficSnapshot,
    showInNotification: Boolean,
    running: Boolean,
    onToggleNotification: () -> Unit,
) {
    ExpressiveCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("流量统计", style = MaterialTheme.typography.titleMediumEmphasized, modifier = Modifier.weight(1f))
            Text(
                if (running) "本次运行" else "未运行",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TrafficStat(
                label = "上传",
                total = traffic.uploadTotal,
                rate = traffic.uploadRate,
                icon = AppIcons.Upload,
                modifier = Modifier.weight(1f),
            )
            TrafficStat(
                label = "下载",
                total = traffic.downloadTotal,
                rate = traffic.downloadRate,
                icon = AppIcons.Download,
                modifier = Modifier.weight(1f),
            )
        }
        SwitchSettingRow(
            title = "在通知栏显示流量",
            subtitle = "代理运行时，在前台通知中显示累计流量与速率。",
            checked = showInNotification,
            onToggle = onToggleNotification,
        )
        if (!running) {
            Text(
                "启动代理后开始统计本次运行流量。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrafficStat(label: String, total: Long, rate: Long, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // 数字是这一屏最需要被看到的信息：强调字重 + 等宽感。
            Text(formatBytes(total), style = MaterialTheme.typography.titleLargeEmphasized)
            Text(
                formatRate(rate),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SubscriptionSummaryCard(state: ProxyState, subscriptions: List<Subscription>) {
    val active = subscriptions.firstOrNull { it.active }
    ExpressiveCard(modifier = Modifier.fillMaxWidth()) {
        Text("当前订阅", style = MaterialTheme.typography.titleMediumEmphasized)
        SegmentedInfoList(
            rows = listOf(
                "名称" to (state.activeSubName ?: active?.name ?: "未配置（启动时使用 DIRECT 自检）"),
                "来源" to (active?.sourceLabel ?: "—"),
                "节点数" to (active?.nodeCount?.toString() ?: "—"),
                "更新时间" to (active?.fetchedAtText ?: "—"),
            ),
        )
        if (active == null) {
            Text(
                "提示：前往「订阅」页添加 Clash/mihomo 订阅后重启内核即可生效。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (!active.enabled) {
            Text(
                "该订阅当前被禁用，但仍是活动订阅。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun QuickActionsCard(commandsEnabled: Boolean, onRestart: () -> Unit, onOpenLogs: () -> Unit) {
    ExpressiveCard(modifier = Modifier.fillMaxWidth()) {
        Text("快捷操作", style = MaterialTheme.typography.titleMediumEmphasized)
        // 连接式按钮组：按压时各按钮形状独立形变。
        ExpressiveButtonGroup(modifier = Modifier.fillMaxWidth()) {
            clickableItem(
                onClick = onRestart,
                label = "重启内核",
                icon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                enabled = commandsEnabled,
            )
            clickableItem(
                onClick = onOpenLogs,
                label = "打开日志控制台",
            )
        }
    }
}

@Composable
internal fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMediumEmphasized,
            textAlign = TextAlign.End,
        )
    }
}
