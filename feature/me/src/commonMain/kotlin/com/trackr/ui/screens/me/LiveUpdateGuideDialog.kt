package com.trackr.ui.screens.me

import com.itos.coui.shape.CouiShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.trackr.core.designsystem.coui.AlertDialog
import com.trackr.core.designsystem.coui.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.OutlinedButton
import com.trackr.core.designsystem.coui.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.ic_bell
import com.trackr.feature.me.resources.Res as MeRes
import com.trackr.feature.me.resources.me_live_guide_body
import com.trackr.feature.me.resources.me_live_guide_fallback
import com.trackr.feature.me.resources.me_live_guide_go
import com.trackr.feature.me.resources.me_live_guide_later
import com.trackr.feature.me.resources.me_live_guide_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 「设置」→「状态栏胶囊」点「去开启」时的说明弹窗。
 *
 * 只在用户自己走进设置、主动想开的时候出现——开始追踪时不再拦（issue #29）。
 * 各家系统的名字（小米焦点通知 / 超级岛、OPPO 流体云、Android 实时活动）在文案里统一叫「实时活动通知」，
 * 不跟着 ROM 和版本改，免得每出一个新系统就要补一套说法。
 */
@Composable
internal fun LiveUpdateGuideDialog(
    onDismissRequest: () -> Unit,
    onGoToSettings: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = {
            Surface(
                shape = CouiShape(12.dp, 2.5f),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_bell),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(28.dp)
                )
            }
        },
        title = {
            Text(text = stringResource(MeRes.string.me_live_guide_title))
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(MeRes.string.me_live_guide_body))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(MeRes.string.me_live_guide_fallback),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(onClick = onGoToSettings, shape = CouiShape(10.dp, 2.5f)) {
                Text(stringResource(MeRes.string.me_live_guide_go))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismissRequest, shape = CouiShape(10.dp, 2.5f)) {
                Text(stringResource(MeRes.string.me_live_guide_later))
            }
        }
    )
}
