package com.mojam.judhur

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mojam.judhur.ui.MojamTab
import com.mojam.judhur.ui.MojamViewModel
import com.mojam.judhur.ui.screens.ExplorerScreen
import com.mojam.judhur.ui.screens.PatternsScreen
import com.mojam.judhur.ui.screens.SavedScreen
import com.mojam.judhur.ui.screens.SearchScreen
import com.mojam.judhur.ui.theme.MojamColors
import com.mojam.judhur.ui.theme.MojamTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            MojamTheme {
                MojamRootApp()
            }
        }
    }
}

@Composable
private fun MojamRootApp(
    viewModel: MojamViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearMessage()
        }
    }

    val copyAction: (String) -> Unit = { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("معجم الجذور العربية", text))
        viewModel.showMessage("تم نسخ التحليل والمعنى")
    }

    val shareAction: (String) -> Unit = { text ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة مادة الجذر"))
    }

    val openUrlAction: (String) -> Unit = { url ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            viewModel.showMessage("تعذّر فتح الرابط في المتصفح")
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MojamColors.ParchmentBg),
        containerColor = MojamColors.ParchmentBg,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MojamColors.EmeraldDeep,
                    contentColor = MojamColors.GoldBright
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MojamColors.IvoryCard,
                contentColor = MojamColors.EmeraldDeep
            ) {
                val items = listOf(
                    MojamTab.SEARCH to Icons.Rounded.Search,
                    MojamTab.EXPLORER to Icons.AutoMirrored.Rounded.MenuBook,
                    MojamTab.SAVED to Icons.Rounded.Bookmark,
                    MojamTab.PATTERNS to Icons.Rounded.School
                )
                items.forEach { (tab, icon) ->
                    val selected = state.activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MojamColors.GoldBright,
                            selectedTextColor = MojamColors.EmeraldDeep,
                            indicatorColor = MojamColors.EmeraldDeep,
                            unselectedIconColor = MojamColors.InkSecondary,
                            unselectedTextColor = MojamColors.InkMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.activeTab) {
                MojamTab.SEARCH -> SearchScreen(
                    state = state,
                    onQueryChange = viewModel::updateQueryInput,
                    onSearch = viewModel::search,
                    onSelectDictMode = viewModel::selectDictionaryMode,
                    onSwitchWord = viewModel::switchActiveWord,
                    onSelectCandidate = viewModel::selectCandidate,
                    onToggleBookmark = viewModel::toggleBookmarkCurrent,
                    onCopyText = copyAction,
                    onShareText = shareAction,
                    onOpenUrl = openUrlAction
                )

                MojamTab.EXPLORER -> ExplorerScreen(
                    state = state,
                    onQueryChange = viewModel::updateExplorerQuery,
                    onSelectLetter = viewModel::selectExplorerLetter,
                    onInspectRoot = viewModel::inspectMuassalRoot
                )

                MojamTab.SAVED -> SavedScreen(
                    state = state,
                    onSearchWord = { viewModel.search(it) },
                    onRemoveBookmark = viewModel::removeBookmark,
                    onClearHistory = viewModel::clearHistory
                )

                MojamTab.PATTERNS -> PatternsScreen(
                    onTryExample = { viewModel.search(it) }
                )
            }
        }
    }
}
