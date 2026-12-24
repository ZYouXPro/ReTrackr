package com.trackr.ui.components

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf

/**
 * 底栏右侧圆形「新建定时」动作的触发通道：底栏把它置为 true，
 * 定时页看到后打开目标选择弹层并复位。页面不在前台时底栏也不显示该动作。
 */
val LocalRemindersAddRequest = compositionLocalOf<MutableState<Boolean>?> { null }
