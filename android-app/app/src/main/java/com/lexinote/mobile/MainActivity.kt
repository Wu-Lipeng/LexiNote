@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.lexinote.mobile

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { LexiNoteThemeRoot() }
    }
}

private enum class Page { HOME, REVIEW, LIBRARY, WORDBOOK, DETAIL, STUDY_SCOPE, SETTINGS }

private enum class ThemeMode { SYSTEM, LIGHT, WARM, DARK, EYE_COMFORT, STARRY, SUNSET, OCEAN }
private val LocalThemeMode = staticCompositionLocalOf { ThemeMode.LIGHT }
private fun studyCardColor(mode: ThemeMode, surface: Color): Color =
    if (mode == ThemeMode.STARRY) Color(0x94041428) else surface

private fun themeIsDark(mode: ThemeMode, systemDark: Boolean) = when (mode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT, ThemeMode.WARM, ThemeMode.EYE_COMFORT, ThemeMode.SUNSET, ThemeMode.OCEAN -> false
    ThemeMode.DARK, ThemeMode.STARRY -> true
}

private fun themeColors(themeMode: ThemeMode, warmBackground: Boolean, systemDark: Boolean): ColorScheme {
    val dark = themeIsDark(themeMode, systemDark)
    val base = when {
        themeMode == ThemeMode.STARRY -> darkColorScheme(primary = Color(0xFF70C7FA), onPrimary = Color(0xFF002C49), primaryContainer = Color(0xFF124466), onPrimaryContainer = Color(0xFFD5F1FF), secondary = Color(0xFFB8D4E4), onSecondary = Color(0xFF173543), secondaryContainer = Color(0xFF274859), onSecondaryContainer = Color(0xFFD7F0FF), tertiary = Color(0xFFFFD07A), error = Color(0xFFFFB4A8), onBackground = Color(0xFFEEFAFF), onSurface = Color(0xFFEEFAFF), surfaceVariant = Color(0xFF24435A), onSurfaceVariant = Color(0xFFBBD6E5), outline = Color(0xFFB8D4E4), outlineVariant = Color(0xFF7AB8D4), surfaceTint = Color.Transparent)
        themeMode == ThemeMode.SUNSET -> lightColorScheme(primary = Color(0xFF9B4D25), onPrimary = Color.White, primaryContainer = Color(0xFFFFE0AF), onPrimaryContainer = Color(0xFF602D10), secondary = Color(0xFF76574A), onSecondary = Color.White, secondaryContainer = Color(0xFFFFDCC5), onSecondaryContainer = Color(0xFF3A241A), onBackground = Color(0xFF3A241A), onSurface = Color(0xFF3A241A), surfaceVariant = Color(0xFFD9B19A), onSurfaceVariant = Color(0xFF76574A), outline = Color(0xFF76574A), outlineVariant = Color(0xFFD7B19B), surfaceTint = Color(0xFF9B4D25))
        themeMode == ThemeMode.OCEAN -> lightColorScheme(primary = Color(0xFF006681), onPrimary = Color.White, primaryContainer = Color(0xFFC6EFF6), onPrimaryContainer = Color(0xFF003945), secondary = Color(0xFF46636A), onSecondary = Color.White, secondaryContainer = Color(0xFFCDE7EC), onSecondaryContainer = Color(0xFF20363A), onBackground = Color(0xFF172D32), onSurface = Color(0xFF172D32), surfaceVariant = Color(0xFFD2E9EC), onSurfaceVariant = Color(0xFF46636A), outline = Color(0xFF46636A), outlineVariant = Color(0xFFAFCDD1), surfaceTint = Color(0xFF006681))
        dark -> darkColorScheme(primary = Color(0xFF8DD5C0), onPrimary = Color(0xFF00382B), primaryContainer = Color(0xFF235342), onPrimaryContainer = Color(0xFFA9F2D8), secondary = Color(0xFFB6CCBE), onSecondary = Color(0xFF21362B), secondaryContainer = Color(0xFF374D40), onSecondaryContainer = Color(0xFFD2E9D9), tertiary = Color(0xFFFFD07A), onTertiary = Color(0xFF452B00), error = Color(0xFFFFB4A8), onError = Color(0xFF690C0C), errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFFFDAD4), onBackground = Color(0xFFE1E4DF), onSurface = Color(0xFFE1E4DF), surfaceVariant = Color(0xFF404A43), onSurfaceVariant = Color(0xFFC0CAC1), outline = Color(0xFF8A958B), outlineVariant = Color(0xFF404A43), surfaceTint = Color(0xFF8DD5C0))
        themeMode == ThemeMode.EYE_COMFORT -> lightColorScheme(
            primary = Color(0xFF3D6751), onPrimary = Color.White, onBackground = Color(0xFF192A1D), onSurface = Color(0xFF192A1D),
            primaryContainer = Color(0xFFD3E8D2), onPrimaryContainer = Color(0xFF173B28),
            secondary = Color(0xFF536854), onSecondary = Color.White, secondaryContainer = Color(0xFFDAE7D5),
            onSecondaryContainer = Color(0xFF263C2A), surfaceVariant = Color(0xFFDEE7D9),
            onSurfaceVariant = Color(0xFF3F4D40), outline = Color(0xFF707F71), outlineVariant = Color(0xFFBFCBBB), tertiary = Color(0xFF795900), onTertiary = Color.White, error = Color(0xFF9A4033), onError = Color.White, errorContainer = Color(0xFFFFDAD3), onErrorContainer = Color(0xFF3F0904), surfaceTint = Color(0xFF3D6751)
        )
        else -> lightColorScheme(primary = Color(0xFF155E75), onPrimary = Color.White, primaryContainer = Color(0xFFBCEAF7), onPrimaryContainer = Color(0xFF003642), secondary = Color(0xFF4B6267), onSecondary = Color.White, secondaryContainer = Color(0xFFCDE7EC), onSecondaryContainer = Color(0xFF20363A), tertiary = Color(0xFF805600), onTertiary = Color.White, error = Color(0xFFB3261E), onError = Color.White, errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B), onBackground = Color(0xFF191D1D), onSurface = Color(0xFF191D1D), surfaceVariant = Color(0xFFDBE4E4), onSurfaceVariant = Color(0xFF3F4949), outline = Color(0xFF6F7979), outlineVariant = Color(0xFFBEC9C8), surfaceTint = Color(0xFF155E75))
    }
    val background = if (themeMode == ThemeMode.STARRY) Color(0xFF05070B) else if (themeMode == ThemeMode.SUNSET) Color(0xFFF5BE86) else if (themeMode == ThemeMode.OCEAN) Color(0xFFEAF7F9) else if (dark) {
        if (warmBackground) Color(0xFF211D19) else Color(0xFF111412)
    } else if (themeMode == ThemeMode.EYE_COMFORT) {
        if (warmBackground) Color(0xFFF2F0DB) else Color(0xFFE9F1E3)
    } else {
        if (warmBackground) Color(0xFFFFF7E9) else Color(0xFFF8F8F3)
    }
    val surface = if (themeMode == ThemeMode.STARRY) Color(0xFF0D283F) else if (themeMode == ThemeMode.SUNSET) Color(0xFFFFF7EB) else if (themeMode == ThemeMode.OCEAN) Color(0xFFF8FDFE) else if (dark) {
        if (warmBackground) Color(0xFF2D2823) else Color(0xFF1B201D)
    } else if (themeMode == ThemeMode.EYE_COMFORT) {
        if (warmBackground) Color(0xFFF8F6E9) else Color(0xFFF4F8F0)
    } else {
        if (warmBackground) Color(0xFFFFFBF4) else Color.White
    }
    return base.copy(
        background = background, surface = surface,
        surfaceContainerLowest = surface, surfaceContainerLow = surface,
        surfaceContainer = surface, surfaceContainerHigh = base.surfaceVariant,
        surfaceContainerHighest = base.surfaceVariant
    )
}

@Composable private fun ThemeBackdrop(mode: ThemeMode, modifier: Modifier = Modifier) {
    when (mode) {
        ThemeMode.STARRY -> Box(modifier) {
            Image(painterResource(R.drawable.starry_background_refined), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color(0x44020815)))
        }
        ThemeMode.SUNSET -> Box(modifier.background(Brush.verticalGradient(listOf(Color(0xFF4E607B), Color(0xFF9E6D69), Color(0xFFF2A567), Color(0xFF8D4D39)))))
        else -> Box(modifier.background(MaterialTheme.colorScheme.background))
    }
}
@Composable private fun LexiNoteThemeRoot() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences = remember { context.getSharedPreferences("lexinote_display", android.content.Context.MODE_PRIVATE) }
    var themeMode by remember { mutableStateOf(runCatching { ThemeMode.valueOf(preferences.getString("themeMode", "LIGHT") ?: "LIGHT") }.getOrDefault(ThemeMode.LIGHT).let { if (it == ThemeMode.LIGHT && preferences.getBoolean("warmBackground", false)) ThemeMode.WARM else it }) }
    val warmBackground = themeMode == ThemeMode.WARM
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = themeIsDark(themeMode, systemDark)
    SideEffect {
        val transparent = android.graphics.Color.TRANSPARENT
        val barStyle = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent)
        (context as? ComponentActivity)?.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
    }
    val colors = themeColors(themeMode, warmBackground, systemDark)
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalThemeMode provides themeMode) { Box(Modifier.fillMaxSize()) {
        ThemeBackdrop(themeMode, Modifier.matchParentSize())
        LexiNoteApp(themeMode, warmBackground) { mode, warm ->
            preferences.edit().putString("themeMode", mode.name).putBoolean("warmBackground", warm).apply()
            themeMode = mode
        }
        } }
    }
}

@Composable private fun LexiNoteApp(themeMode: ThemeMode, warmBackground: Boolean, onAppearanceSaved: (ThemeMode, Boolean) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repo = remember { WordbookRepository(context) }
    val nutstoreSettings = remember { NutstoreSettingsRepository(context) }
    val dictionarySettings = remember { BaiduDictionarySettingsRepository(context) }
    val displayPreferences = remember { context.getSharedPreferences("lexinote_display", android.content.Context.MODE_PRIVATE) }
    var cardLeftAligned by remember { mutableStateOf(displayPreferences.getBoolean("cardLeftAligned", false)) }
    var showEnglishMeanings by remember { mutableStateOf(displayPreferences.getBoolean("showEnglishMeanings", true)) }
    val dictionaryHistory = remember { DictionarySearchHistoryRepository(context) }
    val studyScopeRepository = remember { StudyScopeRepository(context) }
    var entries by remember { mutableStateOf(repo.load()) }
    var books by remember { mutableStateOf(repo.loadBooks()) }
    var studyScope by remember { mutableStateOf(studyScopeRepository.load()) }
    var page by remember { mutableStateOf(Page.HOME) }
    var reviewMode by remember { mutableStateOf(ReviewMode.DUE) }
    var selected by remember { mutableStateOf<WordEntry?>(null) }
    var selectedBook by remember { mutableStateOf<StoredWordbook?>(null) }
    var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Checking) }
    var betaUpdateState by remember { mutableStateOf<UpdateState>(UpdateState.Checking) }
    var syncMessage by remember { mutableStateOf("") }
    var dictionaryConfig by remember { mutableStateOf(dictionarySettings.load()) }
    var searchHistory by remember { mutableStateOf(dictionaryHistory.load(dictionaryConfig.historyLimit)) }
    val appScope = rememberCoroutineScope()
    val syncFromNutstore: (NutstoreConfig) -> Unit = { config ->
        appScope.launch {
            syncMessage = "正在从坚果云检查词库…"
            runCatching { NutstoreWebDavRepository.downloadWordbooks(config) }
                .onSuccess { remoteBooks ->
                    if (remoteBooks.isEmpty()) {
                        syncMessage = "坚果云 LexiNote 文件夹中暂无 JSON 词库"
                    } else runCatching {
                        val entryCount = remoteBooks.sumOf { remote -> repo.import(remote.content, "nutstore:${remote.filename}", remote.filename.removeSuffix(".json")) }
                        remoteBooks.size to entryCount
                    }.onSuccess { (bookCount, entryCount) ->
                        entries = repo.load(); books = repo.loadBooks()
                        syncMessage = "已从坚果云更新 $bookCount 本词库、$entryCount 个词条；复习进度已保留"
                    }.onFailure { syncMessage = "坚果云词库无效：${it.message ?: "导入失败"}" }
                }
                .onFailure { syncMessage = "坚果云同步失败：${it.message ?: "网络错误"}" }
        }
    }
    LaunchedEffect(Unit) {
        appScope.launch {
            betaUpdateState = runCatching { ReleaseUpdateRepository.checkForUpdate(BuildConfig.GITHUB_REPOSITORY, UpdateChannel.BETA) }
                .fold(
                    onSuccess = { update -> update?.let(UpdateState::Available) ?: UpdateState.UpToDate },
                    onFailure = { error -> UpdateState.Failed(error.message ?: "无法连接 GitHub") }
                )
        }
        updateState = runCatching { ReleaseUpdateRepository.checkForUpdate(BuildConfig.GITHUB_REPOSITORY) }
            .fold(
                onSuccess = { update -> update?.let(UpdateState::Available) ?: UpdateState.UpToDate },
                onFailure = { error ->
                    Log.w("LexiNoteUpdate", "GitHub update check failed", error)
                    UpdateState.Failed(error.message ?: "无法连接 GitHub")
                }
            )
        val config = nutstoreSettings.load()
        if (config.isConfigured()) syncFromNutstore(config)
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri).use { stream ->
                requireNotNull(stream) { "无法读取该文件" }
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            }
        }.onSuccess { content ->
            runCatching { repo.import(content) }.onSuccess { count ->
                entries = repo.load(); books = repo.loadBooks(); Toast.makeText(context, "已导入 $count 个词条", Toast.LENGTH_SHORT).show()
            }.onFailure { Toast.makeText(context, it.message ?: "导入失败", Toast.LENGTH_LONG).show() }
        }.onFailure { Toast.makeText(context, it.message ?: "读取失败", Toast.LENGTH_LONG).show() }
    }
    val importFile = { importer.launch(arrayOf("application/json", "text/plain", "*/*")) }
    val scopedEntries = studyScope.entriesFrom(books)
    val checkBetaUpdate: () -> Unit = {
        appScope.launch {
            betaUpdateState = UpdateState.Checking
            betaUpdateState = runCatching { ReleaseUpdateRepository.checkForUpdate(BuildConfig.GITHUB_REPOSITORY, UpdateChannel.BETA) }
                .fold(
                    onSuccess = { update -> update?.let(UpdateState::Available) ?: UpdateState.UpToDate },
                    onFailure = { error -> UpdateState.Failed(error.message ?: "无法连接 GitHub") }
                )
        }
        Unit
    }
    val checkStableUpdate: () -> Unit = {
        appScope.launch {
            updateState = UpdateState.Checking
            updateState = runCatching { ReleaseUpdateRepository.checkForUpdate(BuildConfig.GITHUB_REPOSITORY) }
                .fold(
                    onSuccess = { update -> update?.let(UpdateState::Available) ?: UpdateState.UpToDate },
                    onFailure = { error -> UpdateState.Failed(error.message ?: "无法连接 GitHub") }
                )
        }
        Unit
    }
    val createWordbook: (String) -> Result<StoredWordbook> = { title -> runCatching { repo.createBook(title) }.onSuccess { books = repo.loadBooks() } }
    val saveDictionaryEntry: (DictionaryResult, String) -> Result<Unit> = { result, bookId -> runCatching {
        repo.saveDictionaryEntry(bookId, result)
        entries = repo.load(); books = repo.loadBooks()
    } }
    val deleteHistory: (String) -> Unit = { word -> searchHistory = dictionaryHistory.delete(word, dictionaryConfig.historyLimit) }
    val renameBook: (String, String) -> Result<Unit> = { id, title -> runCatching { repo.renameBook(id, title); books = repo.loadBooks(); selectedBook = books.firstOrNull { it.id == id } } }
    val deleteBook: (String) -> Unit = { id -> repo.deleteBook(id); books = repo.loadBooks(); entries = repo.load(); if (selectedBook?.id == id) selectedBook = null }
    val deleteEntry: (String, String) -> Unit = { bookId, entryId -> repo.deleteEntry(bookId, entryId); books = repo.loadBooks(); entries = repo.load(); selectedBook = books.firstOrNull { it.id == bookId } }
    val installUpdate: (UpdateInfo) -> Unit = { update ->
        if (!UpdateInstaller.canInstall(context)) {
            Toast.makeText(context, "请允许 LexiNote 安装未知来源应用后重试", Toast.LENGTH_LONG).show()
            UpdateInstaller.openInstallPermission(context)
        } else {
            UpdateInstaller.downloadAndInstall(context.applicationContext, update)
            Toast.makeText(context, "正在下载 ${update.version}", Toast.LENGTH_SHORT).show()
        }
    }
    when (page) {
        Page.HOME -> Home(
            entries = scopedEntries,
            updateState = updateState,
            syncMessage = syncMessage,
            onImport = importFile,
            onReview = { reviewMode = ReviewMode.DUE; page = Page.REVIEW },
            onReviewAll = { reviewMode = ReviewMode.ALL; page = Page.REVIEW },
            onReviewMarked = { reviewMode = ReviewMode.MARKED; page = Page.REVIEW },
            onLibrary = { page = Page.LIBRARY },
            onManageStudyScope = { page = Page.STUDY_SCOPE },
            onSettings = { page = Page.SETTINGS },
            dictionaryConfig = dictionaryConfig,
            searchHistory = searchHistory,
            books = books,
            onLookup = { word, onResult -> appScope.launch {
                val lookup = runCatching { BaiduDictionaryRepository.lookup(word, dictionaryConfig) }
                lookup.onSuccess { result -> searchHistory = dictionaryHistory.record(result.word, dictionaryConfig.historyLimit) }
                onResult(lookup)
            } },
            onSaveToBook = saveDictionaryEntry,
            onCreateBook = createWordbook,
            onDeleteHistory = deleteHistory,
            onCheckUpdate = checkStableUpdate,
            onUpdate = installUpdate
        )
        Page.REVIEW -> ReviewPage(
            entries = scopedEntries,
            mode = reviewMode,
            cardLeftAligned = cardLeftAligned,
            showEnglishMeanings = showEnglishMeanings,
            dictionaryConfig = dictionaryConfig,
            searchHistory = searchHistory,
            books = books,
            onBack = { page = Page.HOME },
            onLookup = { word, onResult -> appScope.launch {
                val lookup = runCatching { BaiduDictionaryRepository.lookup(word, dictionaryConfig) }
                lookup.onSuccess { result -> searchHistory = dictionaryHistory.record(result.word, dictionaryConfig.historyLimit) }
                onResult(lookup)
            } },
            onSaveToBook = saveDictionaryEntry,
            onCreateBook = createWordbook,
            onDeleteHistory = deleteHistory,
            onNoteChanged = { entry, note ->
                repo.updateNote(entry.id, note)
                entries = repo.load(); books = repo.loadBooks()
            },
            onMarkedChanged = { entry, marked ->
                repo.updateMarked(entry.id, marked)
                entries = repo.load()
                books = repo.loadBooks()
            }
        ) { entry, grade, marked ->
            val updatedReview = ReviewScheduler.schedule(entry.review, grade)
            repo.updateStudyState(entry.id, updatedReview, marked)
            entries = repo.load()
            books = repo.loadBooks()
        }
        Page.LIBRARY -> Library(books, importFile, createWordbook, renameBook, deleteBook, onBack = { page = Page.HOME }) { book -> selectedBook = book; page = Page.WORDBOOK }
        Page.WORDBOOK -> selectedBook?.let { WordbookEntries(it, deleteEntry, onBack = { page = Page.LIBRARY }) { entry -> selected = entry; page = Page.DETAIL } }
        Page.DETAIL -> selected?.let { entry -> Detail(entry, onBack = { page = Page.WORDBOOK }, onNoteChanged = { note ->
            repo.updateNote(entry.id, note)
            books = repo.loadBooks(); entries = repo.load()
            selectedBook = books.firstOrNull { it.id == selectedBook?.id }
            selected = selectedBook?.entries?.firstOrNull { it.id == entry.id }
        }) }
        Page.STUDY_SCOPE -> StudyScopePage(
            books = books,
            studyScope = studyScope,
            onBack = { page = Page.HOME },
            onStudyScopeChanged = { scope -> studyScope = scope; studyScopeRepository.save(scope) }
        )
        Page.SETTINGS -> NutstoreSettingsPage(
            repository = nutstoreSettings,
            themeMode = themeMode,
            warmBackground = warmBackground,
            onAppearanceSaved = onAppearanceSaved,
            cardLeftAligned = cardLeftAligned,
            showEnglishMeanings = showEnglishMeanings,
            onDisplaySettingsSaved = { leftAligned, showEnglish -> displayPreferences.edit().putBoolean("cardLeftAligned", leftAligned).putBoolean("showEnglishMeanings", showEnglish).apply(); cardLeftAligned = leftAligned; showEnglishMeanings = showEnglish },
            dictionaryRepository = dictionarySettings,
            syncMessage = syncMessage,
            betaUpdateState = betaUpdateState,
            onBack = { page = Page.HOME },
            onSync = syncFromNutstore,
            onDictionaryConfigSaved = { saved -> dictionaryConfig = saved; searchHistory = dictionaryHistory.trim(saved.historyLimit) },
            onCheckBeta = checkBetaUpdate,
            onUpdate = installUpdate
        )
    }
}

@Composable private fun Home(entries: List<WordEntry>, updateState: UpdateState, syncMessage: String, onImport: () -> Unit, onReview: () -> Unit, onReviewAll: () -> Unit, onReviewMarked: () -> Unit, onLibrary: () -> Unit, onManageStudyScope: () -> Unit, onSettings: () -> Unit, dictionaryConfig: BaiduDictionaryConfig, searchHistory: List<String>, books: List<StoredWordbook>, onLookup: (String, (Result<DictionaryResult>) -> Unit) -> Unit, onSaveToBook: (DictionaryResult, String) -> Result<Unit>, onCreateBook: (String) -> Result<StoredWordbook>, onDeleteHistory: (String) -> Unit, onCheckUpdate: () -> Unit, onUpdate: (UpdateInfo) -> Unit) {
    val due = entries.count { it.review.nextReviewAt == null || it.review.nextReviewAt <= System.currentTimeMillis() }
    val marked = entries.count { it.marked }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(topBar = { TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, scrolledContainerColor = MaterialTheme.colorScheme.background), title = { Text("LexiNote 背词") }, actions = { IconButton(onSettings) { Icon(Icons.Default.Settings, "设置") } }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.background) { listOf("背词", "查词").forEachIndexed { index, title -> Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title) }) } }
            if (selectedTab == 1) {
                DictionaryLookupPage(dictionaryConfig, searchHistory, books, onSettings, onLookup, onSaveToBook, onCreateBook, onDeleteHistory, Modifier.weight(1f))
                return@Scaffold
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("把 Zotero 生词本带在身边", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("从 LexiNote 导出的 JSON 文件导入，所有复习记录只保存在本机。")
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(20.dp)) { Text("今日待复习", style = MaterialTheme.typography.labelLarge); Text("$due", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold); Text("共 ${entries.size} 个词条") }
            }
            UpdateBanner(updateState, onCheckUpdate, onUpdate)
            syncMessage.takeIf { it.isNotBlank() }?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
            Button(onClick = onReview, Modifier.fillMaxWidth(), enabled = due > 0) { Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(8.dp)); Text("开始复习") }
            OutlinedButton(onClick = onReviewAll, Modifier.fillMaxWidth(), enabled = entries.isNotEmpty()) { Text("全部复习") }
            OutlinedButton(onClick = onReviewMarked, Modifier.fillMaxWidth(), enabled = marked > 0) { Icon(Icons.Default.Bookmark, null); Spacer(Modifier.width(8.dp)); Text("复习标记单词（$marked）") }
            OutlinedButton(onClick = onLibrary, Modifier.fillMaxWidth()) { Icon(Icons.Default.LibraryBooks, null); Spacer(Modifier.width(8.dp)); Text("Zotero 词库") }
            OutlinedButton(onClick = onImport, Modifier.fillMaxWidth()) { Icon(Icons.Default.FileOpen, null); Spacer(Modifier.width(8.dp)); Text("导入 LexiNote JSON") }
            OutlinedButton(onClick = onManageStudyScope, Modifier.fillMaxWidth()) { Icon(Icons.Default.LibraryBooks, null); Spacer(Modifier.width(8.dp)); Text("管理背词词库") }
            }
        }
    }
}

@Composable private fun DictionaryLookupPage(config: BaiduDictionaryConfig, searchHistory: List<String>, books: List<StoredWordbook>, onSettings: () -> Unit, onLookup: (String, (Result<DictionaryResult>) -> Unit) -> Unit, onSaveToBook: (DictionaryResult, String) -> Result<Unit>, onCreateBook: (String) -> Result<StoredWordbook>, onDeleteHistory: (String) -> Unit, modifier: Modifier = Modifier, showSettingsButton: Boolean = true) {
    var word by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<DictionaryResult?>(null) }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var savingResult by remember { mutableStateOf<DictionaryResult?>(null) }
    var creatingBookForResult by remember { mutableStateOf<DictionaryResult?>(null) }
    var historyToDelete by remember { mutableStateOf<String?>(null) }
    fun query(queryWord: String = word) {
        word = queryWord
        loading = true; result = null; message = "正在查词…"
        onLookup(queryWord) { response -> loading = false; response.onSuccess { result = it; message = "" }.onFailure { message = it.message ?: "查词失败" } }
    }
    LazyColumn(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("百度词典", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item { Text("输入英文单词，获取音标、词性释义和例句。", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { OutlinedTextField(word, { newWord -> word = newWord }, Modifier.fillMaxWidth(), label = { Text("英文单词") }, singleLine = true, enabled = !loading) }
        if (searchHistory.isNotEmpty()) {
            item { Text("历史记录", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
            items(searchHistory, key = { it.lowercase() }) { previousWord ->
                ListItem(colors = ListItemDefaults.colors(containerColor = Color.Transparent), headlineContent = { Text(previousWord) }, trailingContent = { IconButton(onClick = { historyToDelete = previousWord }) { Icon(Icons.Default.Delete, "删除历史记录") } }, modifier = Modifier.fillMaxWidth().clickable(enabled = !loading && config.isConfigured()) { query(previousWord) })
                HorizontalDivider()
            }
        }
        item { Button(onClick = ::query, modifier = Modifier.fillMaxWidth(), enabled = !loading && word.isNotBlank() && config.isConfigured()) { Text(if (loading) "查询中…" else "查词") } }
        if (!config.isConfigured()) item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("请先在设置中填写百度 API Key 和 Secret Key。", color = MaterialTheme.colorScheme.onSurfaceVariant); if (showSettingsButton) OutlinedButton(onClick = onSettings) { Text("打开设置") } } }
        message.takeIf { it.isNotBlank() }?.let { item { Text(it, color = if (loading) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant) } }
        result?.let { lookup ->
            item { HorizontalDivider() }
            item { Text(lookup.word, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
            lookup.phonetic.takeIf { it.isNotBlank() }?.let { item { Text("/$it/", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            item { Text(lookup.meanings.joinToString("\n"), style = MaterialTheme.typography.titleMedium) }
            if (lookup.examples.isNotEmpty()) item { Text("例句\n${lookup.examples.joinToString("\n") { "• $it" }}") }
            item { Button(onClick = { savingResult = lookup }, modifier = Modifier.fillMaxWidth()) { Text("保存到词库") } }
        }
    }
    savingResult?.let { lookup -> WordbookPickerDialog(
        books = books,
        onDismiss = { savingResult = null },
        onCreateBook = { creatingBookForResult = lookup },
        onSelect = { book ->
            onSaveToBook(lookup, book.id).onSuccess { message = "已保存到“${book.title}”" }.onFailure { message = it.message ?: "保存失败" }
            savingResult = null
        }
    ) }
    creatingBookForResult?.let { lookup -> CreateWordbookDialog(
        onDismiss = { creatingBookForResult = null },
        onCreate = { title ->
            onCreateBook(title).onSuccess { book ->
                onSaveToBook(lookup, book.id).onSuccess { message = "已新建“${book.title}”并保存" }.onFailure { message = it.message ?: "保存失败" }
                creatingBookForResult = null
                savingResult = null
            }.onFailure { message = it.message ?: "新建词库失败" }
        }
    ) }
    historyToDelete?.let { previousWord -> ConfirmDeleteDialog("删除历史记录", "确定删除“$previousWord”吗？", onDismiss = { historyToDelete = null }) { onDeleteHistory(previousWord); historyToDelete = null } }
}

@Composable private fun BetaUpdateBanner(state: UpdateState, onCheck: () -> Unit, onUpdate: (UpdateInfo) -> Unit) {
    when (state) {
        UpdateState.Checking -> Text("正在检查最新测试版…", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        UpdateState.UpToDate -> Row(verticalAlignment = Alignment.CenterVertically) { Text("暂无可安装的更新测试版", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall); TextButton(onClick = onCheck) { Text("重试") } }
        is UpdateState.Failed -> Row(verticalAlignment = Alignment.CenterVertically) { Text("无法检查测试版：${state.reason}", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall); TextButton(onClick = onCheck) { Text("重试") } }
        is UpdateState.Available -> Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                    Text("发现测试版 ${state.update.version}", fontWeight = FontWeight.Bold)
                    Text("测试版需由你主动选择安装", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { onUpdate(state.update) }) { Text("安装测试版") }
                }
                if (state.update.releaseNotes.isNotBlank()) {
                    Text("更新内容", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                    Text(state.update.releaseNotes, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable private fun UpdateBanner(state: UpdateState, onCheck: () -> Unit, onUpdate: (UpdateInfo) -> Unit) {
    when (state) {
        UpdateState.Checking -> Text("正在检查更新…", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        UpdateState.UpToDate -> Row(verticalAlignment = Alignment.CenterVertically) { Text("当前已是最新版本", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall); TextButton(onClick = onCheck) { Text("重试") } }
        is UpdateState.Failed -> Row(verticalAlignment = Alignment.CenterVertically) { Text("无法检查更新：${state.reason}", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall); TextButton(onClick = onCheck) { Text("重试") } }
        is UpdateState.Available -> Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("发现新版本 ${state.update.version}", fontWeight = FontWeight.Bold)
                        Text("下载完成后将打开系统安装器", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { onUpdate(state.update) }) { Text("下载更新") }
                }
                if (state.update.releaseNotes.isNotBlank()) {
                    Text("更新内容", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                    Text(state.update.releaseNotes, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable private fun ThemePreview(mode: ThemeMode, warmBackground: Boolean, modifier: Modifier = Modifier) {
    val colors = themeColors(mode, warmBackground, androidx.compose.foundation.isSystemInDarkTheme())
    MaterialTheme(colorScheme = colors) {
        Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = colors.background, border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)) {
            Box {
            ThemeBackdrop(mode, Modifier.matchParentSize())
            Column(Modifier.fillMaxSize().padding(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("今日复习", modifier = Modifier.fillMaxWidth(), color = if (mode == ThemeMode.SUNSET) Color(0xFFFFF8E8) else colors.onBackground, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1)
                LinearProgressIndicator(progress = { 0.4f }, modifier = Modifier.fillMaxWidth().height(3.dp), color = colors.primary, trackColor = colors.surfaceVariant)
                Surface(modifier = Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(12.dp), color = studyCardColor(mode, colors.surface), contentColor = colors.onSurface, shadowElevation = if (mode == ThemeMode.STARRY) 0.dp else 2.dp, tonalElevation = 1.dp) {
                    Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Surface(shape = RoundedCornerShape(50), color = colors.primaryContainer) {
                            Text("来自论文生词本", modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), color = colors.onPrimaryContainer, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("example", color = colors.onSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("/ɪɡˈzɑːmpəl/", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = colors.outlineVariant)
                        Text("n. 例子；示例", color = colors.onSurface, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp), color = colors.background, border = androidx.compose.foundation.BorderStroke(1.dp, colors.secondary)) {
                        Text("再记一次", modifier = Modifier.padding(vertical = 4.dp), color = colors.secondary, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1)
                    }
                    Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp), color = colors.primary) {
                        Text("认识了", modifier = Modifier.padding(vertical = 4.dp), color = colors.onPrimary, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
            }
            }
        }
    }
}
@Composable private fun NutstoreSettingsPage(repository: NutstoreSettingsRepository, themeMode: ThemeMode, warmBackground: Boolean, onAppearanceSaved: (ThemeMode, Boolean) -> Unit, cardLeftAligned: Boolean, showEnglishMeanings: Boolean, onDisplaySettingsSaved: (Boolean, Boolean) -> Unit, dictionaryRepository: BaiduDictionarySettingsRepository, syncMessage: String, betaUpdateState: UpdateState, onBack: () -> Unit, onSync: (NutstoreConfig) -> Unit, onDictionaryConfigSaved: (BaiduDictionaryConfig) -> Unit, onCheckBeta: () -> Unit, onUpdate: (UpdateInfo) -> Unit) {
    var config by remember { mutableStateOf(repository.load()) }
    var dictionaryConfig by remember { mutableStateOf(dictionaryRepository.load()) }
    var historyLimitText by remember { mutableStateOf(dictionaryConfig.historyLimit.toString()) }
    var selectedTheme by remember { mutableStateOf(themeMode) }
    var savedTheme by remember { mutableStateOf(themeMode) }
    val selectedWarmBackground = selectedTheme == ThemeMode.WARM

    var displayLeftAligned by remember { mutableStateOf(cardLeftAligned) }
    var savedDisplayLeftAligned by remember { mutableStateOf(cardLeftAligned) }
    var displayEnglishMeanings by remember { mutableStateOf(showEnglishMeanings) }
    var savedDisplayEnglishMeanings by remember { mutableStateOf(showEnglishMeanings) }
    var savedConfig by remember { mutableStateOf(config) }
    var savedDictionaryConfig by remember { mutableStateOf(dictionaryConfig) }
    var saveStatus by remember { mutableStateOf("") }
    var showExitDialog by remember { mutableStateOf(false) }
    val dirty = selectedTheme != savedTheme || config != savedConfig || dictionaryConfig != savedDictionaryConfig || displayLeftAligned != savedDisplayLeftAligned || displayEnglishMeanings != savedDisplayEnglishMeanings
    fun saveAll(onSaved: () -> Unit = {}) {
        runCatching {
            repository.save(config)
            dictionaryRepository.save(dictionaryConfig)
        }.onSuccess {
            onAppearanceSaved(selectedTheme, selectedWarmBackground)
            savedTheme = selectedTheme

            onDisplaySettingsSaved(displayLeftAligned, displayEnglishMeanings)
            savedDisplayEnglishMeanings = displayEnglishMeanings
            savedDisplayLeftAligned = displayLeftAligned
            savedConfig = config
            savedDictionaryConfig = dictionaryConfig
            onDictionaryConfigSaved(dictionaryConfig)
            saveStatus = "设置已保存。"
            onSaved()
        }.onFailure { saveStatus = it.message ?: "设置保存失败" }
    }
    fun requestExit() { if (dirty) showExitDialog = true else onBack() }
    BackHandler { requestExit() }
    if (showExitDialog) AlertDialog(
        onDismissRequest = { showExitDialog = false },
        title = { Text("未保存的设置") },
        text = { Text("设置尚未保存。是否保存后退出？") },
        confirmButton = { TextButton(onClick = { showExitDialog = false; saveAll(onBack) }) { Text("保存") } },
        dismissButton = {
            Row {
                TextButton(onClick = { showExitDialog = false; onBack() }) { Text("不保存") }
                TextButton(onClick = { showExitDialog = false }) { Text("继续编辑") }
            }
        }
    )
    Scaffold(topBar = { BackBar("设置", ::requestExit) }) { padding ->
        LazyColumn(Modifier.padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("显示设置", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            item { Text("主题") }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        listOf(ThemeMode.SYSTEM to "跟随系统", ThemeMode.LIGHT to "浅色", ThemeMode.WARM to "柔和暖色", ThemeMode.DARK to "深色", ThemeMode.EYE_COMFORT to "护眼", ThemeMode.STARRY to "星空", ThemeMode.SUNSET to "晚霞", ThemeMode.OCEAN to "海洋").forEach { (mode, label) ->
                            Row(Modifier.fillMaxWidth().clickable { selectedTheme = mode }, verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = selectedTheme == mode, onClick = { selectedTheme = mode })
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                    ThemePreview(selectedTheme, selectedWarmBackground, Modifier.weight(1f).height(192.dp))
                }
            }

            item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) { Text("显示英文释义"); Switch(checked = displayEnglishMeanings, onCheckedChange = { displayEnglishMeanings = it }) } }
            item { Text("单词卡片释义对齐方式") }
            item { Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clickable { displayLeftAligned = false }, verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = !displayLeftAligned, onClick = { displayLeftAligned = false }); Text("居中") }
                Spacer(Modifier.width(24.dp))
                Row(Modifier.clickable { displayLeftAligned = true }, verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = displayLeftAligned, onClick = { displayLeftAligned = true }); Text("左对齐") }
            } }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item { Text("百度文本翻译·词典版", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            item { Text("仅在查词时将输入的单词发送给百度。请在百度智能云创建文本翻译应用后填写 API Key 和 Secret Key。", style = MaterialTheme.typography.bodyMedium) }
            item { OutlinedTextField(dictionaryConfig.apiKey, { dictionaryConfig = dictionaryConfig.copy(apiKey = it) }, Modifier.fillMaxWidth(), label = { Text("百度 API Key") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()) }
            item { OutlinedTextField(dictionaryConfig.secretKey, { dictionaryConfig = dictionaryConfig.copy(secretKey = it) }, Modifier.fillMaxWidth(), label = { Text("百度 Secret Key") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()) }
            item { OutlinedTextField(historyLimitText, { value ->
                if (value.all(Char::isDigit) && value.length <= 2) {
                    historyLimitText = value
                    value.toIntOrNull()?.takeIf { it in 1..50 }?.let { dictionaryConfig = dictionaryConfig.copy(historyLimit = it) }
                }
            }, Modifier.fillMaxWidth(), label = { Text("历史记录数量") }, supportingText = { Text("默认 5 条，范围为 1–50 条") }, singleLine = true) }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item { Text("通过 WebDAV 同步词库", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            item { Text("请填写坚果云账号邮箱和在“第三方应用管理”中生成的应用密码，不要填写登录密码。App 每次打开时检查 LexiNote 文件夹，并将其中每个 JSON 建为独立生词本。", style = MaterialTheme.typography.bodyMedium) }
            item { OutlinedTextField(config.serverUrl, { config = config.copy(serverUrl = it) }, Modifier.fillMaxWidth(), label = { Text("WebDAV 地址") }, singleLine = true) }
            item { OutlinedTextField(config.username, { config = config.copy(username = it) }, Modifier.fillMaxWidth(), label = { Text("坚果云账号邮箱") }, singleLine = true) }
            item { OutlinedTextField(config.password, { config = config.copy(password = it) }, Modifier.fillMaxWidth(), label = { Text("第三方应用密码") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()) }
            item {
                OutlinedButton(onClick = {
                    runCatching { config.validate() }
                        .onSuccess { onSync(config) }
                        .onFailure { saveStatus = it.message ?: "请先填写完整、有效的设置" }
                }, modifier = Modifier.fillMaxWidth(), enabled = config.isConfigured()) { Text("立即从坚果云同步") }
            }
            (syncMessage.ifBlank { saveStatus }).takeIf { it.isNotBlank() }?.let { item { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) } }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item { Text("测试版", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            item { BetaUpdateBanner(betaUpdateState, onCheckBeta, onUpdate) }
            item {
                val channel = if (BuildConfig.VERSION_NAME.contains("-beta")) "测试版" else "正式版"
                Text("当前版本：${BuildConfig.VERSION_NAME}（$channel）", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            item { Button(onClick = { saveAll() }, modifier = Modifier.fillMaxWidth()) { Text("保存设置") } }
        }
    }
}

@Composable private fun StudyScopePage(books: List<StoredWordbook>, studyScope: StudyScope, onBack: () -> Unit, onStudyScopeChanged: (StudyScope) -> Unit) {
    Scaffold(topBar = { BackBar("管理背词词库", onBack) }) { padding ->
        LazyColumn(Modifier.padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("背词范围", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            item { Text("首页待复习数量和开始复习的内容，仅包含这里选定的生词本。", style = MaterialTheme.typography.bodyMedium) }
            item {
                Row(Modifier.fillMaxWidth().clickable {
                    onStudyScopeChanged(if (studyScope.useAllBooks) StudyScope(false, books.map { it.id }.toSet()) else StudyScope(true))
                }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(studyScope.useAllBooks, onCheckedChange = { checked ->
                        onStudyScopeChanged(if (checked) StudyScope(true) else StudyScope(false, books.map { it.id }.toSet()))
                    })
                    Text("全部 Zotero 词库", fontWeight = FontWeight.Medium)
                }
            }
            if (!studyScope.useAllBooks) {
                if (books.isEmpty()) item { Text("尚无可选择的生词本。", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                items(books, key = { it.id }) { book ->
                    val checked = book.id in studyScope.selectedBookIds
                    Row(Modifier.fillMaxWidth().clickable {
                        val selectedIds = if (checked) studyScope.selectedBookIds - book.id else studyScope.selectedBookIds + book.id
                        onStudyScopeChanged(studyScope.copy(selectedBookIds = selectedIds))
                    }.padding(start = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, onCheckedChange = { selected ->
                            val selectedIds = if (selected) studyScope.selectedBookIds + book.id else studyScope.selectedBookIds - book.id
                            onStudyScopeChanged(studyScope.copy(selectedBookIds = selectedIds))
                        })
                        Column {
                            Text(book.title)
                            Text("${book.entries.size} 个词条", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun ReviewPage(entries: List<WordEntry>, mode: ReviewMode, cardLeftAligned: Boolean, showEnglishMeanings: Boolean, dictionaryConfig: BaiduDictionaryConfig, searchHistory: List<String>, books: List<StoredWordbook>, onBack: () -> Unit, onLookup: (String, (Result<DictionaryResult>) -> Unit) -> Unit, onSaveToBook: (DictionaryResult, String) -> Result<Unit>, onCreateBook: (String) -> Result<StoredWordbook>, onDeleteHistory: (String) -> Unit, onMarkedChanged: (WordEntry, Boolean) -> Unit, onNoteChanged: (WordEntry, String) -> Unit, onGrade: (WordEntry, Int, Boolean?) -> Unit) {
    var queueIds by remember(mode) { mutableStateOf(ReviewSession.shuffledIds(entries, mode)) }
    var reviewProgress by remember(mode) { mutableStateOf(ReviewProgress()) }
    var showLookup by remember { mutableStateOf(false) }
    var showNote by remember { mutableStateOf(false) }
    val sessionTotal = queueIds.size
    val card = queueIds.getOrNull(reviewProgress.currentIndex)?.let { id -> entries.firstOrNull { it.id == id } }
    val completed = reviewProgress.reviewedIndices.size
    val progress = if (sessionTotal == 0) 1f else completed.toFloat() / sessionTotal
    val finished = reviewProgress.isComplete(sessionTotal)
    var reveal by remember(card?.id) { mutableStateOf(false) }
    if (showNote && card != null) {
        NoteDialog(card, onDismiss = { showNote = false }, onSave = { onNoteChanged(card, it); showNote = false })
    }
    if (showLookup) {
        ReviewLookupPage(dictionaryConfig, searchHistory, books, onLookup, onSaveToBook, onCreateBook, onDeleteHistory, onBack = { showLookup = false })
    } else Scaffold(containerColor = if (LocalThemeMode.current == ThemeMode.STARRY || LocalThemeMode.current == ThemeMode.SUNSET) Color.Transparent else MaterialTheme.colorScheme.background, contentColor = if (LocalThemeMode.current == ThemeMode.SUNSET) Color(0xFFFFF8E8) else MaterialTheme.colorScheme.onBackground) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 14.dp)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp), modifier = Modifier.align(Alignment.CenterStart), colors = ButtonDefaults.textButtonColors(contentColor = if (LocalThemeMode.current == ThemeMode.SUNSET) Color(0xFFFFF4DF) else MaterialTheme.colorScheme.primary)) { Text("结束学习") }
                Text(if (finished) "本轮完成" else mode.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (!finished) {
                    IconButton(onClick = { showNote = true }, enabled = card != null, modifier = Modifier.align(Alignment.CenterStart)) {
                        Icon(Icons.Default.MenuBook, contentDescription = if (card?.note.isNullOrBlank()) "添加笔记" else "查看和编辑笔记", tint = if (card?.note.isNullOrBlank()) LocalContentColor.current else MaterialTheme.colorScheme.primary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { reviewProgress = reviewProgress.goBack() }, enabled = reviewProgress.canGoBack()) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "上一个单词")
                        }
                        Text("$completed / $sessionTotal", color = if (LocalThemeMode.current == ThemeMode.SUNSET) Color(0xFFFFEFDA) else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = { reviewProgress = reviewProgress.goForward(sessionTotal) }, enabled = reviewProgress.canGoForward(sessionTotal)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "下一个单词")
                        }
                    }
                    Row(modifier = Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { card?.let { onMarkedChanged(it, !it.marked) } }, enabled = card != null) {
                        Icon(
                            imageVector = if (card?.marked == true) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (card?.marked == true) "取消标记" else "标记单词",
                            tint = if (card?.marked == true) MaterialTheme.colorScheme.tertiary else LocalContentColor.current
                        )
                    }
                    IconButton(onClick = { showLookup = true }) { Icon(Icons.Default.Search, "查词") }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(7.dp), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(Modifier.height(24.dp))
            if (card == null || finished) CompletedReview(mode, sessionTotal, onBack)
            else StudyCard(card, mode, reveal, cardLeftAligned, showEnglishMeanings, { reveal = true }) { entry, grade, marked ->
                reviewProgress = reviewProgress.gradeCurrent(sessionTotal)
                onGrade(entry, grade, marked)
            }
        }
    }
}

@Composable private fun ReviewLookupPage(config: BaiduDictionaryConfig, searchHistory: List<String>, books: List<StoredWordbook>, onLookup: (String, (Result<DictionaryResult>) -> Unit) -> Unit, onSaveToBook: (DictionaryResult, String) -> Result<Unit>, onCreateBook: (String) -> Result<StoredWordbook>, onDeleteHistory: (String) -> Unit, onBack: () -> Unit) {
    Scaffold(topBar = { TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, scrolledContainerColor = MaterialTheme.colorScheme.background), title = { Text("查词") }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回复习") } }) }) { padding ->
        DictionaryLookupPage(config, searchHistory, books, onSettings = {}, onLookup = onLookup, onSaveToBook = onSaveToBook, onCreateBook = onCreateBook, onDeleteHistory = onDeleteHistory, modifier = Modifier.fillMaxSize().padding(padding), showSettingsButton = false)
    }
}

@Composable private fun StudyCard(card: WordEntry, mode: ReviewMode, reveal: Boolean, cardLeftAligned: Boolean, showEnglishMeanings: Boolean, onReveal: () -> Unit, onGrade: (WordEntry, Int, Boolean?) -> Unit) {
    val cardShape = RoundedCornerShape(28.dp)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f).clickable(enabled = !reveal, onClick = onReveal),
            shape = cardShape,
            color = studyCardColor(LocalThemeMode.current, MaterialTheme.colorScheme.surface),
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = if (LocalThemeMode.current == ThemeMode.STARRY) 0.dp else 5.dp,
            tonalElevation = 1.dp
        ) {
            Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) { Text("来自论文生词本", modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelMedium) }
                Spacer(Modifier.height(28.dp))
                Text(card.word, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                card.phonetic.takeIf { it.isNotBlank() }?.let { Text(it, modifier = Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium) }
                Spacer(Modifier.height(26.dp))
                if (!reveal) {
                    Text("先想想它的意思", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(16.dp))
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer) { Text("轻触卡片查看释义", modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Medium) }
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(22.dp))
                    Text(displayMeanings(card.meanings, showEnglishMeanings), modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge, textAlign = if (cardLeftAligned) TextAlign.Start else TextAlign.Center)
                    card.sourceSentence?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(24.dp))
                        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        if (!reveal) Button(onClick = onReveal, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) { Text("查看释义", fontWeight = FontWeight.Bold) }
        else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val markedReview = mode == ReviewMode.MARKED
            OutlinedButton(onClick = { onGrade(card, 0, if (markedReview) true else null) }, modifier = Modifier.weight(1f).heightIn(min = 64.dp), shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary)) {
                Text(if (markedReview) "不认识\n保留标记" else "再记一次\n明天复习", textAlign = TextAlign.Center)
            }
            Button(onClick = { onGrade(card, 2, if (markedReview) false else null) }, modifier = Modifier.weight(1f).heightIn(min = 64.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Text(if (markedReview) "认识\n取消标记" else "认识了\n间隔复习", textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable private fun CompletedReview(mode: ReviewMode, completed: Int, onBack: () -> Unit) = Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
    Text(if (mode == ReviewMode.MARKED) "标记复习完成" else "本轮复习完成", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
    Text(if (mode == ReviewMode.MARKED) "已完成 $completed 个标记词复习。" else "每一次回忆，都会让知识更牢固。", modifier = Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    Button(onClick = onBack, modifier = Modifier.padding(top = 28.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) { Text("返回首页") }
}

@Composable private fun Library(books: List<StoredWordbook>, onImport: () -> Unit, onCreateBook: (String) -> Result<StoredWordbook>, onRenameBook: (String, String) -> Result<Unit>, onDeleteBook: (String) -> Unit, onBack: () -> Unit, onOpen: (StoredWordbook) -> Unit) {
    var showCreateBook by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var editingBook by remember { mutableStateOf<StoredWordbook?>(null) }
    var deletingBook by remember { mutableStateOf<StoredWordbook?>(null) }
    Scaffold(topBar = { TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, scrolledContainerColor = MaterialTheme.colorScheme.background), title = { Text("Zotero 词库（${books.size}）") }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } }, actions = { IconButton(onImport) { Icon(Icons.Default.FileOpen, "导入") }; IconButton(onClick = { showCreateBook = true }) { Icon(Icons.Default.Add, "新建词库") } }) }) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            item { Text("Zotero", modifier = Modifier.padding(20.dp, 16.dp, 20.dp, 4.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
            item { Text("坚果云 LexiNote 文件夹中的每个 JSON 都会成为一个独立生词本。", modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(books, key = { it.id }) { book ->
                ListItem(colors = ListItemDefaults.colors(containerColor = Color.Transparent), headlineContent = { Text(book.title, fontWeight = FontWeight.SemiBold) }, supportingContent = { Text("${book.entries.size} 个词条") }, trailingContent = { IconButton(onClick = { editingBook = book }) { Icon(Icons.Default.Edit, "编辑词库") } }, modifier = Modifier.clickable { onOpen(book) })
                HorizontalDivider()
            }
            message.takeIf { it.isNotBlank() }?.let { item { Text(it, modifier = Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) } }
        }
    }
    if (showCreateBook) CreateWordbookDialog(
        onDismiss = { showCreateBook = false },
        onCreate = { title -> onCreateBook(title).onSuccess { message = "已新建词库“${it.title}”"; showCreateBook = false }.onFailure { message = it.message ?: "新建词库失败" } }
    )
    editingBook?.let { book -> EditWordbookDialog(book, onDismiss = { editingBook = null }, onRename = { title -> onRenameBook(book.id, title).onSuccess { message = "已修改词库名称"; editingBook = null }.onFailure { message = it.message ?: "修改失败" } }, onDelete = { editingBook = null; deletingBook = book }) }
    deletingBook?.let { book -> ConfirmDeleteDialog("删除词库", "确定删除“${book.title}”及其中全部词条吗？此操作不会删除坚果云上的 JSON 文件。", onDismiss = { deletingBook = null }) { onDeleteBook(book.id); deletingBook = null; message = "已删除词库“${book.title}”" } }
}

@Composable private fun WordbookPickerDialog(books: List<StoredWordbook>, onDismiss: () -> Unit, onCreateBook: () -> Unit, onSelect: (StoredWordbook) -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("保存到词库") },
    text = {
        if (books.isEmpty()) Text("暂无词库，请先新建一个词库。")
        else LazyColumn { items(books, key = { it.id }) { book -> ListItem(colors = ListItemDefaults.colors(containerColor = Color.Transparent), headlineContent = { Text(book.title) }, supportingContent = { Text("${book.entries.size} 个词条") }, modifier = Modifier.fillMaxWidth().clickable { onSelect(book) }) } }
    },
    confirmButton = { TextButton(onClick = onCreateBook) { Text("新建词库") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
)

@Composable private fun CreateWordbookDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建词库") },
        text = { OutlinedTextField(title, { title = it }, label = { Text("词库名称") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onCreate(title) }, enabled = title.trim().isNotEmpty()) { Text("新建") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable private fun EditWordbookDialog(book: StoredWordbook, onDismiss: () -> Unit, onRename: (String) -> Unit, onDelete: () -> Unit) {
    var title by remember(book.id) { mutableStateOf(book.title) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑词库") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(title, { title = it }, label = { Text("词库名称") }, singleLine = true)
            Text("仅修改 App 本地名称，不会重命名坚果云 JSON 文件。同步仍使用原远端文件匹配词库。", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onDelete) { Text("删除词库", color = MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { TextButton(onClick = { onRename(title) }, enabled = title.trim().isNotEmpty()) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable private fun ConfirmDeleteDialog(title: String, message: String, onDismiss: () -> Unit, onConfirm: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(message) },
    confirmButton = { TextButton(onClick = onConfirm) { Text("删除", color = MaterialTheme.colorScheme.error) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
)

@Composable private fun WordbookEntries(book: StoredWordbook, onDeleteEntry: (String, String) -> Unit, onBack: () -> Unit, onOpen: (WordEntry) -> Unit) {
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    var deletingEntry by remember { mutableStateOf<WordEntry?>(null) }
    val visible = book.entries.filter { it.word.contains(query, true) || it.meanings.any { meaning -> meaning.contains(query, true) } }
    Scaffold(topBar = { TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, scrolledContainerColor = MaterialTheme.colorScheme.background), title = { Text("${book.title}（${book.entries.size}）") }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } }, actions = { IconButton(onClick = { editing = !editing }) { Icon(Icons.Default.Edit, if (editing) "完成编辑" else "编辑词条") } }) }) { padding ->
        Column(Modifier.padding(padding)) {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(16.dp), label = { Text("搜索单词或释义") }, singleLine = true)
            LazyColumn { items(visible, key = { it.id }) { entry ->
                ListItem(colors = ListItemDefaults.colors(containerColor = Color.Transparent), headlineContent = { Text(entry.word, fontWeight = FontWeight.SemiBold) }, supportingContent = { Text(entry.meanings.firstOrNull() ?: "暂无释义", maxLines = 1, overflow = TextOverflow.Ellipsis) }, trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (entry.note.isNotBlank()) Icon(Icons.Default.MenuBook, contentDescription = "有笔记", tint = MaterialTheme.colorScheme.primary)
                        if (editing) IconButton(onClick = { deletingEntry = entry }) { Icon(Icons.Default.Delete, "删除词条") }
                    }
                }, modifier = Modifier.clickable(enabled = !editing) { onOpen(entry) })
                HorizontalDivider()
            } }
        }
    }
    deletingEntry?.let { entry -> ConfirmDeleteDialog("删除词条", "确定从“${book.title}”删除“${entry.word}”吗？", onDismiss = { deletingEntry = null }) { onDeleteEntry(book.id, entry.id); deletingEntry = null } }
}

@Composable private fun NoteDialog(entry: WordEntry, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var draft by rememberSaveable(entry.id) { mutableStateOf(entry.note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${entry.word} 的笔记") },
        text = { OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth(), label = { Text("笔记") }, minLines = 4) },
        confirmButton = { TextButton(onClick = { onSave(draft) }) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable private fun Detail(entry: WordEntry, onBack: () -> Unit, onNoteChanged: (String) -> Unit) {
    var showNote by remember(entry.id) { mutableStateOf(false) }
    if (showNote) NoteDialog(entry, onDismiss = { showNote = false }, onSave = { onNoteChanged(it); showNote = false })
    Scaffold(topBar = { BackBar(entry.word, onBack) }) { padding -> LazyColumn(Modifier.padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { if (entry.phonetic.isNotBlank()) Text(entry.phonetic, style = MaterialTheme.typography.titleMedium) }
        item { Text(entry.meanings.joinToString("\n"), style = MaterialTheme.typography.titleLarge) }
        entry.example.takeIf { it.isNotBlank() }?.let { item { Text("例句\n$it") } }
        entry.sourceSentence?.takeIf { it.isNotBlank() }?.let { item { Text("原文\n$it") } }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("笔记")
                    Text(entry.note.ifBlank { "暂无笔记" })
                }
                IconButton(onClick = { showNote = true }) { Icon(Icons.Default.Edit, contentDescription = "编辑笔记") }
            }
        }
        entry.source?.let { item { Text("来源：${it.title}${it.pageLabel?.let { page -> " · 第 $page 页" } ?: ""}", style = MaterialTheme.typography.bodySmall) } }
    } }
}

@Composable private fun BackBar(title: String, onBack: () -> Unit, onAction: (() -> Unit)? = null) = TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, scrolledContainerColor = MaterialTheme.colorScheme.background), title = { Text(title) }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } }, actions = { if (onAction != null) IconButton(onAction) { Icon(Icons.Default.FileOpen, "导入") } })
