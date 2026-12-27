package com.kvrae.easykitchen.presentation.miscellaneous.components

import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kvrae.easykitchen.utils.NavItem

/**
 * The tabs of [BottomNavBar] down the side, for a phone held sideways. The tabs share the height
 * equally, so all of them fit however short the screen is (Material's rail has a fixed item height).
 */
@Composable
fun SideNavRail(
    navItems: List<NavItem>,
    navItem: String,
    onNavItemSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    badges: Map<String, Int> = emptyMap(),
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .width(80.dp)
            .fillMaxHeight()
            .background(colors.surfaceVariant.copy(alpha = 0.35f))
            .selectableGroup()
    ) {
        navItems.forEach { item ->
            val selected = item.name == navItem
            val badge = badges[item.name] ?: 0
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .selectable(selected = selected, role = Role.Tab, onClick = { onNavItemSelect(item.name) })
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
            ) {
                BadgedBox(badge = { if (badge > 0) Badge { Text(badge.toString()) } }) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .then(if (selected) Modifier.background(colors.primaryContainer) else Modifier)
                            .padding(horizontal = 14.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            painter = painterResource(if (selected) item.selectedIcon else item.icon),
                            contentDescription = null,
                            tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Text(
                    stringResource(item.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) colors.primary else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
