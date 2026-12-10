package com.example.clivune.ui.theme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.activity.compose.LocalActivity
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.Color
private val Dark=darkColorScheme(primaryContainer=androidx.compose.ui.graphics.Color(0xFF223E60),onPrimaryContainer=ElectricCyan,secondaryContainer=androidx.compose.ui.graphics.Color(0xFF162D48),onSecondaryContainer=ElectricCyan,outlineVariant=androidx.compose.ui.graphics.Color(0xFF263651),surfaceContainer=Panel,surfaceContainerHigh=Panel,surfaceContainerHighest=androidx.compose.ui.graphics.Color(0xFF18253C),primary=ElectricCyan,onPrimary=Ink,secondary=ElectricBlue,tertiary=Violet,background=Ink,surface=Panel,surfaceVariant=Color(0xFF18253C),onSurface=Color(0xFFF4F7FF),onBackground=Color(0xFFF4F7FF),onSurfaceVariant=Color(0xFFAEBBD2),outline=Color(0xFF263651),error=Color(0xFFFF9B91))
private val Light=lightColorScheme(primaryContainer=androidx.compose.ui.graphics.Color(0xFFE8F0FF),onPrimaryContainer=androidx.compose.ui.graphics.Color(0xFF2C4DC3),secondaryContainer=androidx.compose.ui.graphics.Color(0xFFE8F0FF),onSecondaryContainer=androidx.compose.ui.graphics.Color(0xFF2C4DC3),outlineVariant=androidx.compose.ui.graphics.Color(0xFFDFE5F2),surfaceContainer=androidx.compose.ui.graphics.Color.White,surfaceContainerHigh=androidx.compose.ui.graphics.Color.White,surfaceContainerHighest=androidx.compose.ui.graphics.Color(0xFFEBEFF9),primary=Color(0xFF394DB5),onPrimary=Color.White,secondary=Color(0xFF394DB5),tertiary=Color(0xFF7437B4),background=Color(0xFFF5F7FD),surface=Color.White,surfaceVariant=Color(0xFFEBEFF9),onSurface=Color(0xFF1D2947),onBackground=Color(0xFF1D2947),onSurfaceVariant=Color(0xFF596682),outline=Color(0xFFDFE5F2),error=Color(0xFFA32D28))
@Composable fun ClivuneTheme(appearance: String="System", content: @Composable ()->Unit) {
    val dark=appearance=="Dark" || appearance=="System" && isSystemInDarkTheme()
    val activity=LocalActivity.current as? ComponentActivity
    DisposableEffect(activity,dark){
        val transparent=android.graphics.Color.TRANSPARENT
        val bars=if(dark)SystemBarStyle.dark(transparent)else SystemBarStyle.light(transparent,transparent)
        activity?.enableEdgeToEdge(statusBarStyle=bars,navigationBarStyle=bars)
        onDispose{}
    }
    MaterialTheme(colorScheme=if(dark)Dark else Light,typography=Typography,content=content)
}
