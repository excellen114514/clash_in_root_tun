package com.roottun.clash.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * 「减弱动态效果」开关：系统动画时长缩放为 0、过渡动画被关闭，或用户在「风格化」里主动开启。
 *
 * 整个界面只通过 [Motion] 取动画规格，因此这一处为 true 时所有位移 / 缩放 / 形变都会换成
 * 无回弹的临界阻尼弹簧（仍是弹簧物理，不是固定时长线性动画），颜色与透明度过渡保持最短。
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** 读取系统的减少动态效果设置，并在用户修改系统动画缩放时实时更新。 */
@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    var reduced by remember { mutableStateOf(readSystemReducedMotion(context)) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = readSystemReducedMotion(context)
            }
        }
        val resolver = context.contentResolver
        val uris = listOf(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            Settings.Global.getUriFor(Settings.Global.TRANSITION_ANIMATION_SCALE),
        )
        uris.forEach { resolver.registerContentObserver(it, false, observer) }
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reduced
}

private fun readSystemReducedMotion(context: Context): Boolean = runCatching {
    val animator = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    val transition = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.TRANSITION_ANIMATION_SCALE,
        1f,
    )
    animator == 0f || transition == 0f
}.getOrDefault(false)

/**
 * 减弱动态效果时的动效方案。
 *
 * 与 Expressive 方案结构一致（空间 / 效果各三档弹簧），但全部使用临界阻尼、无回弹且更快的弹簧：
 * 状态变化仍然可感知，不产生眩晕或大幅回弹。
 */
object ReducedMotionScheme : MotionScheme {
    private fun <T> calm(stiffness: Float): FiniteAnimationSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)

    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = calm(Spring.StiffnessMedium)
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = calm(Spring.StiffnessHigh)
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = calm(Spring.StiffnessMediumLow)
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = calm(Spring.StiffnessHigh)
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = calm(Spring.StiffnessHigh)
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = calm(Spring.StiffnessMedium)
}

/**
 * 统一的动效入口：空间弹簧用于位移 / 缩放 / 形状 / 布局变化，效果弹簧用于颜色 / 透明度 / 阴影。
 *
 * 禁止在界面里写 tween / linear：所有动画规格都从这里取，主题切换到减弱模式时自动降级。
 */
object Motion {
    /** 默认空间弹簧：容器出现、展开、布局变化。 */
    @Composable
    @ReadOnlyComposable
    fun <T> spatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultSpatialSpec()

    /** 快速空间弹簧：按压、指示器跟随、小控件形变。 */
    @Composable
    @ReadOnlyComposable
    fun <T> fastSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastSpatialSpec()

    /** 缓慢空间弹簧：整页级位移、大面积布局变化。 */
    @Composable
    @ReadOnlyComposable
    fun <T> slowSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.slowSpatialSpec()

    /** 默认效果弹簧：颜色、透明度、阴影。 */
    @Composable
    @ReadOnlyComposable
    fun <T> effects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultEffectsSpec()

    /** 快速效果弹簧：状态层、涟漪式颜色反馈。 */
    @Composable
    @ReadOnlyComposable
    fun <T> fastEffects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastEffectsSpec()

    /** 缓慢效果弹簧：整页色调过渡。 */
    @Composable
    @ReadOnlyComposable
    fun <T> slowEffects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.slowEffectsSpec()
}
