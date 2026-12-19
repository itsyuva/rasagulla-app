package com.example.ui.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.example.R
import com.example.ui.components.tvFocusGlow
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.MoviesRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.RasagullaIcons

internal data class TopLevelTab(
    val route: Any,
    val labelRes: Int,
    val icon: ImageVector,
    val tag: String
)

internal val topLevelTabs: List<TopLevelTab> = listOf(
    TopLevelTab(HomeRoute, R.string.tab_home, Icons.Rounded.Home, "nav_home"),
    TopLevelTab(MoviesRoute, R.string.tab_movies, RasagullaIcons.Movie, "nav_movies"),
    TopLevelTab(SearchRoute, R.string.tab_search, Icons.Rounded.Search, "nav_search"),
    TopLevelTab(LibraryRoute, R.string.tab_library, RasagullaIcons.Bookmark, "nav_library")
)

@Composable
internal fun TvPersistentTopNavBar(
    currentDest: NavDestination?,
    isHomeDest: Boolean,
    tvTopBarFocusRequester: FocusRequester,
    homeEnsembleFocusRequester: FocusRequester,
    onBrandLogoTap: () -> Unit,
    onNavigateTopLevel: (Any) -> Unit,
    onOpenAddLinks: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val downToHomeModifier = Modifier.onPreviewKeyEvent { keyEvent ->
        if (isHomeDest && keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
            runCatching { homeEnsembleFocusRequester.requestFocus() }.isSuccess
        } else false
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .statusBarsPadding()
            .height(62.dp)
            .padding(horizontal = 36.dp)
            .testTag("tv_persistent_top_nav"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .tvFocusGlow(shape = RoundedCornerShape(12.dp), focusedScale = 1.03f)
                .clickable(onClick = onBrandLogoTap)
                .testTag("rasagulla_brand_logo")
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_rasagulla_icon),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.size(34.dp)
            )
            Column {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("Pure Tamil TV & Cinema", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            topLevelTabs.forEachIndexed { tabIdx, tab ->
                val selected = if (tab.route == HomeRoute) isHomeDest else currentDest?.hasRoute(tab.route::class) == true
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) Color.White else JuicyGlassSurface,
                    border = BorderStroke(1.dp, if (selected) Color.White else JuicyGlassBorder),
                    modifier = Modifier
                        .then(if (tabIdx == 0) Modifier.focusRequester(tvTopBarFocusRequester) else Modifier)
                        .then(downToHomeModifier)
                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                        .clickable { onNavigateTopLevel(tab.route) }
                        .testTag(tab.tag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(tab.icon, contentDescription = stringResource(tab.labelRes), tint = if (selected) Color.Black else Color.White, modifier = Modifier.size(16.dp))
                        Text(stringResource(tab.labelRes), style = MaterialTheme.typography.labelMedium, color = if (selected) Color.Black else Color.White)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = JuicyGlassSurface,
                border = BorderStroke(1.dp, JuicyGlassBorder),
                modifier = downToHomeModifier
                    .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenAddLinks)
                    .testTag("tv_top_add_links")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(RasagullaIcons.AddLink, contentDescription = stringResource(R.string.add_show_links), tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                    Text("+ Add Links", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = JuicyGlassSurface,
                border = BorderStroke(1.dp, JuicyGlassBorder),
                modifier = downToHomeModifier
                    .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenSettings)
                    .testTag("tv_top_settings")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings), tint = Color.White, modifier = Modifier.padding(9.dp).size(18.dp))
            }
        }
    }
}
