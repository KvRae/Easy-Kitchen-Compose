package com.kvrae.easykitchen.utils

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import com.kvrae.easykitchen.R

/** A tab icon, either one of the app's drawables or a Material icon. */
sealed interface NavIcon {
    data class Res(@DrawableRes val id: Int) : NavIcon
    data class Vector(val image: ImageVector) : NavIcon
}

@Composable
fun NavIcon.painter(): Painter = when (this) {
    is NavIcon.Res -> painterResource(id)
    is NavIcon.Vector -> rememberVectorPainter(image)
}

/**
 * A bottom-bar tab. [name] is its id (used for navigation, never shown); [labelRes] is the tab
 * label; [titleRes]/[descriptionRes] head the screen when the main top bar is shown (Plan and
 * Pantry draw their own header).
 */
data class NavItem(
    val name: String,
    val selectedIcon: NavIcon,
    val icon: NavIcon,
    @StringRes val labelRes: Int,
    @StringRes val titleRes: Int = labelRes,
    @StringRes val descriptionRes: Int? = null,
)

val navItems = listOf(
    NavItem(
        MAIN_HOME_ROUTE,
        NavIcon.Res(R.drawable.restaurant_filled),
        NavIcon.Res(R.drawable.restaurant_outline),
        R.string.shell_tab_home,
        R.string.shell_home_title,
        R.string.shell_home_subtitle
    ),
    NavItem(
        MAIN_MEALS_ROUTE,
        NavIcon.Res(R.drawable.book_filled),
        NavIcon.Res(R.drawable.book_outlined),
        R.string.shell_tab_recipes,
        R.string.shell_recipes_title,
        R.string.shell_recipes_subtitle
    ),
    NavItem(
        MAIN_PLAN_ROUTE,
        NavIcon.Vector(Icons.Rounded.CalendarMonth),
        NavIcon.Vector(Icons.Outlined.CalendarMonth),
        R.string.shell_tab_plan,
        R.string.shell_plan_title,
    ),
    NavItem(
        MAIN_PANTRY_ROUTE,
        NavIcon.Vector(Icons.Rounded.Kitchen),
        NavIcon.Vector(Icons.Outlined.Kitchen),
        R.string.shell_tab_pantry,
        R.string.shell_pantry_title,
    ),
    NavItem(
        MAIN_CHAT_ROUTE,
        NavIcon.Res(R.drawable.chef_hat_filled),
        NavIcon.Res(R.drawable.chef_hat_outlined),
        R.string.shell_tab_chef,
        R.string.shell_chef_title,
        R.string.shell_chef_subtitle
    )
)

fun getNavItemByName(name: String): NavItem? = navItems.find { it.name == name }
