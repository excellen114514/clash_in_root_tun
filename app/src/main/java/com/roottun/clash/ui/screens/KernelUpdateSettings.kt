package com.roottun.clash.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roottun.clash.core.MihomoRelease
import com.roottun.clash.core.MihomoUpdates
import com.roottun.clash.ui.components.SectionCard
import com.roottun.clash.ui.components.SwitchSettingRow
import com.roottun.clash.ui.components.TextActionButton
import com.roottun.clash.ui.components.TonalButton
import com.roottun.clash.ui.components.WavyLinearProgress
import com.roottun.clash.ui.theme.Motion
import java.text.DateFormat
import java.util.Date

@Composable
internal fun KernelUpdateSettings() {
    val state by MihomoUpdates.state.collectAsStateWithLifecycle()
    SectionCard("mihomo 内核更新") {
        SwitchSettingRow(
            title = "自动更新稳定版",
            subtitle = "打开应用时检查，最多每天一次。更新来自 MetaCubeX/mihomo 官方发布。",
            checked = state.automatic,
            enabled = state.ready && !state.rollback,
            onToggle = { MihomoUpdates.setAutomatic(!state.automatic) },
        )
        if (state.ready) {
            InfoRow("已选用", state.current + if (state.current == MihomoRelease.BUNDLED) "（内置）" else "")
            if (state.rollback) InfoRow("下次启动时切换至", "内置版 ${MihomoRelease.BUNDLED}")
            else state.pending?.let { InfoRow("下次启动时切换至", it) }
            if (state.checkedAt > 0) InfoRow("上次检查", DateFormat.getDateTimeInstance().format(Date(state.checkedAt)))
        }
        Text(state.result, style = MaterialTheme.typography.bodyMedium)
        AnimatedVisibility(
            visible = state.busy,
            enter = fadeIn(Motion.effects()),
            exit = fadeOut(Motion.fastEffects()),
        ) {
            WavyLinearProgress(Modifier.fillMaxWidth())
        }
        TonalButton(
            label = "检查并下载更新",
            enabled = state.ready && !state.busy && !state.rollback,
            onClick = { MihomoUpdates.check() },
        )
        if (!state.rollback && (state.current != MihomoRelease.BUNDLED || state.pending != null)) {
            TextActionButton(
                label = "下次使用内置版并关闭自动更新",
                enabled = !state.busy,
                onClick = MihomoUpdates::useBundled,
            )
        }
        Text(
            "更新和回退均在下次启动内核时生效。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
