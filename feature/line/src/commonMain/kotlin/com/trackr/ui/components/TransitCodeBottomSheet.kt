package com.trackr.ui.components

import com.itos.coui.shape.CouiShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.trackr.core.designsystem.coui.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.trackr.core.designsystem.coui.rememberSheetDismissThen
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.ic_qr_code
import com.trackr.core.designsystem.resources.transit_code
import com.trackr.core.model.TransitCodeProvider
import com.trackr.ui.components.transitcode.rememberTransitCodeSheetMoreButton
import com.trackr.feature.line.resources.Res as LineRes
import com.trackr.feature.line.resources.line_code_alipay
import com.trackr.feature.line.resources.line_code_alipay_desc
import com.trackr.feature.line.resources.line_code_pick
import com.trackr.feature.line.resources.line_code_unionpay
import com.trackr.feature.line.resources.line_code_unionpay_desc
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 乘车码快捷唤醒 BottomSheet 选择弹窗（支持支付宝与云闪付，右上角 More 菜单管理默认乘车码与按钮显示）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransitCodeBottomSheet(
    onDismiss: () -> Unit,
    onSelectProvider: (provider: TransitCodeProvider, saveAsDefault: Boolean) -> Unit,
    showTransitCodeButton: Boolean = true,
    onShowTransitCodeButtonChange: (Boolean) -> Unit = {},
    preferredTransitCodeProvider: TransitCodeProvider = TransitCodeProvider.ASK_ALWAYS,
    onPreferredTransitCodeProviderChange: (TransitCodeProvider) -> Unit = {},
) {
    val alipayColor = Color(0xFF1677FF)
    val unionpayColor = Color(0xFFE60012)
    val moreButton = rememberTransitCodeSheetMoreButton(
        showTransitCodeButton = showTransitCodeButton,
        onShowTransitCodeButtonChange = onShowTransitCodeButtonChange,
        preferredTransitCodeProvider = preferredTransitCodeProvider,
        onPreferredTransitCodeProviderChange = onPreferredTransitCodeProviderChange,
    )

    com.trackr.core.designsystem.component.TrackrBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.transit_code),
        trailingButton = moreButton,
    ) {
        // 必须在面板内容里取，才能拿到面板提供的退场动画入口
        val dismissThen = rememberSheetDismissThen()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(LineRes.string.line_code_pick),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 1. 支付宝乘车码选项卡
            Surface(
                onClick = { dismissThen { onSelectProvider(TransitCodeProvider.ALIPAY, false) } },
                shape = MaterialTheme.shapes.medium,
                color = alipayColor.copy(alpha = 0.08f),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CouiShape(12.dp, 2.5f),
                        color = alipayColor,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_qr_code),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(LineRes.string.line_code_alipay),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(LineRes.string.line_code_alipay_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. 云闪付乘车码选项卡
            Surface(
                onClick = { dismissThen { onSelectProvider(TransitCodeProvider.UNIONPAY, false) } },
                shape = MaterialTheme.shapes.medium,
                color = unionpayColor.copy(alpha = 0.08f),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CouiShape(12.dp, 2.5f),
                        color = unionpayColor,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_qr_code),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(LineRes.string.line_code_unionpay),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(LineRes.string.line_code_unionpay_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
