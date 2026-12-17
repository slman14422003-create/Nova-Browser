package com.nova.browser

import android.content.*
import android.os.Build
import android.webkit.*
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.compose.ui.unit.dp

// خط النظام الافتراضي (Roboto/Noto) بدل Serif: أوضح على الشاشات الصغيرة والقديمة، وأخف في التحميل
private val Base = Typography()
private val NovaTypography = Typography(
    headlineMedium = Base.headlineMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
    headlineSmall = Base.headlineSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
    titleLarge = Base.titleLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
    titleMedium = Base.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
    labelLarge = Base.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
)
private val NovaShapes = androidx.compose.material3.Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
)

/** سمة التطبيق المشتركة بين نافذة المتصفح ونافذة اللوحات (ألوان، خط، اتجاه RTL/LTR، ألوان أشرطة النظام). */
@Composable
fun NovaTheme(activity: ComponentActivity, content: @Composable () -> Unit) {
    val dark = when (Prefs.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    SideEffect {
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark },
            // قبل أندرويد 8 لا توجد أيقونات تنقّل داكنة: شريط أسود ثابت يضمن ظهور الأزرار على أي خلفية
            navigationBarStyle = if (android.os.Build.VERSION.SDK_INT < 26) SystemBarStyle.dark(android.graphics.Color.BLACK)
                else SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark }
        )
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    MaterialTheme(colorScheme = colors, typography = NovaTypography, shapes = NovaShapes) {
        // اتجاه الواجهة يتبع لغة التطبيق (العربية RTL، الإنجليزية LTR)
        CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides
            if (I18n.isEnglish()) androidx.compose.ui.unit.LayoutDirection.Ltr else androidx.compose.ui.unit.LayoutDirection.Rtl) {
            content()
        }
    }
}
