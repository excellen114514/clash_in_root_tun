package com.roottun.clash.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonGroupScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.roottun.clash.ui.theme.ExpressiveShapes

/**
 * 按钮：统一使用 [ExpressiveShapes.button]（静止胶囊、按压收紧），关键操作用中等尺寸 + 强调字重。
 */
@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val height = ButtonDefaults.MediumContainerHeight
    Button(
        onClick = onClick,
        shapes = ExpressiveShapes.button(),
        modifier = modifier.height(height),
        enabled = enabled,
        contentPadding = ButtonDefaults.contentPaddingFor(height),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLargeEmphasized)
    }
}

@Composable
fun TonalButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    FilledTonalButton(
        onClick = onClick,
        shapes = ExpressiveShapes.button(),
        modifier = modifier,
        enabled = enabled,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.iconSizeFor(ButtonDefaults.MinHeight)))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun OutlinedActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    OutlinedButton(
        onClick = onClick,
        shapes = ExpressiveShapes.button(),
        modifier = modifier,
        enabled = enabled,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.iconSizeFor(ButtonDefaults.MinHeight)))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun TextActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    TextButton(
        onClick = onClick,
        shapes = ExpressiveShapes.button(),
        modifier = modifier,
        enabled = enabled,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.iconSizeFor(ButtonDefaults.MinHeight)))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** 破坏性操作：只在删除 / 清空这类不可撤销动作上使用错误色。 */
@Composable
fun DestructiveTextButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    TextButton(
        onClick = onClick,
        shapes = ExpressiveShapes.button(),
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.iconSizeFor(ButtonDefaults.MinHeight)))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** 工具栏图标按钮：按压时形状收紧。 */
@Composable
fun ToolbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        shapes = ExpressiveShapes.iconButton(),
        modifier = modifier,
        enabled = enabled,
    ) {
        Icon(icon, contentDescription = contentDescription)
    }
}

/** 分离按钮的次级菜单项。 */
data class SplitMenuItem(
    val label: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val destructive: Boolean = false,
)

/**
 * 分离按钮：主操作（启动 / 停止）保持最高强调，关联的次级操作收进尾部菜单。
 *
 * 尾部按钮的选中态会把形状形变为全圆（[SplitButtonDefaults.trailingButtonShapesFor]），
 * 菜单项使用统一的菜单形状；破坏性项使用错误色。
 */
@Composable
fun ExpressiveSplitButton(
    primaryLabel: String,
    primaryIcon: ImageVector,
    onPrimaryClick: () -> Unit,
    menuItems: List<SplitMenuItem>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val height = ButtonDefaults.MediumContainerHeight
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.LeadingButton(
                    onClick = onPrimaryClick,
                    modifier = Modifier.height(height),
                    enabled = enabled,
                    shapes = SplitButtonDefaults.leadingButtonShapesFor(height),
                    contentPadding = SplitButtonDefaults.leadingButtonContentPaddingFor(height),
                ) {
                    Icon(
                        primaryIcon,
                        contentDescription = null,
                        modifier = Modifier.size(SplitButtonDefaults.leadingButtonIconSizeFor(height)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(primaryLabel, style = MaterialTheme.typography.labelLargeEmphasized)
                }
            },
            trailingButton = {
                SplitButtonDefaults.TrailingButton(
                    checked = expanded,
                    onCheckedChange = { expanded = it },
                    modifier = Modifier.height(height),
                    enabled = enabled,
                    shapes = SplitButtonDefaults.trailingButtonShapesFor(height),
                    contentPadding = SplitButtonDefaults.trailingButtonContentPaddingFor(height),
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "更多操作",
                        modifier = Modifier.size(SplitButtonDefaults.trailingButtonIconSizeFor(height)),
                    )
                }
            },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            menuItems.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label) },
                    onClick = {
                        expanded = false
                        item.onClick()
                    },
                    shape = ExpressiveShapes.menuItem(),
                    leadingIcon = item.icon?.let { vector -> { Icon(vector, contentDescription = null) } },
                    colors = if (item.destructive) {
                        MenuDefaults.itemColors(
                            textColor = MaterialTheme.colorScheme.error,
                            leadingIconColor = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        MenuDefaults.itemColors()
                    },
                )
            }
        }
    }
}

/**
 * 单选按钮组：连接式按钮，选项之间有统一的间距；选中项在组内收紧为方形，形成形变切换。
 */
@Composable
fun <T> SingleChoiceButtonGroup(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    ExpressiveButtonGroup(modifier = modifier) {
        options.forEach { (value, label) ->
            toggleableItem(
                checked = value == selected,
                label = label,
                onCheckedChange = { if (it) onSelect(value) },
                enabled = enabled,
            )
        }
    }
}

/**
 * 连接式按钮组：连接排布，放不下的项收进溢出菜单。
 *
 * 说明：M3 按钮组默认会在按压时放大当前项并压缩相邻项（expandedRatio > 0）。压缩会让
 * 相邻按钮的宽度变窄，中文标签随之折行甚至逐字竖排。这里把 `expandedRatio` 设为 0，
 * 保持每项按内容定宽（单行），按压反馈由按钮自身的状态层与选中形变承担。
 */
@Composable
fun ExpressiveButtonGroup(
    modifier: Modifier = Modifier,
    content: ButtonGroupScope.() -> Unit,
) {
    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) },
        modifier = modifier,
        expandedRatio = 0f,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        content = content,
    )
}

/** 形变芯片：未选为圆角矩形，选中后变成胶囊，标签切换为强调字重。 */
@Composable
fun ExpressiveFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                label,
                style = if (selected) {
                    MaterialTheme.typography.labelLargeEmphasized
                } else {
                    MaterialTheme.typography.labelLarge
                },
            )
        },
        shapes = ExpressiveShapes.chip(),
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
    )
}

/** 切换控件：拇指内带状态图标，开 / 关的形变由 M3 开关自带的弹簧驱动。 */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Filled.Check else Icons.Filled.Close,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
    )
}

/**
 * 一行「标题 + 说明 + 开关」：整行可点，语义为 Switch。
 *
 * 基于 M3 列表项的 checked 重载：按压 / 选中时形状由 [shapes] 弹簧形变。
 */
@Composable
fun SwitchSettingRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shapes: ListItemShapes = ExpressiveShapes.listItem(),
) {
    ListItem(
        checked = checked,
        onCheckedChange = { onToggle() },
        modifier = modifier,
        enabled = enabled,
        shapes = shapes,
        // 行本身不额外铺底色（由所在卡片提供）；开启时用色调容器 + 胶囊形变表达选中，
        // 强调色留给主操作，避免整页开关都变成强调色块。
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
        trailingContent = {
            ExpressiveSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
        },
        supportingContent = if (subtitle.isNullOrBlank()) {
            null
        } else {
            {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        content = { Text(title, style = MaterialTheme.typography.bodyLarge) },
    )
}
