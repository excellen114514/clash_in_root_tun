package com.roottun.clash.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.roottun.clash.core.AppSettings
import com.roottun.clash.ui.theme.ExpressiveShapes
import com.roottun.clash.ui.theme.LocalCardStyle
import com.roottun.clash.ui.theme.Motion

/** 卡片：统一的形状与色调，容器颜色由调用方按层级选择。 */
@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    shape: Shape = ExpressiveShapes.card(),
    colors: CardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = shape,
        colors = colors,
        border = border,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/** 设置分区卡片：标题使用强调字重并带 heading 语义，外观跟随「卡片样式」设置。 */
@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardStyle = LocalCardStyle.current
    val colors = when (cardStyle) {
        AppSettings.CardStyle.FILLED -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        )
        AppSettings.CardStyle.TONAL -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
        AppSettings.CardStyle.OUTLINED -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }
    ExpressiveCard(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = ExpressiveShapes.card(),
        colors = colors,
        border = if (cardStyle == AppSettings.CardStyle.OUTLINED) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        } else {
            null
        },
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}

/** 分段式列表的形状：首 / 中 / 尾项使用不同圆角，选中与按压时形变。 */
@Composable
fun segmentedItemShapes(index: Int, count: Int): ListItemShapes =
    ListItemDefaults.segmentedShapes(
        index = index,
        count = count,
        defaultShapes = ExpressiveShapes.listItem(),
    )

/**
 * 静态信息的分段式列表：每一行独立成段，首 / 中 / 尾段使用不同圆角。
 *
 * 标签用次要色调，值用正文强调字重，建立「标签 → 值」的层级。
 */
@Composable
fun SegmentedInfoList(rows: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val colors = ListItemDefaults.segmentedColors()
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        rows.forEachIndexed { index, (label, value) ->
            SegmentedRow(index = index, count = rows.size) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.supportingContentColor(
                            enabled = true,
                            selected = false,
                            dragged = false,
                        ),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = value,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMediumEmphasized,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }
}

/** 分段式列表中的一段：形状由位置决定，内容由调用方提供。 */
@Composable
fun SegmentedRow(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shapes = segmentedItemShapes(index, count)
    val colors = ListItemDefaults.segmentedColors()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shapes.shape,
        color = colors.containerColor,
        contentColor = colors.contentColor,
        content = content,
    )
}

/** 顶部应用栏：标题使用强调字重，操作项为形变图标按钮。 */
@Composable
fun ExpressiveTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLargeEmphasized) },
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
    )
}

/**
 * 灵活工具栏：悬浮在内容之上，尾部是主操作 FAB，展开时显示一组关联操作。
 *
 * 展开 / 收起由 M3 工具栏自带的弹簧形变驱动。
 */
@Composable
fun ExpressiveFloatingToolbar(
    expanded: Boolean,
    primaryActionIcon: ImageVector,
    primaryActionDescription: String,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit,
) {
    HorizontalFloatingToolbar(
        expanded = expanded,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onPrimaryAction,
                shape = ExpressiveShapes.pill,
            ) {
                Icon(primaryActionIcon, contentDescription = primaryActionDescription)
            }
        },
        modifier = modifier,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        shape = ExpressiveShapes.toolbar(),
        content = actions,
    )
}

/** 表单输入框：统一的圆角层级；错误态使用错误色（仅用于真正的输入错误）。 */
@Composable
fun ExpressiveTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        isError = isError,
        shape = ExpressiveShapes.field(),
        label = { Text(label) },
        placeholder = placeholder?.let { text -> { Text(text) } },
        supportingText = supportingText?.let { text ->
            {
                Text(
                    text,
                    color = if (isError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        },
    )
}

/**
 * 对话框：进入 / 退出都使用弹簧（缩放 + 透明度），容器使用对话框形状层级。
 *
 * 确认 / 取消按钮通过回调拿到 [dismiss]，这样退出动画播放完才会真正关闭；
 * 点击遮罩或返回键同样走退出动画。
 */
@Composable
fun ExpressiveDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable (dismiss: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable (dismiss: () -> Unit) -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val visibility = remember { MutableTransitionState(false).apply { targetState = true } }
    var dismissing by remember { mutableStateOf(false) }
    val dismiss: () -> Unit = {
        if (!dismissing) {
            dismissing = true
            // 先驱动退出动画，动画结束（currentState == false）后才通知调用方移除对话框。
            visibility.targetState = false
        }
    }
    LaunchedEffect(dismissing, visibility.currentState) {
        if (dismissing && !visibility.currentState) onDismissRequest()
    }
    BasicAlertDialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        AnimatedVisibility(
            visibleState = visibility,
            enter = scaleIn(Motion.spatial(), initialScale = 0.8f) + fadeIn(Motion.effects()),
            exit = scaleOut(Motion.fastSpatial(), targetScale = 0.9f) + fadeOut(Motion.fastEffects()),
        ) {
            Surface(
                modifier = modifier.widthIn(min = 280.dp, max = 560.dp),
                shape = ExpressiveShapes.dialog(),
                color = AlertDialogDefaults.containerColor,
                tonalElevation = AlertDialogDefaults.TonalElevation,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    icon?.let {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) { it() }
                    }
                    title?.let {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CompositionLocalProvider(
                                LocalContentColor provides AlertDialogDefaults.titleContentColor,
                            ) { it() }
                        }
                    }
                    text?.let {
                        CompositionLocalProvider(
                            LocalContentColor provides AlertDialogDefaults.textContentColor,
                        ) { it() }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        dismissButton?.invoke { dismiss() }
                        confirmButton(dismiss)
                    }
                }
            }
        }
    }
}
