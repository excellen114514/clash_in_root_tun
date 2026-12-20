package com.roottun.clash.ui.screens

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roottun.clash.core.NodeGroup
import com.roottun.clash.core.NodeMember
import com.roottun.clash.core.NodesUiState
import com.roottun.clash.core.ProxyState
import com.roottun.clash.ui.components.ExpressiveFloatingToolbar
import com.roottun.clash.ui.components.ExpressiveLoading
import com.roottun.clash.ui.components.ExpressiveTopBar
import com.roottun.clash.ui.components.TextActionButton
import com.roottun.clash.ui.components.TonalButton
import com.roottun.clash.ui.components.ToolbarIconButton
import com.roottun.clash.ui.components.WavyLinearProgress
import com.roottun.clash.ui.components.WavyCircularProgress
import com.roottun.clash.ui.components.segmentedItemShapes
import com.roottun.clash.ui.theme.ExpressiveShapes
import com.roottun.clash.ui.theme.AppIcons
import com.roottun.clash.ui.theme.Motion
import com.roottun.clash.ui.theme.animateShapeAsState
import kotlinx.coroutines.delay

@Composable
fun NodesScreen(
    proxyState: ProxyState,
    nodes: NodesUiState,
    commandsEnabled: Boolean,
    onRefresh: () -> Unit,
    onSelect: (NodeGroup, NodeMember) -> Unit,
    onTestGroup: (NodeGroup) -> Unit,
    onTestNode: (String) -> Unit,
    onStartProxy: () -> Unit,
) {
    val list = rememberLazyListState()
    var expanded by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var pendingGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingMember by rememberSaveable { mutableStateOf<String?>(null) }
    var errorAtRequest by rememberSaveable { mutableStateOf<String?>(null) }
    var deadline by rememberSaveable { mutableLongStateOf(0L) }
    val confirmed = pendingGroup?.let { name -> nodes.groups.firstOrNull { it.name == name }?.now }
    LaunchedEffect(pendingGroup, pendingMember, confirmed, nodes.error, proxyState.running) {
        if (pendingGroup != null) {
            if (proxyState.running && confirmed != pendingMember && nodes.error == errorAtRequest) {
                // 控制器不返回操作句柄；即使连续失败产生相同错误，也允许在读超时后重试。
                delay((deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
            }
            pendingGroup = null
            pendingMember = null
        }
    }
    // 工具栏随列表滚动收起为单个主操作，回到顶部时展开。
    val toolbarExpanded by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }

    Scaffold(
        topBar = {
            ExpressiveTopBar(
                title = "节点",
                actions = {
                    ToolbarIconButton(
                        icon = Icons.Filled.Refresh,
                        contentDescription = "刷新节点列表",
                        enabled = proxyState.running && !nodes.loading && pendingGroup == null,
                        onClick = onRefresh,
                    )
                },
            )
        },
    ) { padding ->
        if (!proxyState.running || nodes.groups.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when {
                        proxyState.busy || (proxyState.running && nodes.loading) -> {
                            ExpressiveLoading()
                            Text(
                                if (proxyState.busy) proxyState.statusText else "正在读取节点…",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        !proxyState.running -> {
                            Text("代理未运行", style = MaterialTheme.typography.headlineSmallEmphasized)
                            Text(
                                "启动代理后即可查看策略组、切换节点和测速。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TonalButton(label = "启动代理", enabled = commandsEnabled, onClick = onStartProxy)
                        }
                        else -> {
                            Text(
                                if (nodes.error == null) "没有可用的策略组" else "读取节点失败",
                                style = MaterialTheme.typography.headlineSmallEmphasized,
                            )
                            nodes.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            TonalButton(label = "重新读取", onClick = onRefresh)
                        }
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(
                    state = list,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item(key = "intro") {
                        Text(
                            "展开策略组查看节点。手动选择组可切换节点，其他组由内核自动选择。",
                            modifier = Modifier.padding(bottom = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (nodes.loading) item(key = "progress") { WavyLinearProgress(Modifier.fillMaxWidth()) }
                    nodes.error?.let { error ->
                        item(key = "error") { Text(error, color = MaterialTheme.colorScheme.error) }
                    }
                    nodes.groups.forEach { group ->
                        val open = group.name in expanded
                        item(key = "group:${group.name}", contentType = "group") {
                            GroupHeader(
                                group = group,
                                expanded = open,
                                nodes = nodes,
                                onExpand = {
                                    expanded = ArrayList(expanded).apply { if (!remove(group.name)) add(group.name) }
                                },
                                onTest = { onTestGroup(group) },
                            )
                        }
                        if (open) {
                            items(
                                count = group.members.size,
                                key = { index -> "member:${group.name.length}:${group.name}:$index" },
                                contentType = { "member" },
                            ) { index ->
                                val member = group.members[index]
                                MemberRow(
                                    member = member,
                                    selected = member.name == group.now,
                                    selectable = group.selectable && pendingGroup == null && !nodes.loading,
                                    pending = pendingGroup == group.name && pendingMember == member.name,
                                    delayMs = nodes.delays[member.name],
                                    testing = member.name in nodes.testing,
                                    index = index,
                                    count = group.members.size,
                                    onSelect = {
                                        if (pendingGroup == null && group.selectable && group.now != member.name && !nodes.loading) {
                                            errorAtRequest = nodes.error
                                            deadline = SystemClock.elapsedRealtime() + 11_000L
                                            pendingMember = member.name
                                            pendingGroup = group.name
                                            onSelect(group, member)
                                        }
                                    },
                                    onTest = { onTestNode(member.name) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
                ExpressiveFloatingToolbar(
                    expanded = toolbarExpanded,
                    primaryActionIcon = Icons.Filled.Refresh,
                    primaryActionDescription = "刷新节点列表",
                    onPrimaryAction = onRefresh,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                ) {
                    ToolbarIconButton(
                        icon = AppIcons.Speed,
                        contentDescription = "测速全部策略组",
                        enabled = !nodes.loading,
                        onClick = { nodes.groups.forEach(onTestGroup) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(
    group: NodeGroup,
    expanded: Boolean,
    nodes: NodesUiState,
    onExpand: () -> Unit,
    onTest: () -> Unit,
) {
    val angle by animateFloatAsState(if (expanded) 180f else 0f, Motion.spatial(), label = "展开指示")
    val testing = group.members.any { it.name in nodes.testing }
    // 展开态：形状放大圆角，标题切换为强调字重。
    val shape by animateShapeAsState(
        target = if (expanded) ExpressiveShapes.heroCard() else ExpressiveShapes.card(),
        spec = Motion.spatial(),
        label = "group-shape",
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(role = Role.Button, onClick = onExpand)
                .semantics { stateDescription = if (expanded) "已展开" else "已收起" }
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    group.name,
                    style = if (expanded) {
                        MaterialTheme.typography.titleMediumEmphasized
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${typeLabel(group.type)} · ${group.members.size} 个节点",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    "当前：${group.now ?: "未选择"}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            group.now?.let { LatencyBadge(nodes.delays[it], it in nodes.testing) }
            TextActionButton(label = "测速", enabled = !testing && group.members.isNotEmpty(), onClick = onTest)
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.rotate(angle))
        }
    }
}

@Composable
private fun MemberRow(
    member: NodeMember,
    selected: Boolean,
    selectable: Boolean,
    pending: Boolean,
    delayMs: Int?,
    testing: Boolean,
    index: Int,
    count: Int,
    onSelect: () -> Unit,
    onTest: () -> Unit,
    modifier: Modifier,
) {
    // 分段式列表项：选中态由列表项自带的形状形变与色调表达。
    SegmentedListItem(
        selected = selected,
        onClick = onSelect,
        shapes = segmentedItemShapes(index, count),
        modifier = modifier.fillMaxWidth(),
        enabled = selectable || selected,
        supportingContent = {
            Text(
                if (pending) "正在切换…" else member.type,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LatencyBadge(delayMs, testing)
                ToolbarIconButton(
                    icon = Icons.Filled.PlayArrow,
                    contentDescription = "为${member.name}测速",
                    enabled = !testing,
                    onClick = onTest,
                )
            }
        },
        content = {
            Text(
                member.name,
                style = if (selected) {
                    MaterialTheme.typography.bodyLargeEmphasized
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun LatencyBadge(delayMs: Int?, testing: Boolean) {
    when {
        testing -> WavyCircularProgress(modifier = Modifier.size(18.dp))
        delayMs != null -> Text(
            text = if (delayMs > 0) "$delayMs ms" else "超时",
            style = MaterialTheme.typography.labelMediumEmphasized,
            color = when (delayMs) {
                in 1..299 -> MaterialTheme.colorScheme.primary
                in 300..799 -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.error
            },
        )
    }
}

private fun typeLabel(type: String): String = when (type.lowercase()) {
    "selector" -> "手动选择"
    "urltest" -> "自动测速"
    "fallback" -> "故障转移"
    "loadbalance" -> "负载均衡"
    "relay" -> "链式代理"
    "direct" -> "直连"
    "reject" -> "拒绝"
    "compatible" -> "兼容"
    else -> type
}
