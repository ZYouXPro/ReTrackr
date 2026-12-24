package com.trackr.core.designsystem.coui

import androidx.compose.ui.graphics.Color
import com.itos.coui.button.CouiButtonColors
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * 弹窗按钮配色契约：
 * 危险确认按钮必须使用中性次按钮底 + 警示红字（不叠主题蓝底），
 * 普通主按钮显式传了彩字且没传底色时也应自动退回中性底防混色。
 */
class DialogActionButtonColorTest {

    private val primaryBase = CouiButtonColors(
        surface = Color(0xFF0080FF),
        content = Color.White,
        disabledSurface = Color(0x4D0080FF),
        disabledContent = Color(0x80FFFFFF),
    )

    private val secondaryBase = CouiButtonColors(
        surface = Color(0x0D000000),
        content = Color(0xE6000000),
        disabledSurface = Color(0x08000000),
        disabledContent = Color(0x42000000),
    )

    @Test
    fun destructiveRole_usesNeutralSecondarySurfaceAndDestructiveText() {
        val destructive = CouiDialogDefaults.colors(dark = false).destructive
        val spec = resolveDialogRoleButtonSpec(
            role = DialogActionRole.Destructive,
            primaryBase = primaryBase,
            secondaryBase = secondaryBase,
            destructiveColor = destructive,
        )

        assertEquals(CouiButtonStyle.Secondary, spec.style)
        assertEquals(secondaryBase.surface, spec.colors.surface)
        assertNotEquals(primaryBase.surface, spec.colors.surface)
        assertEquals(destructive, spec.colors.content)
        assertEquals(destructive.copy(alpha = 0.38f), spec.colors.disabledContent)
    }

    @Test
    fun primaryRole_withExplicitTextColorOnly_fallsBackToNeutralSurfaceToAvoidMixedColors() {
        val errorRed = CouiDialogDefaults.colors(dark = true).destructive
        val spec = resolveDialogRoleButtonSpec(
            role = DialogActionRole.Primary,
            primaryBase = primaryBase,
            secondaryBase = secondaryBase,
            destructiveColor = errorRed,
            explicit = ButtonColors(contentColor = errorRed),
        )

        assertEquals(CouiButtonStyle.Secondary, spec.style)
        assertEquals(secondaryBase.surface, spec.colors.surface)
        assertEquals(errorRed, spec.colors.content)
    }

    @Test
    fun normalPrimaryAndSecondaryRoles_keepStandardCouiStyles() {
        val destructive = CouiDialogDefaults.colors(dark = false).destructive
        val primary = resolveDialogRoleButtonSpec(
            role = DialogActionRole.Primary,
            primaryBase = primaryBase,
            secondaryBase = secondaryBase,
            destructiveColor = destructive,
        )
        val secondary = resolveDialogRoleButtonSpec(
            role = DialogActionRole.Secondary,
            primaryBase = primaryBase,
            secondaryBase = secondaryBase,
            destructiveColor = destructive,
        )

        assertEquals(CouiButtonStyle.Primary, primary.style)
        assertEquals(primaryBase, primary.colors)
        assertEquals(CouiButtonStyle.Secondary, secondary.style)
        assertEquals(secondaryBase, secondary.colors)
    }
}
