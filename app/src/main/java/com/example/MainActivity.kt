package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ReaderViewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme

enum class MainTab {
    LIBRARY, SEARCH, NOTES, STATS, SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: ReaderViewModel = viewModel()
                val palette = getThemeColors(viewModel.currentThemeResolved())
                
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = palette.bg
                ) {
                    var currentTab by remember { mutableStateOf(MainTab.LIBRARY) }
                    val activeBook = viewModel.selectedBook
                    val activeReadingState = viewModel.activeReadingState

                    // State Router
                    when {
                        // 1. Reading Screen Router Overlay (distraction free!)
                        activeReadingState != null -> {
                            ReaderScreen(
                                viewModel = viewModel,
                                onBack = {
                                    // Back resets back to book details page
                                    viewModel.saveReadingProgressImmediately()
                                }
                            )
                        }

                        // 2. Book Detail Screen Router Overlay
                        activeBook != null -> {
                            BookDetailScreen(
                                viewModel = viewModel,
                                book = activeBook,
                                onBack = {
                                    // Reset active book selector back to library lists
                                    viewModel.endReadingSession()
                                },
                                onStartReading = {
                                    viewModel.selectBook(activeBook)
                                }
                            )
                        }

                        // 3. Primary Scaffold with Bottom Navigation Tabs
                        else -> {
                            Scaffold(
                                modifier = Modifier.fillMaxSize(),
                                bottomBar = {
                                    NavigationBar(
                                        containerColor = palette.surface,
                                        tonalElevation = 8.dp
                                    ) {
                                        NavigationBarItem(
                                            selected = currentTab == MainTab.LIBRARY,
                                            onClick = { currentTab = MainTab.LIBRARY },
                                            icon = { 
                                                Icon(
                                                    imageVector = if (currentTab == MainTab.LIBRARY) Icons.Filled.AutoStories else Icons.Outlined.AutoStories, 
                                                    contentDescription = "Library"
                                                ) 
                                            },
                                            label = { Text(com.example.ui.screens.Translator.translate(viewModel.currentLanguage, "library"), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = palette.secondaryText,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("nav_tab_library")
                                        )

                                        NavigationBarItem(
                                            selected = currentTab == MainTab.SEARCH,
                                            onClick = { currentTab = MainTab.SEARCH },
                                            icon = { 
                                                Icon(
                                                    imageVector = Icons.Default.Search, 
                                                    contentDescription = "Search"
                                                ) 
                                            },
                                            label = { Text(com.example.ui.screens.Translator.translate(viewModel.currentLanguage, "search"), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = palette.secondaryText,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("nav_tab_search")
                                        )

                                        NavigationBarItem(
                                            selected = currentTab == MainTab.NOTES,
                                            onClick = { currentTab = MainTab.NOTES },
                                            icon = { 
                                                Icon(
                                                    imageVector = if (currentTab == MainTab.NOTES) Icons.Filled.FolderSpecial else Icons.Outlined.FolderSpecial, 
                                                    contentDescription = "Notes"
                                                ) 
                                            },
                                            label = { Text(com.example.ui.screens.Translator.translate(viewModel.currentLanguage, "notes"), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = palette.secondaryText,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("nav_tab_notes")
                                        )

                                        NavigationBarItem(
                                            selected = currentTab == MainTab.STATS,
                                            onClick = { currentTab = MainTab.STATS },
                                            icon = { 
                                                Icon(
                                                    imageVector = if (currentTab == MainTab.STATS) Icons.Filled.BarChart else Icons.Outlined.BarChart, 
                                                    contentDescription = "Stats"
                                                ) 
                                            },
                                            label = { Text(com.example.ui.screens.Translator.translate(viewModel.currentLanguage, "stats"), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = palette.secondaryText,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("nav_tab_stats")
                                        )

                                        NavigationBarItem(
                                            selected = currentTab == MainTab.SETTINGS,
                                            onClick = { currentTab = MainTab.SETTINGS },
                                            icon = { 
                                                Icon(
                                                    imageVector = if (currentTab == MainTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings, 
                                                    contentDescription = "Settings"
                                                ) 
                                            },
                                            label = { Text(com.example.ui.screens.Translator.translate(viewModel.currentLanguage, "settings"), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = palette.secondaryText,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("nav_tab_settings")
                                        )
                                    }
                                },
                                containerColor = palette.bg
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    // render tabs content according to selection
                                    when (currentTab) {
                                        MainTab.LIBRARY -> LibraryScreen(
                                            viewModel = viewModel,
                                            onBookSelected = { clickedBook ->
                                                viewModel.selectBook(clickedBook)
                                            }
                                        )
                                        MainTab.SEARCH -> SearchScreen(
                                            viewModel = viewModel,
                                            onNavigateToBook = { bookInstance, pageIdx ->
                                                viewModel.selectBook(bookInstance)
                                                viewModel.jumpToPage(pageIdx)
                                            }
                                        )
                                        MainTab.NOTES -> KnowledgeHubScreen(
                                            viewModel = viewModel,
                                            onWarpToBook = { bookInstance, pageIdx ->
                                                viewModel.selectBook(bookInstance)
                                                viewModel.jumpToPage(pageIdx)
                                            }
                                        )
                                        MainTab.STATS -> StatsDashboardScreen(
                                            viewModel = viewModel
                                        )
                                        MainTab.SETTINGS -> SettingsScreen(
                                            viewModel = viewModel
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
