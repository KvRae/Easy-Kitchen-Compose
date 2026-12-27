package com.kvrae.easykitchen.utils

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.kvrae.easykitchen.R

/**
 * A bottom-bar tab. [name] is its id (used for navigation, never shown); [labelRes] is the tab
 * label; [titleRes]/[descriptionRes] head the screen when the main top bar is shown (Plan and
 * Pantry draw their own header).
 */
data class NavItem(
    val name: String,
    @DrawableRes val selectedIcon: Int,
    @DrawableRes val icon: Int,
    @StringRes val labelRes: Int,
    @StringRes val titleRes: Int = labelRes,
    @StringRes val descriptionRes: Int? = null,
)

val navItems = listOf(
    NavItem(
        MAIN_HOME_ROUTE,
        R.drawable.tab_home_selected,
        R.drawable.tab_home_outline,
        R.string.shell_tab_home,
        R.string.shell_home_title,
        R.string.shell_home_subtitle
    ),
    NavItem(
        MAIN_MEALS_ROUTE,
        R.drawable.tab_recipes_selected,
        R.drawable.tab_recipes_outline,
        R.string.shell_tab_recipes,
        R.string.shell_recipes_title,
        R.string.shell_recipes_subtitle
    ),
    NavItem(
        MAIN_PLAN_ROUTE,
        R.drawable.tab_plan_selected,
        R.drawable.tab_plan_outline,
        R.string.shell_tab_plan,
        R.string.shell_plan_title,
    ),
    NavItem(
        MAIN_PANTRY_ROUTE,
        R.drawable.tab_pantry_selected,
        R.drawable.tab_pantry_outline,
        R.string.shell_tab_pantry,
        R.string.shell_pantry_title,
    ),
    NavItem(
        MAIN_CHAT_ROUTE,
        R.drawable.tab_chef_selected,
        R.drawable.tab_chef_outline,
        R.string.shell_tab_chef,
        R.string.shell_chef_title,
        R.string.shell_chef_subtitle
    )
)

fun getNavItemByName(name: String): NavItem? = navItems.find { it.name == name }
