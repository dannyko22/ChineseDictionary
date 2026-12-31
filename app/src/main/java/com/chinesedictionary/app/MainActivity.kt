package com.chinesedictionary.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.chinesedictionary.app.ads.AdMobBanner
import com.chinesedictionary.app.ads.InterstitialAdController
import com.chinesedictionary.app.audio.TtsManager
import com.chinesedictionary.app.data.DictionaryEntry
import com.chinesedictionary.app.ui.AboutScreen
import com.chinesedictionary.app.ui.DetailScreen
import com.chinesedictionary.app.ui.DictionaryViewModel
import com.chinesedictionary.app.ui.FavoritesScreen
import com.chinesedictionary.app.ui.SearchScreen
import com.chinesedictionary.app.ui.theme.ChineseDictionaryTheme
import com.chinesedictionary.app.ui.theme.LocalDictionaryColors
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var ttsManager: TtsManager
    private lateinit var interstitialController: InterstitialAdController

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ttsManager = TtsManager(this)
        interstitialController = InterstitialAdController(this)

        lifecycleScope.launch(Dispatchers.IO) {
            MobileAds.initialize(this@MainActivity) {}
            launch(Dispatchers.Main) {
                interstitialController.preload()
            }
        }

        setContent {
            ChineseDictionaryTheme {
                val navController = rememberNavController()
                val viewModel: DictionaryViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val showBottomBar = currentRoute == ROUTE_SEARCH || currentRoute == ROUTE_FAVORITES
                val dictColors = LocalDictionaryColors.current

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = if (showBottomBar) {
                        ScaffoldDefaults.contentWindowInsets
                    } else {
                        WindowInsets(0, 0, 0, 0)
                    },
                    bottomBar = {
                        if (showBottomBar) {
                            Column {
                                HorizontalDivider(color = dictColors.cardBorder)
                                AdMobBanner()
                                HorizontalDivider(color = dictColors.cardBorder)
                                NavigationBar(
                                    containerColor = dictColors.cardBackground,
                                    tonalElevation = 0.dp,
                                ) {
                                    NavigationBarItem(
                                        selected = currentRoute == ROUTE_SEARCH,
                                        onClick = {
                                            navController.navigate(ROUTE_SEARCH) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = "Dictionary",
                                            )
                                        },
                                        label = { Text("Dictionary") },
                                    )
                                    NavigationBarItem(
                                        selected = currentRoute == ROUTE_FAVORITES,
                                        onClick = {
                                            navController.navigate(ROUTE_FAVORITES) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (uiState.favorites.isNotEmpty()) {
                                                        Badge {
                                                            Text(
                                                                text = if (uiState.favorites.size > 99) "99+" else "${uiState.favorites.size}",
                                                            )
                                                        }
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = if (currentRoute == ROUTE_FAVORITES) {
                                                        Icons.Filled.Favorite
                                                    } else {
                                                        Icons.Outlined.FavoriteBorder
                                                    },
                                                    contentDescription = "Favorites",
                                                )
                                            }
                                        },
                                        label = { Text("Favorites") },
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_SEARCH,
                        modifier = Modifier.padding(innerPadding),
                    ) {
                        composable(ROUTE_SEARCH) {
                            SearchScreen(
                                uiState = uiState,
                                onQueryChange = viewModel::onQueryChange,
                                onClearQuery = viewModel::clearQuery,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onEntryClick = { entry ->
                                    interstitialController.maybeShowAndProceed(this@MainActivity) {
                                        navController.navigate("$ROUTE_DETAIL/${entry.id}")
                                    }
                                },
                                onAboutClick = { navController.navigate(ROUTE_ABOUT) },
                                onRateClick = ::openPlayStoreListing,
                            )
                        }

                        composable(ROUTE_FAVORITES) {
                            FavoritesScreen(
                                favorites = uiState.favorites,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onEntryClick = { entry ->
                                    interstitialController.maybeShowAndProceed(this@MainActivity) {
                                        navController.navigate("$ROUTE_DETAIL/${entry.id}")
                                    }
                                },
                            )
                        }

                        composable(
                            route = "$ROUTE_DETAIL/{$ARG_ENTRY_ID}",
                            arguments = listOf(navArgument(ARG_ENTRY_ID) { type = NavType.IntType }),
                        ) { backStackEntry ->
                            val entryId = backStackEntry.arguments?.getInt(ARG_ENTRY_ID) ?: -1
                            var entry by remember(entryId) { mutableStateOf<DictionaryEntry?>(null) }

                            LaunchedEffect(entryId) {
                                entry = viewModel.getEntry(entryId)
                            }

                            val loadedEntry = entry
                            if (loadedEntry != null) {
                                DetailScreen(
                                    entry = loadedEntry,
                                    isFavorite = loadedEntry.id in uiState.favoriteIds,
                                    onToggleFavorite = { viewModel.toggleFavorite(loadedEntry) },
                                    onBack = {
                                        ttsManager.stop()
                                        navController.popBackStack()
                                    },
                                    onSpeak = { text, language -> ttsManager.speak(text, language) },
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                        }

                        composable(ROUTE_ABOUT) {
                            AboutScreen(
                                onBack = { navController.popBackStack() },
                                onRateClick = ::openPlayStoreListing,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun openPlayStoreListing() {
        val packageName = packageName
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        try {
            startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
            )
            try {
                startActivity(webIntent)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, "Could not open Google Play Store.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsManager.shutdown()
    }

    companion object {
        private const val ROUTE_SEARCH = "search"
        private const val ROUTE_FAVORITES = "favorites"
        private const val ROUTE_DETAIL = "detail"
        private const val ROUTE_ABOUT = "about"
        private const val ARG_ENTRY_ID = "entryId"
    }
}
