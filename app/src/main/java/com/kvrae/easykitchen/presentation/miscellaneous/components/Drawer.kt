package com.kvrae.easykitchen.presentation.miscellaneous.components

import com.kvrae.easykitchen.presentation.miscellaneous.kit.FoodIcon
import androidx.annotation.DrawableRes
import com.kvrae.easykitchen.BuildConfig
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.kvrae.easykitchen.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.utils.openUrl

@Composable
fun ModalDrawerSheetContent(
    username: String,
    email: String,
    onLogout: () -> Unit,
    onSettingsClick: () -> Unit,
    onDietProfileClick: () -> Unit,
    onJournalClick: () -> Unit,
    onSavedClick: () -> Unit,
    onScanFridgeClick: () -> Unit,
    onScanMealClick: () -> Unit,
    onScanReceiptClick: () -> Unit,
    context: Context = LocalContext.current
) {
    var showLogoutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth(0.84f)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        ProfileHeader(username = username, email = email)

        // The tabs live in the bottom bar; the drawer only holds what isn't a tab.
        DrawerSectionLabel(stringResource(R.string.shell_your_kitchen))
        DrawerGroup {
            DrawerRow(R.drawable.food_icon_heart, stringResource(R.string.shell_saved_recipes), stringResource(R.string.shell_drawer_saved_sub), onSavedClick)
            DrawerRow(R.drawable.food_icon_journal, stringResource(R.string.shell_cooking_journal), stringResource(R.string.shell_drawer_journal_sub), onJournalClick)
            DrawerRow(R.drawable.food_icon_leaf, stringResource(R.string.shell_diet_allergies), stringResource(R.string.shell_drawer_diet_sub), onDietProfileClick)
        }

        DrawerSectionLabel(stringResource(R.string.shell_drawer_quick_scan))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ScanTile(R.drawable.food_icon_scan_fridge, stringResource(R.string.shell_drawer_scan_fridge), onScanFridgeClick, Modifier.weight(1f))
            ScanTile(R.drawable.food_icon_scan_receipt, stringResource(R.string.shell_drawer_scan_receipt), onScanReceiptClick, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        ScanTile(R.drawable.food_icon_scan_meal, stringResource(R.string.shell_drawer_scan_meal), onScanMealClick, Modifier.fillMaxWidth())

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(24.dp))

        DrawerGroup {
            DrawerRow(Icons.Rounded.Settings, stringResource(R.string.shell_settings), null, onSettingsClick)
            DrawerRow(Icons.Rounded.Info, stringResource(R.string.shell_about), null, {
                openUrl(uri = "https://kvrae.github.io/EasyKitchenWebsite/", context = context)
            })
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = { showLogoutDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.shell_disconnect), fontWeight = FontWeight.SemiBold)
        }
        Text(
            text = stringResource(R.string.shell_drawer_version, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )
    }

    if (showLogoutDialog) {
        LogoutConfirmationDialog(
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

/** Who is signed in, on a soft brand card, with the initial as an avatar. */
@Composable
private fun ProfileHeader(username: String, email: String) {
    val container = MaterialTheme.colorScheme.primaryContainer
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(container, MaterialTheme.colorScheme.secondaryContainer)))
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                val initial = username.trim().firstOrNull()?.uppercaseChar()
                if (initial != null) {
                    Text(
                        initial.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Spacer(Modifier.weight(1f))
            EasyKitchenLogo(size = 56.dp, onDark = container.luminance() < 0.5f)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = username.ifBlank { stringResource(R.string.shell_tagline) },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (email.isNotBlank()) {
            Text(
                text = email,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 10.dp)
    )
}

/** Rows on one rounded card, like a settings group. */
@Composable
private fun DrawerGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(vertical = 4.dp)
    ) { content() }
}

@Composable
private fun DrawerRow(@DrawableRes icon: Int, title: String, subtitle: String?, onClick: () -> Unit) =
    DrawerRow(title, subtitle, onClick) { FoodIcon(icon) }

@Composable
private fun DrawerRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) =
    DrawerRow(title, subtitle, onClick) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
    }

@Composable
private fun DrawerRow(title: String, subtitle: String?, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) { icon() }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ScanTile(@DrawableRes icon: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FoodIcon(icon, size = 28.dp, tint = MaterialTheme.colorScheme.onTertiaryContainer)
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onTertiaryContainer
        )
    }
}

@Composable
internal fun LogoutConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.shell_disconnect_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(R.string.shell_disconnect_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.shell_disconnect))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.shell_cancel))
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}
