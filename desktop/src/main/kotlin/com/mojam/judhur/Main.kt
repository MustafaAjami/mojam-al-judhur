package com.mojam.judhur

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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.mojam.judhur.ui.MojamTab
import com.mojam.judhur.ui.MojamViewModel
import com.mojam.judhur.ui.screens.ExplorerScreen
import com.mojam.judhur.ui.screens.PatternsScreen
import com.mojam.judhur.ui.screens.SavedScreen
import com.mojam.judhur.ui.screens.SearchScreen
import com.mojam.judhur.ui.theme.MojamColors
import com.mojam.judhur.ui.theme.MojamTheme
import org.jetbrains.skia.Image
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.net.URI

fun main() = application {
    val windowIcon = remember {
        try {
            val bytes = Thread.currentThread().contextClassLoader
                .getResourceAsStream("icon.png")?.readBytes()
            if (bytes != null) BitmapPainter(Image.makeFromEncoded(bytes).toComposeImageBitmap()) else null
        } catch (_: Exception) {
            null
        }
    }

    val state = rememberWindowState(
        size = DpSize(560.dp, 860.dp),
        position = WindowPosition.Aligned(Alignment.Center)
    )

    Window(
        onCloseRequest = ::exitApplication,
        title = "معجم الجذور العربية — التحليل الصرفي والمعاجم",
        state = state,
        icon = windowIcon
    ) {
        MojamTheme {
            MojamDesktopApp()
        }
    }
}

@Composable
private fun MojamDesktopApp() {
    val viewModel = remember { MojamViewModel() }
    DisposableEffect(viewModel) {
        onDispose { viewModel.close() }
    }

    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearMessage()
        }
    }

    val copyToClipboard: (String, String) -> Unit = { text, toast ->
        try {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
            viewModel.showMessage(toast)
        } catch (_: Exception) {
            viewModel.showMessage("تعذّر النسخ إلى الحافظة")
        }
    }

    val copyAction: (String) -> Unit = { text ->
        copyToClipboard(text, "تم نسخ التحليل والمعنى")
    }

    val shareAction: (String) -> Unit = { text ->
        copyToClipboard(text, "تم نسخ مادة الجذر للمشاركة")
    }

    val openUrlAction: (String) -> Unit = { url ->
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI(url))
            }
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
