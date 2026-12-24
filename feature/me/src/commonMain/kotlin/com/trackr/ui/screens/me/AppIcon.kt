package com.trackr.ui.screens.me

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.trackr.core.designsystem.resources.Res
import com.trackr.core.designsystem.resources.ic_bus
import com.trackr.core.designsystem.theme.TrackrShape
import com.trackr.feature.me.resources.Res as MeRes
import com.trackr.feature.me.resources.me_app_name
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * 关于页顶部的应用图标：直接读**系统的桌面图标**，不另存一份图。
 *
 * 这样换 app icon（mipmap / 自适应图标 / 各平台图标集）时，关于页跟着变，不用再同步一张图。
 * 读不到时返回 null，页面退回内置的公交图标。
 */
@Composable
expect fun rememberAppIconPainter(): Painter?

/**
 * 关于页顶部的图标方块（图标 + 点击彩蛋都封在里面）。
 *
 * 使用 ColorOS 17 默认桌面图标 G2 圆角（`53.5714 / 150` 半径比 + 平滑权重 `3.0f`，见 [TrackrShape.appIconFor]）。
 * Android 上画的就是**启动遮罩那张矢量图**（同一份几何、同一套关键帧），所以图标本身能倒放：
 * 点一下震动 + 倒放启动动画并停在那一帧，再点一下震动 + 正放回来。其余平台是静态图标。
 */
@Composable
fun AppIconBadge(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(TrackrShape.appIconFor(size))
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        AppIconContent(modifier = Modifier.fillMaxSize())
    }
}

/** 图标本体：Android 是可倒放的矢量图，其余平台是静态位图。 */
@Composable
expect fun AppIconContent(modifier: Modifier)

/** 静态兜底：桌面图标位图；取不到就画内置的公交图标。 */
@Composable
internal fun StaticAppIcon(modifier: Modifier = Modifier) {
    val painter = rememberAppIconPainter()
    if (painter != null) {
        Image(
            painter = painter,
            contentDescription = stringResource(MeRes.string.me_app_name),
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Icon(
            imageVector = vectorResource(Res.drawable.ic_bus),
            contentDescription = stringResource(MeRes.string.me_app_name),
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = modifier.fillMaxSize(0.5f)
        )
    }
}
