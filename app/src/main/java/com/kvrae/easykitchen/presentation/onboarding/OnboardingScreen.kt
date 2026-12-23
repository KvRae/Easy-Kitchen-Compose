package com.kvrae.easykitchen.presentation.onboarding

import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShortWindow
import com.kvrae.easykitchen.presentation.miscellaneous.kit.isShowingNonEnglish
import com.kvrae.easykitchen.presentation.miscellaneous.kit.EnglishContentNote
import com.kvrae.easykitchen.presentation.miscellaneous.kit.LocalLanguageSwitcher
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.kvrae.easykitchen.R
import com.kvrae.easykitchen.utils.AppLanguage
import com.kvrae.easykitchen.utils.LOGIN_SCREEN_ROUTE
import com.kvrae.easykitchen.utils.ONBOARDING_SCREEN_ROUTE
import com.kvrae.easykitchen.utils.ThemeMode
import com.kvrae.easykitchen.utils.UserPreferencesManager
import com.kvrae.easykitchen.utils.popThenNavigateTo
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** One page of the tour: a feature, drawn as a big icon with three things it lets you do. */
private data class TourPage(
    val icon: ImageVector,
    val title: Int,
    val body: Int,
    val chips: List<Pair<ImageVector, Int>>,
)

private val TOUR = listOf(
    TourPage(
        Icons.Rounded.Kitchen, R.string.account_onb_pantry_title, R.string.account_onb_pantry_body,
        listOf(
            Icons.Rounded.PhotoCamera to R.string.account_onb_chip_fridge_scan,
            Icons.Rounded.HourglassBottom to R.string.account_onb_chip_use_soon,
            Icons.Rounded.RestaurantMenu to R.string.account_onb_chip_tonight,
        )
    ),
    TourPage(
        Icons.Rounded.CalendarMonth, R.string.account_onb_plan_title, R.string.account_onb_plan_body,
        listOf(
            Icons.Rounded.CalendarMonth to R.string.account_onb_chip_week,
            Icons.Rounded.ShoppingCart to R.string.account_onb_chip_shopping,
            Icons.AutoMirrored.Rounded.ReceiptLong to R.string.account_onb_chip_receipt,
        )
    ),
    TourPage(
        Icons.Rounded.AutoAwesome, R.string.account_onb_chef_title, R.string.account_onb_chef_body,
        listOf(
            Icons.Rounded.Forum to R.string.account_onb_chip_ask,
            Icons.Rounded.Eco to R.string.account_onb_chip_diet,
            Icons.Rounded.LocalFireDepartment to R.string.account_onb_chip_calories,
        )
    ),
    TourPage(
        Icons.Rounded.RestaurantMenu, R.string.account_onb_cook_title, R.string.account_onb_cook_body,
        listOf(
            Icons.Rounded.RestaurantMenu to R.string.account_onb_chip_cook_mode,
            Icons.Rounded.Timer to R.string.account_onb_chip_timers,
            Icons.AutoMirrored.Rounded.MenuBook to R.string.account_onb_chip_journal,
        )
    ),
)

@Composable
fun OnboardingScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
) {
    val viewModel = koinViewModel<OnboardingViewModel>()
    val pageCount = TOUR.size + 1 // the tour, then "make it yours"
    val pager = rememberPagerState { pageCount }
    val scope = rememberCoroutineScope()
    val isLast = pager.currentPage == pageCount - 1
    val short = isShortWindow()

    val finish: () -> Unit = {
        viewModel.completeOnboarding {
            navController.popThenNavigateTo(navigateRoute = LOGIN_SCREEN_ROUTE, popRoute = ONBOARDING_SCREEN_ROUTE)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .systemBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (short) 44.dp else 56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(pager.currentPage > 0, enter = fadeIn(), exit = fadeOut()) {
                    IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.account_back))
                    }
                }
                Spacer(Modifier.weight(1f))
                AnimatedVisibility(!isLast, enter = fadeIn(), exit = fadeOut()) {
                    TextButton(onClick = { scope.launch { pager.animateScrollToPage(pageCount - 1) } }) {
                        Text(stringResource(R.string.account_onboarding_skip), fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            HorizontalPager(
                state = pager,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                if (page < TOUR.size) TourPageContent(TOUR[page]) else SetupPage()
            }

            val nextButton: @Composable (Modifier) -> Unit = { buttonModifier ->
                Button(
                    onClick = { if (isLast) finish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    shape = CircleShape,
                    modifier = buttonModifier
                ) {
                    Text(
                        stringResource(if (isLast) R.string.account_onboarding_get_started else R.string.account_onboarding_next),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            if (short) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PageDots(count = pageCount, current = pager.currentPage)
                    nextButton(Modifier.height(44.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    PageDots(count = pageCount, current = pager.currentPage)
                    nextButton(
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TourPageContent(page: TourPage) {
    if (isShortWindow()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            FeatureIllustration(page, Modifier.weight(1f), height = 200.dp)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) { TourText(page, TextAlign.Start) }
        }
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        FeatureIllustration(page)
        Spacer(Modifier.height(28.dp))
        TourText(page, TextAlign.Center)
    }
}

@Composable
private fun TourText(page: TourPage, align: TextAlign) {
    Text(
        stringResource(page.title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        textAlign = align
    )
    Spacer(Modifier.height(12.dp))
    Text(
        stringResource(page.body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align
    )
}

/** A big icon tile on a soft disc, with the page's three features floating around it. */
@Composable
private fun FeatureIllustration(page: TourPage, modifier: Modifier = Modifier, height: Dp = 300.dp) {
    val float by rememberInfiniteTransition(label = "float").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "floatY"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(height * 5 / 6)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
        )
        Box(
            Modifier
                .size(height * 3 / 5)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
        )
        Box(
            modifier = Modifier
                .size(112.dp)
                .elevatedCard(RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(page.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
        }
        val (a, b, c) = page.chips
        FloatingChip(a, Alignment.TopStart, x = 0.dp, y = 24.dp + (6 * float).dp)
        FloatingChip(b, Alignment.CenterEnd, x = 0.dp, y = (-6 * float).dp)
        FloatingChip(c, Alignment.BottomStart, x = 16.dp, y = (-20).dp + (5 * float).dp)
    }
}

@Composable
private fun BoxScope.FloatingChip(chip: Pair<ImageVector, Int>, alignment: Alignment, x: Dp, y: Dp) {
    Row(
        modifier = Modifier
            .align(alignment)
            .offset(x = x, y = y)
            .elevatedCard(CircleShape)
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(chip.first, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        }
        Text(stringResource(chip.second), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Last page: language and light/dark, both saved right away and changeable later in Settings. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetupPage() {
    val prefs = koinInject<UserPreferencesManager>()
    val scope = rememberCoroutineScope()
    val theme by prefs.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
    val language = remember { AppLanguage.current() }
    val switcher = LocalLanguageSwitcher.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.account_onb_setup_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.account_onb_setup_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(28.dp))
        SetupLabel(Icons.Rounded.Translate, stringResource(R.string.account_settings_language))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.forEach { option ->
                ChoicePill(
                    label = option.displayName(),
                    selected = option == language,
                    onClick = { if (option != language) switcher.switchTo(option) }
                )
            }
        }
        if (isShowingNonEnglish()) {
            EnglishContentNote(Modifier.padding(top = 12.dp))
        }

        Spacer(Modifier.height(24.dp))
        SetupLabel(Icons.Rounded.BrightnessAuto, stringResource(R.string.account_settings_appearance))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                Triple(ThemeMode.SYSTEM, Icons.Rounded.BrightnessAuto, R.string.account_settings_theme_auto),
                Triple(ThemeMode.LIGHT, Icons.Rounded.LightMode, R.string.account_settings_theme_light),
                Triple(ThemeMode.DARK, Icons.Rounded.DarkMode, R.string.account_settings_theme_dark),
            ).forEach { (mode, icon, label) ->
                ThemeTile(
                    icon = icon,
                    label = stringResource(label),
                    selected = theme == mode,
                    onClick = { scope.launch { prefs.setThemeMode(mode) } },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SetupLabel(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ChoicePill(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), label = "pillBg"
    )
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(BorderStroke(1.dp, if (selected) bg else MaterialTheme.colorScheme.outlineVariant), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

@Composable
private fun ThemeTile(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val border by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "tileBorder"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
            .border(if (selected) 2.dp else 1.dp, border, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PageDots(count: Int, current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == current) 28.dp else 8.dp, label = "dot")
            val color by animateColorAsState(
                if (i == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "dotColor"
            )
            Box(
                Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/**
 * A raised card that reads in both themes: a shadow on light backgrounds, where it shows, and a
 * lighter fill with a hairline border on dark ones, where shadows disappear.
 */
@Composable
private fun Modifier.elevatedCard(shape: Shape): Modifier {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (dark) {
        this
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
    } else {
        this
            .shadow(8.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
    }
}
