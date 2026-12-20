package com.roottun.clash.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.roottun.clash.core.ProxyStatus
import com.roottun.clash.ui.theme.Motion
import com.roottun.clash.ui.theme.rememberPolygonMorph

/** 波浪形线性进度：不确定态（进行中）或确定态（[progress] 0..1）。 */
@Composable
fun WavyLinearProgress(modifier: Modifier = Modifier, progress: Float? = null) {
    if (progress == null) {
        LinearWavyProgressIndicator(modifier = modifier)
    } else {
        LinearWavyProgressIndicator(progress = { progress }, modifier = modifier)
    }
}

/** 波浪形圆形进度：小范围内的进行中状态。 */
@Composable
fun WavyCircularProgress(modifier: Modifier = Modifier, progress: Float? = null) {
    if (progress == null) {
        CircularWavyProgressIndicator(modifier = modifier)
    } else {
        CircularWavyProgressIndicator(progress = { progress }, modifier = modifier)
    }
}

/** 形变加载指示器：用于按钮内、列表占位与空状态。 */
@Composable
fun ExpressiveLoading(modifier: Modifier = Modifier, size: Dp = 48.dp) {
    LoadingIndicator(modifier = modifier.size(size))
}

/**
 * 多边形形变：目标形状变化时，用空间弹簧在两个 [MaterialShapes] 多边形之间过渡。
 *
 * 用于状态徽标这类需要强表达的容器；普通控件的形变由组件自带的 shapes 参数完成。
 */
@Composable
fun animatedPolygonMorph(
    target: RoundedPolygon,
    spec: FiniteAnimationSpec<Float> = Motion.spatial(),
): Shape {
    val from = remember { mutableStateOf(target) }
    val to = remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(target, spec) {
        if (target != to.value) {
            from.value = to.value
            to.value = target
            progress.snapTo(0f)
            progress.animateTo(1f, spec)
        }
    }
    return rememberPolygonMorph(from.value, to.value, progress.value)
}

/**
 * 状态徽标：形状与色调都随代理状态变化。
 *
 * - 运行中：饼干形 + 主色容器；
 * - 启动 / 停止中：太阳形 + 第三色容器；
 * - 错误：柔和爆炸形 + 错误容器（错误色只在这里出现）；
 * - 已停止：胶囊形 + 中性容器。
 */
@Composable
fun StatusBadge(
    status: ProxyStatus,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
) {
    val scheme = MaterialTheme.colorScheme
    val containerTarget = when (status) {
        ProxyStatus.RUNNING -> scheme.primaryContainer
        ProxyStatus.STARTING, ProxyStatus.STOPPING -> scheme.tertiaryContainer
        ProxyStatus.ERROR -> scheme.errorContainer
        ProxyStatus.STOPPED -> scheme.surfaceContainerHighest
    }
    val contentTarget = when (status) {
        ProxyStatus.RUNNING -> scheme.onPrimaryContainer
        ProxyStatus.STARTING, ProxyStatus.STOPPING -> scheme.onTertiaryContainer
        ProxyStatus.ERROR -> scheme.onErrorContainer
        ProxyStatus.STOPPED -> scheme.onSurfaceVariant
    }
    val polygon = when (status) {
        ProxyStatus.RUNNING -> MaterialShapes.Cookie9Sided
        ProxyStatus.STARTING, ProxyStatus.STOPPING -> MaterialShapes.Sunny
        ProxyStatus.ERROR -> MaterialShapes.SoftBurst
        ProxyStatus.STOPPED -> MaterialShapes.Pill
    }
    val container by animateColorAsState(containerTarget, Motion.effects(), label = "badge-container")
    val content by animateColorAsState(contentTarget, Motion.effects(), label = "badge-content")
    val shape = animatedPolygonMorph(polygon)
    val icon = when (status) {
        ProxyStatus.RUNNING -> Icons.Filled.CheckCircle
        ProxyStatus.ERROR -> Icons.Filled.Warning
        ProxyStatus.STARTING, ProxyStatus.STOPPING, ProxyStatus.STOPPED -> Icons.Filled.PlayArrow
    }
    Box(
        modifier = modifier.size(size).clip(shape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.45f))
    }
}
