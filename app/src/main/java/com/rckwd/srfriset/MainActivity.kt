package com.rckwd.srfriset

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.rckwd.srfriset.data.ApiResult
import com.rckwd.srfriset.data.PrefsStore
import com.rckwd.srfriset.data.RisetApi
import com.rckwd.srfriset.data.RisetItem
import com.rckwd.srfriset.engine.ContentEngine
import com.rckwd.srfriset.ui.KontenScreen
import com.rckwd.srfriset.ui.RisetScreen
import com.rckwd.srfriset.ui.RisetStudioTheme
import com.rckwd.srfriset.ui.SettingScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = PrefsStore(this)
        setContent {
            RisetStudioApp(prefs = prefs)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RisetStudioApp(prefs: PrefsStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var themeMode by remember { mutableStateOf(prefs.themeMode) }
    var urlExec by remember { mutableStateOf(prefs.urlExec) }
    var apiKey by remember { mutableStateOf(prefs.apiKey) }
    var productLabel by remember { mutableStateOf(prefs.productLabel) }
    var insoleTable by remember { mutableStateOf(prefs.insoleTable) }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Riset, 1=Siap Posting, 2=Setting
    var refreshSignal by remember { mutableIntStateOf(0) }

    var sheetTabs by remember { mutableStateOf(listOf("RISET")) }
    var selectedSheetTab by remember { mutableStateOf("RISET") }
    var items by remember { mutableStateOf<List<RisetItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun fetchNow(targetTab: String = selectedSheetTab) {
        if (!urlExec.startsWith("https://")) {
            errorMsg = null
            items = emptyList()
            return
        }
        isLoading = true
        errorMsg = null
        scope.launch {
            when (val res = RisetApi.fetchRiset(urlExec, apiKey, targetTab)) {
                is ApiResult.Success -> {
                    sheetTabs = res.data.tabs
                    selectedSheetTab = res.data.activeTab
                    items = res.data.items
                    errorMsg = null
                }
                is ApiResult.Error -> {
                    errorMsg = res.message
                }
            }
            isLoading = false
        }
    }

    LaunchedEffect(urlExec, apiKey, selectedSheetTab, refreshSignal) {
        fetchNow(selectedSheetTab)
    }

    val contentPack = remember(items, productLabel, insoleTable) {
        ContentEngine.buildPack(
            items = items,
            customProductName = productLabel,
            insoleTable = insoleTable
        )
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        scope.launch {
            snackbarHostState.showSnackbar("$label disalin!")
        }
    }

    RisetStudioTheme(themeMode = themeMode) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (activeTab) {
                                0 -> "SRF Riset Studio"
                                1 -> "Siap Posting · 1-Tap Copy"
                                else -> "Pengaturan"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        icon = { Icon(Icons.Default.Analytics, contentDescription = null) },
                        label = { Text("Riset") }
                    )
                    NavigationBarItem(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                        label = { Text("Siap Posting") }
                    )
                    NavigationBarItem(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Setting") }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (activeTab) {
                    0 -> RisetScreen(
                        isConfigured = urlExec.startsWith("https://"),
                        isLoading = isLoading,
                        errorMsg = errorMsg,
                        tabs = sheetTabs,
                        selectedTab = selectedSheetTab,
                        items = items,
                        pack = contentPack,
                        onSelectTab = { newTab ->
                            selectedSheetTab = newTab
                        },
                        onArchive = { archiveName ->
                            isLoading = true
                            scope.launch {
                                when (val res = RisetApi.archiveRiset(urlExec, apiKey, archiveName)) {
                                    is ApiResult.Success -> {
                                        snackbarHostState.showSnackbar("Diarsipkan ke ${res.data}!")
                                        selectedSheetTab = "RISET"
                                        refreshSignal += 1
                                    }
                                    is ApiResult.Error -> {
                                        errorMsg = res.message
                                    }
                                }
                                isLoading = false
                            }
                        },
                        onRefresh = { refreshSignal += 1 },
                        onOpenSettings = { activeTab = 2 }
                    )
                    1 -> KontenScreen(
                        pack = contentPack,
                        onCopy = { label, text -> copyToClipboard(label, text) }
                    )
                    2 -> SettingScreen(
                        initialUrl = urlExec,
                        initialKey = apiKey,
                        initialProductLabel = productLabel,
                        initialInsole = insoleTable,
                        themeMode = themeMode,
                        onThemeChange = { mode ->
                            themeMode = mode
                            prefs.themeMode = mode
                        },
                        onSave = { newUrl, newKey, newLabel, newInsole ->
                            urlExec = newUrl
                            apiKey = newKey
                            productLabel = newLabel
                            insoleTable = newInsole
                            prefs.urlExec = newUrl
                            prefs.apiKey = newKey
                            prefs.productLabel = newLabel
                            prefs.insoleTable = newInsole
                            selectedSheetTab = "RISET"
                            refreshSignal += 1
                            activeTab = 0
                        }
                    )
                }
            }
        }
    }
}
