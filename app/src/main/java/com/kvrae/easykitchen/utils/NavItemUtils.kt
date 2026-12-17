package com.kvrae.easykitchen.utils

import androidx.annotation.DrawableRes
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
 * A bottom-bar tab. [name] is both its id and its label; [title]/[description] head the screen
 * when the main top bar is shown (Plan and Pantry draw their own header).
 */
data class NavItem(
    val name: String,
    val selectedIcon: NavIcon,
    val icon: NavIcon,
    val title: String = name,
    val description: String = ""
)

val navItems = listOf(
    NavItem(
        MAIN_HOME_ROUTE,
        NavIcon.Res(R.drawable.restaurant_filled),
        NavIcon.Res(R.drawable.restaurant_outline),
        "Hello there!",
        "What are we cooking today?"
    ),
    NavItem(
        MAIN_MEALS_ROUTE,
        NavIcon.Res(R.drawable.book_filled),
        NavIcon.Res(R.drawable.book_outlined),
        "Recipes",
        "Find your next favourite dish"
    ),
    NavItem(
        MAIN_PLAN_ROUTE,
        NavIcon.Vector(Icons.Rounded.CalendarMonth),
        NavIcon.Vector(Icons.Outlined.CalendarMonth),
        "Meal plan",
    ),
    NavItem(
        MAIN_PANTRY_ROUTE,
        NavIcon.Vector(Icons.Rounded.Kitchen),
        NavIcon.Vector(Icons.Outlined.Kitchen),
        "My pantry",
    ),
    NavItem(
        MAIN_CHAT_ROUTE,
        NavIcon.Res(R.drawable.chef_hat_filled),
        NavIcon.Res(R.drawable.chef_hat_outlined),
        "Your AI chef",
        "Ask anything about cooking"
    )
)

fun getNavItemByName(name: String): NavItem? = navItems.find { it.name == name }
