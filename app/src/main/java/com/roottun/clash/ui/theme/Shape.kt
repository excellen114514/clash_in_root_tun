package com.roottun.clash.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ChipShapes
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.IconToggleButtonShapes
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon

/**
 * 扩展形状库：所有容器与控件的形状都从这里取，保证同一套形状语言。
 *
 * 规则：
 * - 静止态使用 [MaterialTheme.shapes] 的圆角层级（随「圆角」设置变化）；
 * - 按压 / 选中 / 展开等状态使用不同的目标形状，由组件自带的弹簧形变（或 [animateShapeAsState]）过渡；
 * - 需要更强烈表达的时刻（状态徽标、加载指示）使用 [MaterialShapes] 多边形形变。
 */
object ExpressiveShapes {

    /** 全圆胶囊：按钮、芯片选中态、导航指示器、工具栏。 */
    val pill: CornerBasedShape get() = CircleShape

    /** 按钮：静止为胶囊，按压时四角收紧。 */
    @Composable
    fun button(): ButtonShapes = ButtonShapes(
        shape = pill,
        pressedShape = MaterialTheme.shapes.small,
    )

    /** 形变切换按钮：未选为胶囊，选中后收紧为圆角方形。 */
    @Composable
    fun toggleButton(): ToggleButtonShapes = ToggleButtonShapes(
        shape = pill,
        pressedShape = MaterialTheme.shapes.small,
        checkedShape = MaterialTheme.shapes.medium,
    )

    /** 形变芯片：未选为圆角矩形，选中后变成胶囊。 */
    @Composable
    fun chip(): ChipShapes = ChipShapes(
        shape = MaterialTheme.shapes.medium,
        selectedShape = pill,
        pressedShape = MaterialTheme.shapes.small,
    )

    /** 图标按钮：静止为圆形，按压收紧。 */
    @Composable
    fun iconButton(): IconButtonShapes = IconButtonShapes(
        shape = pill,
        pressedShape = MaterialTheme.shapes.medium,
    )

    /** 图标切换按钮：选中后收紧。 */
    @Composable
    fun iconToggleButton(): IconToggleButtonShapes = IconToggleButtonShapes(
        shape = pill,
        pressedShape = MaterialTheme.shapes.medium,
        checkedShape = MaterialTheme.shapes.medium,
    )

    /** 独立列表项：选中态放大圆角，按压收紧。 */
    @Composable
    fun listItem(): ListItemShapes = ListItemShapes(
        shape = MaterialTheme.shapes.medium,
        selectedShape = pill,
        pressedShape = MaterialTheme.shapes.small,
        focusedShape = MaterialTheme.shapes.medium,
        hoveredShape = MaterialTheme.shapes.medium,
        draggedShape = MaterialTheme.shapes.large,
    )

    /** 卡片。 */
    @Composable
    fun card(): Shape = MaterialTheme.shapes.large

    /** 主视觉卡片（状态、流量）。 */
    @Composable
    fun heroCard(): Shape = MaterialTheme.shapes.extraLarge

    /** 对话框。 */
    @Composable
    fun dialog(): Shape = MaterialTheme.shapes.extraLarge

    /** 表单输入框。 */
    @Composable
    fun field(): Shape = MaterialTheme.shapes.large

    /** 菜单项。 */
    @Composable
    fun menuItem(): Shape = MaterialTheme.shapes.small

    /** 菜单容器。 */
    @Composable
    fun menu(): Shape = MaterialTheme.shapes.medium

    /** 浮动工具栏。 */
    @Composable
    fun toolbar(): Shape = pill

    /** 提示条 / 横幅。 */
    @Composable
    fun banner(): Shape = MaterialTheme.shapes.large
}

/** 两个圆角形状之间的插值形状：用于自定义容器的状态形变。 */
private class InterpolatedShape(
    private val from: CornerBasedShape,
    private val to: CornerBasedShape,
    private val fraction: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val start = from.createOutline(size, layoutDirection, density)
        val stop = to.createOutline(size, layoutDirection, density)
        if (start is Outline.Rounded && stop is Outline.Rounded) {
            val a = start.roundRect
            val b = stop.roundRect
            return Outline.Rounded(
                RoundRect(
                    rect = Rect(a.left, a.top, a.right, a.bottom),
                    topLeft = a.topLeftCornerRadius.lerp(b.topLeftCornerRadius, fraction),
                    topRight = a.topRightCornerRadius.lerp(b.topRightCornerRadius, fraction),
                    bottomRight = a.bottomRightCornerRadius.lerp(b.bottomRightCornerRadius, fraction),
                    bottomLeft = a.bottomLeftCornerRadius.lerp(b.bottomLeftCornerRadius, fraction),
                ),
            )
        }
        return if (fraction < 0.5f) start else stop
    }
}

private fun CornerRadius.lerp(other: CornerRadius, fraction: Float): CornerRadius = CornerRadius(
    x = x + (other.x - x) * fraction,
    y = y + (other.y - y) * fraction,
)

private fun interpolateShape(from: Shape, to: Shape, fraction: Float): Shape = when {
    from == to || fraction >= 1f -> to
    fraction <= 0f -> from
    from is CornerBasedShape && to is CornerBasedShape -> InterpolatedShape(from, to, fraction)
    else -> if (fraction < 0.5f) from else to
}

/**
 * 形状形变：目标形状变化时用弹簧在两个形状之间过渡（不是淡入淡出，也不是固定时长）。
 *
 * @param target 当前状态对应的目标形状
 * @param spec 空间弹簧；默认取主题的默认空间弹簧
 */
@Composable
fun animateShapeAsState(
    target: Shape,
    spec: FiniteAnimationSpec<Float> = Motion.spatial(),
    label: String = "shape-morph",
): State<Shape> {
    val from = remember { mutableStateOf(target) }
    val to = remember { mutableStateOf(target) }
    val progress = remember(label) { Animatable(1f) }
    LaunchedEffect(target, spec) {
        if (target != to.value) {
            from.value = to.value
            to.value = target
            progress.snapTo(0f)
            progress.animateTo(1f, spec)
        }
    }
    return remember(label) {
        derivedStateOf { interpolateShape(from.value, to.value, progress.value) }
    }
}

/** [MaterialShapes] 多边形之间的形变形状（graphics-shapes Morph），进度由调用方用弹簧驱动。 */
class PolygonMorphShape(
    private val morph: Morph,
    private val progress: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        morph.toPath(progress = progress, path = path)
        path.transform(Matrix().apply { scale(x = size.width, y = size.height) })
        path.translate(size.center - path.getBounds().center)
        return Outline.Generic(path)
    }
}

/** 记住一个多边形形变形状。 */
@Composable
fun rememberPolygonMorph(from: RoundedPolygon, to: RoundedPolygon, progress: Float): Shape =
    remember(from, to, progress) { PolygonMorphShape(Morph(from, to), progress) }
