package com.aarush.monofocus.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.aarush.monofocus.AboutActivity
import com.aarush.monofocus.R
import com.aarush.monofocus.util.append
import com.aarush.monofocus.util.prefs

@Composable
fun MainSettingsContent(
    contentPadding: PaddingValues = PaddingValues(),
    onNavigate: (SettingsScreenRoute) -> Unit
) {
    val ctx = LocalContext.current
    var enableDnd by remember { mutableStateOf(prefs.getBoolean("enable_dnd", false)) }

    val perAppLang = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val topGroupSize = if (perAppLang) 2 else 1

    val menuItems = listOf(
        SettingsMenuItem(
            icon = Icons.Rounded.Timer,
            title = stringResource(R.string.pomodoro),
            subtitle = stringResource(R.string.pomodoro_subtitle),
            destination = SettingsScreenRoute.Pomodoro
        ),
        SettingsMenuItem(
            icon = Icons.Rounded.Notifications,
            title = stringResource(R.string.notifications),
            subtitle = stringResource(R.string.notifications_subtitle),
            destination = SettingsScreenRoute.Notifications
        ),
        SettingsMenuItem(
            icon = Icons.Rounded.Info,
            title = stringResource(R.string.about),
            subtitle = stringResource(R.string.about_subtitle),
            destination = SettingsScreenRoute.Main
        )
    )

    LazyColumn(contentPadding = contentPadding.append(horizontal = 16.dp)) {
        item {
            SettingsCard(index = 0, listSize = topGroupSize) {
                ListItem(
                    modifier = Modifier
                        .clickable {
                            enableDnd = !enableDnd
                            prefs.edit { putBoolean("enable_dnd", enableDnd) }
                        }
                        .padding(4.dp),
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.enable_dnd),
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(R.string.dnd_description),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = enableDnd,
                            onCheckedChange = {
                                enableDnd = it
                                prefs.edit { putBoolean("enable_dnd", it) }
                            }
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }
        }

        if (perAppLang) {
            item {
                SettingsCard(index = 1, listSize = topGroupSize) {
                    ListItem(
                        modifier = Modifier
                            .clickable {
                                val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                                    data = Uri.fromParts("package", ctx.packageName, null)
                                }
                                ctx.startActivity(intent)
                            }
                            .padding(4.dp),
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.app_language),
                                style = MaterialTheme.typography.titleMedium
                            )
                        },
                        supportingContent = {
                            Text(
                                text = stringResource(R.string.app_language_description),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }
        }

        item {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }

        itemsIndexed(items = menuItems, key = { _, item -> item.title }) { idx, item ->
            SettingsMenuItemRow(
                item = item,
                index = idx,
                listSize = menuItems.size,
                onClick = {
                    when (item.destination) {
                        SettingsScreenRoute.Pomodoro -> onNavigate(SettingsScreenRoute.Pomodoro)
                        SettingsScreenRoute.Notifications -> onNavigate(SettingsScreenRoute.Notifications)
                        SettingsScreenRoute.Main -> ctx.startActivity(Intent(ctx, AboutActivity::class.java))
                        else -> Unit
                    }
                }
            )
        }
    }
}

@Composable
fun SettingsCard(
    index: Int,
    listSize: Int,
    content: @Composable () -> Unit
) {
    val shape = when {
        listSize == 1 -> RoundedCornerShape(20.dp)
        index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        index == listSize - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
        else -> RoundedCornerShape(6.dp)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = shape
    ) {
        content()
    }
}
