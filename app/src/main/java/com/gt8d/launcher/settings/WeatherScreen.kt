package com.gt8d.launcher.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.gt8d.launcher.ui.lifecycle.VisibleUiEffect
import com.gt8d.launcher.ui.theme.Dims
import com.gt8d.launcher.ui.theme.Palette
import com.gt8d.launcher.weather.WeatherSecrets

@Composable
internal fun WeatherScreen() {
    val context = LocalContext.current
    val secrets = remember(context) { WeatherSecrets(context) }
    var savedId by remember(secrets) { mutableStateOf(secrets.clientId()) }
    var input by remember(secrets) { mutableStateOf(savedId) }
    val permission = Manifest.permission.ACCESS_COARSE_LOCATION
    fun hasLocation() = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    var granted by remember(context) { mutableStateOf(hasLocation()) }
    VisibleUiEffect(context) { granted = hasLocation() }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }

    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = input, onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth().testTag("weather_client_id"),
            label = { Text("Yahoo! の Client ID") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsButton("保存", "weather_save", kind = SettingsButtonKind.Primary,
                enabled = input.isNotBlank() && input.trim() != savedId) {
                savedId = input.trim()
                secrets.save(savedId)
                input = savedId
            }
            SettingsButton("消去", "weather_clear", enabled = savedId.isNotEmpty() || input.isNotEmpty()) {
                secrets.clear()
                savedId = ""
                input = ""
            }
        }
        Text(if (granted) "位置情報は許可されています" else "位置情報は許可されていません",
            fontSize = Dims.BodyText, color = Palette.Muted)
        SettingsButton("許可する", "weather_permission", enabled = !granted) { request.launch(permission) }
        Text(remember {
            buildAnnotatedString {
                withLink(LinkAnnotation.Url("https://developer.yahoo.co.jp/sitemap/",
                    TextLinkStyles(style = SpanStyle(color = Palette.Muted, textDecoration = TextDecoration.Underline)))) {
                    append("Web Services by Yahoo! JAPAN")
                }
            }
        }, modifier = Modifier.padding(vertical = 12.dp), fontSize = Dims.BodyText)
    }
}
