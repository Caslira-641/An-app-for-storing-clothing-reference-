package com.example.ui

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.navigation.DetailRoutes
import com.example.ui.navigation.TopSection
import com.example.ui.screens.CollectionDetailScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LibraryViewMode
import com.example.ui.screens.ReferenceDetailScreen
import com.example.ui.screens.ReferenceGalleryScreen
import com.example.ui.screens.ReferenceReviewScreen
import com.example.ui.screens.ScreenshotInboxScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.theme.SidebarCharcoal
import com.example.ui.theme.SidebarMuted
import com.example.ui.theme.SidebarOnSurface
import com.example.ui.theme.ThreadVaultTheme
import com.example.ui.viewmodel.ThreadVaultViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadVaultApp(
    viewModel: ThreadVaultViewModel,
    sharedUrisEvent: List<Uri>,
    onConsumeSharedUris: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val allReferences by viewModel.allReferences.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val inboxReferences by viewModel.inboxReferences.collectAsStateWithLifecycle()
    val recentlyViewed by viewModel.recentlyViewed.collectAsStateWithLifecycle()
    val filteredReferences by viewModel.filteredReferences.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val crossRefs by viewModel.collectionCrossRefs.collectAsStateWithLifecycle()
    val importQueue by viewModel.importQueue.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(sharedUrisEvent) {
        if (sharedUrisEvent.isNotEmpty()) {
            viewModel.importUris(sharedUrisEvent, fromInboxShare = true, sourceHint = "Android Share Sheet")
            navController.navigate(TopSection.SCREENSHOT_INBOX.route) { launchSingleTop = true }
            onConsumeSharedUris()
        }
    }

    // Launchers
    val multiImageUploader = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(50)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importUris(uris, fromInboxShare = false)
            navController.navigate(TopSection.SCREENSHOT_INBOX.route) { launchSingleTop = true }
        }
    }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(30)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importUris(uris, fromInboxShare = true, sourceHint = "Phone Screenshots")
            navController.navigate(TopSection.SCREENSHOT_INBOX.route) { launchSingleTop = true }
        }
    }

    val docImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importUris(uris, fromInboxShare = false, sourceHint = "Files Picker")
            navController.navigate(TopSection.SCREENSHOT_INBOX.route) { launchSingleTop = true }
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> uri?.let(viewModel::exportFullZip) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::exportJson) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(viewModel::exportCsv) }

    val restoreZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.restoreFullZip(it) } }

    fun launchUploadImages() {
        multiImageUploader.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun launchImportScreenshots() {
        screenshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun pasteFromClipboard() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip
        if (clip != null && clip.itemCount > 0) {
            val item = clip.getItemAt(0)
            val uri = item.uri
            if (uri != null) {
                viewModel.importUris(listOf(uri), fromInboxShare = true, sourceHint = "Clipboard")
                navController.navigate(TopSection.SCREENSHOT_INBOX.route) { launchSingleTop = true }
                return
            }
            val text = item.text?.toString()?.trim()
            if (!text.isNullOrBlank() && (text.startsWith("content://") || text.startsWith("file://"))) {
                viewModel.importUris(listOf(Uri.parse(text)), fromInboxShare = true, sourceHint = "Clipboard")
                navController.navigate(TopSection.SCREENSHOT_INBOX.route) { launchSingleTop = true }
                return
            }
        }
        viewModel.postBanner("No image found in clipboard. Copy an image or use Upload / Share.")
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: TopSection.DASHBOARD.route
    val currentTopSection = TopSection.entries.firstOrNull { it.route == currentRoute }
    val isDetailRoute = currentTopSection == null

    fun navigateToSection(section: TopSection) {
        navController.navigate(section.route) {
            popUpTo(TopSection.DASHBOARD.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    ThreadVaultTheme(themeMode = preferences.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 720.dp

            val mainContent: @Composable () -> Unit = {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (!isDetailRoute) {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = currentTopSection?.label ?: "THREADVAULT",
                                        style = MaterialTheme.typography.headlineMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                navigationIcon = {
                                    if (!isWideScreen) {
                                        IconButton(
                                            onClick = { scope.launch { drawerState.open() } },
                                            modifier = Modifier.testTag("open_drawer_button")
                                        ) {
                                            Icon(Icons.Outlined.Menu, contentDescription = "Open menu")
                                        }
                                    }
                                },
                                actions = {
                                    TextButton(
                                        onClick = ::launchUploadImages,
                                        modifier = Modifier.testTag("topbar_import_button")
                                    ) {
                                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Import")
                                    }
                                }
                            )
                        }
                    },
                    bottomBar = {
                        if (!isWideScreen && !isDetailRoute) {
                            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                                TopSection.entries.filter { it.showInBottomBar }.forEach { section ->
                                    val selected = currentRoute == section.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToSection(section) },
                                        icon = {
                                            val iconVec = if (selected) section.selectedIcon else section.unselectedIcon
                                            if (section == TopSection.SCREENSHOT_INBOX && inboxReferences.isNotEmpty()) {
                                                BadgedBox(badge = { Badge { Text("${inboxReferences.size}") } }) {
                                                    Icon(iconVec, contentDescription = section.label)
                                                }
                                            } else {
                                                Icon(iconVec, contentDescription = section.label)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = when (section) {
                                                    TopSection.DASHBOARD -> "Archive"
                                                    TopSection.ALL_REFERENCES -> "All Refs"
                                                    TopSection.SCREENSHOT_INBOX -> "Inbox"
                                                    TopSection.COLLECTIONS -> "Boards"
                                                    TopSection.AI_SEARCH -> "Search"
                                                    else -> section.label
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        NavHost(
                            navController = navController,
                            startDestination = TopSection.DASHBOARD.route
                        ) {
                            composable(TopSection.DASHBOARD.route) {
                                DashboardScreen(
                                    allReferences = allReferences,
                                    inboxReferences = inboxReferences,
                                    recentlyViewed = recentlyViewed,
                                    favorites = favorites,
                                    collections = collections,
                                    isLiveGeminiConnected = viewModel.isLiveGeminiConnected,
                                    onUploadImages = ::launchUploadImages,
                                    onImportScreenshots = ::launchImportScreenshots,
                                    onPasteImage = ::pasteFromClipboard,
                                    onOpenInbox = { navigateToSection(TopSection.SCREENSHOT_INBOX) },
                                    onBrowseGarments = { navigateToSection(TopSection.GARMENTS) },
                                    onBrowseDesignLibrary = { navigateToSection(TopSection.DESIGN_LIBRARY) },
                                    onOpenReference = { id -> navController.navigate(DetailRoutes.referenceDetail(id)) },
                                    onReviewReference = { id -> navController.navigate(DetailRoutes.referenceReview(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onOpenCollection = { id -> navController.navigate(DetailRoutes.collectionDetail(id)) },
                                    onOpenCategory = { cat ->
                                        viewModel.updateFilter { it.copy(garmentType = cat) }
                                        navigateToSection(TopSection.ALL_REFERENCES)
                                    }
                                )
                            }

                            composable(TopSection.ALL_REFERENCES.route) {
                                ReferenceGalleryScreen(
                                    mode = LibraryViewMode.ALL,
                                    references = filteredReferences,
                                    categories = categories,
                                    filterState = filterState,
                                    layoutMode = preferences.galleryLayoutMode,
                                    gridColumns = preferences.gridColumns,
                                    onLayoutChange = viewModel::setGalleryLayout,
                                    onColumnsChange = viewModel::setGridColumns,
                                    onUpdateFilter = viewModel::updateFilter,
                                    onClearFilters = viewModel::clearFilters,
                                    onCreateCategory = { n, g -> viewModel.createCategory(n, g) },
                                    onOpenReference = { id -> navController.navigate(DetailRoutes.referenceDetail(id)) },
                                    onReviewReference = { id -> navController.navigate(DetailRoutes.referenceReview(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onImportClick = ::launchUploadImages
                                )
                            }

                            composable(TopSection.GARMENTS.route) {
                                ReferenceGalleryScreen(
                                    mode = LibraryViewMode.GARMENTS,
                                    references = filteredReferences,
                                    categories = categories,
                                    filterState = filterState,
                                    layoutMode = preferences.galleryLayoutMode,
                                    gridColumns = preferences.gridColumns,
                                    onLayoutChange = viewModel::setGalleryLayout,
                                    onColumnsChange = viewModel::setGridColumns,
                                    onUpdateFilter = viewModel::updateFilter,
                                    onClearFilters = viewModel::clearFilters,
                                    onCreateCategory = { n, g -> viewModel.createCategory(n, g) },
                                    onOpenReference = { id -> navController.navigate(DetailRoutes.referenceDetail(id)) },
                                    onReviewReference = { id -> navController.navigate(DetailRoutes.referenceReview(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onImportClick = ::launchUploadImages
                                )
                            }

                            composable(TopSection.DESIGN_LIBRARY.route) {
                                ReferenceGalleryScreen(
                                    mode = LibraryViewMode.DESIGN_LIBRARY,
                                    references = filteredReferences,
                                    categories = categories,
                                    filterState = filterState,
                                    layoutMode = preferences.galleryLayoutMode,
                                    gridColumns = preferences.gridColumns,
                                    onLayoutChange = viewModel::setGalleryLayout,
                                    onColumnsChange = viewModel::setGridColumns,
                                    onUpdateFilter = viewModel::updateFilter,
                                    onClearFilters = viewModel::clearFilters,
                                    onCreateCategory = { n, g -> viewModel.createCategory(n, g) },
                                    onOpenReference = { id -> navController.navigate(DetailRoutes.referenceDetail(id)) },
                                    onReviewReference = { id -> navController.navigate(DetailRoutes.referenceReview(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onImportClick = ::launchUploadImages
                                )
                            }

                            composable(TopSection.FAVORITES.route) {
                                ReferenceGalleryScreen(
                                    mode = LibraryViewMode.FAVORITES,
                                    references = filteredReferences,
                                    categories = categories,
                                    filterState = filterState,
                                    layoutMode = preferences.galleryLayoutMode,
                                    gridColumns = preferences.gridColumns,
                                    onLayoutChange = viewModel::setGalleryLayout,
                                    onColumnsChange = viewModel::setGridColumns,
                                    onUpdateFilter = viewModel::updateFilter,
                                    onClearFilters = viewModel::clearFilters,
                                    onCreateCategory = { n, g -> viewModel.createCategory(n, g) },
                                    onOpenReference = { id -> navController.navigate(DetailRoutes.referenceDetail(id)) },
                                    onReviewReference = { id -> navController.navigate(DetailRoutes.referenceReview(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onImportClick = ::launchUploadImages
                                )
                            }

                            composable(TopSection.SCREENSHOT_INBOX.route) {
                                ScreenshotInboxScreen(
                                    inboxReferences = inboxReferences,
                                    importQueue = importQueue,
                                    isLiveGeminiConnected = viewModel.isLiveGeminiConnected,
                                    onUploadImages = ::launchUploadImages,
                                    onImportScreenshots = ::launchImportScreenshots,
                                    onPasteImage = ::pasteFromClipboard,
                                    onOpenDocumentPicker = { docImagePicker.launch(arrayOf("image/*")) },
                                    onRetryQueueItem = viewModel::retryQueueItem,
                                    onRemoveQueueItem = viewModel::removeQueueItem,
                                    onReviewReference = { id -> navController.navigate(DetailRoutes.referenceReview(id)) },
                                    onOpenExistingReference = { id -> navController.navigate(DetailRoutes.referenceDetail(id)) },
                                    onCancelDuplicateReference = { id -> viewModel.deleteReference(id) },
                                    onBulkApprove = viewModel::bulkApprove,
                                    onReanalyze = viewModel::analyzeReference
                                )
                            }

                            composable(TopSection.COLLECTIONS.route) {
                                CollectionsScreen(
                                    collections = collections,
                                    allReferences = allReferences,
                                    crossRefs = crossRefs,
                                    onCreateCollection = viewModel::createCollection,
                                    onOpenCollection = { id -> navController.navigate(DetailRoutes.collectionDetail(id)) }
                                )
                            }

                            composable(TopSection.AI_SEARCH.route) {
                                SmartSearchScreen(
                                    searchState = searchState,
                                    allReferences = allReferences,
                                    isLiveGeminiConnected = viewModel.isLiveGeminiConnected,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onRunSearch = viewModel::runSmartSearch,
                                    onOpenReference = { id -> navController.navigate(DetailRoutes.referenceDetail(id)) },
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                            }

                            composable(TopSection.SETTINGS.route) {
                                val storageStats = remember(allReferences.size) { viewModel.getStorageStats() }
                                SettingsScreen(
                                    preferences = preferences,
                                    categories = categories,
                                    cloudSyncState = cloudSyncState,
                                    storageStats = storageStats,
                                    onThemeChange = viewModel::setThemeMode,
                                    onAutoAnalyzeChange = viewModel::setAutoAnalyze,
                                    onSendToInboxChange = viewModel::setSendToInbox,
                                    onLayoutChange = viewModel::setGalleryLayout,
                                    onGridColumnsChange = viewModel::setGridColumns,
                                    onDupThresholdChange = viewModel::setDuplicateThreshold,
                                    onCreateCategory = { n, g -> viewModel.createCategory(n, g) },
                                    onRenameCategory = viewModel::renameCategory,
                                    onMoveCategory = viewModel::moveCategory,
                                    onDeleteCategory = viewModel::deleteCategory,
                                    onExportJson = { exportJsonLauncher.launch("threadvault_metadata.json") },
                                    onExportCsv = { exportCsvLauncher.launch("threadvault_archive.csv") },
                                    onExportFullZip = { exportZipLauncher.launch("threadvault_backup.zip") },
                                    onRestoreZip = { restoreZipLauncher.launch(arrayOf("application/zip", "application/octet-stream")) }
                                )
                            }

                            composable(
                                route = DetailRoutes.REFERENCE_DETAIL,
                                arguments = listOf(navArgument("referenceId") { type = NavType.StringType })
                            ) { entry ->
                                val refId = entry.arguments?.getString("referenceId").orEmpty()
                                val ref by viewModel.observeReference(refId).collectAsStateWithLifecycle(initialValue = null)
                                val assignedCols by viewModel.observeCollectionIdsForReference(refId)
                                    .collectAsStateWithLifecycle(initialValue = emptyList())

                                LaunchedEffect(refId) { viewModel.markViewed(refId) }

                                ref?.let { entity ->
                                    ReferenceDetailScreen(
                                        reference = entity,
                                        allCollections = collections,
                                        assignedCollectionIds = assignedCols,
                                        isLiveGeminiConnected = viewModel.isLiveGeminiConnected,
                                        loadRelated = viewModel::loadRelatedReferences,
                                        onBack = { navController.popBackStack() },
                                        onEditReview = { navController.navigate(DetailRoutes.referenceReview(entity.id)) },
                                        onToggleFavorite = { viewModel.toggleFavorite(entity) },
                                        onDuplicate = {
                                            viewModel.duplicateReference(entity.id) { copyId ->
                                                navController.navigate(DetailRoutes.referenceDetail(copyId))
                                            }
                                        },
                                        onDelete = {
                                            viewModel.deleteReference(entity.id) {
                                                navController.popBackStack()
                                            }
                                        },
                                        onUpdateCollections = { ids -> viewModel.setReferenceCollections(entity.id, ids) },
                                        onSaveManufacturingNotes = { notes, personal ->
                                            viewModel.saveManufacturingNotes(entity.id, notes, personal)
                                        },
                                        onFindSimilar = {
                                            viewModel.runSmartSearch("", entity.id)
                                            navigateToSection(TopSection.AI_SEARCH)
                                        },
                                        onOpenRelated = { relId ->
                                            navController.navigate(DetailRoutes.referenceDetail(relId))
                                        }
                                    )
                                }
                            }

                            composable(
                                route = DetailRoutes.REFERENCE_REVIEW,
                                arguments = listOf(navArgument("referenceId") { type = NavType.StringType })
                            ) { entry ->
                                val refId = entry.arguments?.getString("referenceId").orEmpty()
                                val ref by viewModel.observeReference(refId).collectAsStateWithLifecycle(initialValue = null)

                                ref?.let { entity ->
                                    ReferenceReviewScreen(
                                        reference = entity,
                                        categories = categories,
                                        isLiveGeminiConnected = viewModel.isLiveGeminiConnected,
                                        onBack = { navController.popBackStack() },
                                        onReanalyze = { viewModel.analyzeReference(entity.id) },
                                        onSaveReference = { edited ->
                                            viewModel.approveAndSave(edited) {
                                                navController.popBackStack()
                                            }
                                        },
                                        onSplitMultiGarment = { editedParent, items, alsoKeep ->
                                            viewModel.splitMultiGarmentItems(editedParent, items, alsoKeep) {
                                                navController.popBackStack()
                                            }
                                        }
                                    )
                                }
                            }

                            composable(
                                route = DetailRoutes.COLLECTION_DETAIL,
                                arguments = listOf(navArgument("collectionId") { type = NavType.StringType })
                            ) { entry ->
                                val colId = entry.arguments?.getString("collectionId").orEmpty()
                                val col by viewModel.observeCollection(colId).collectAsStateWithLifecycle(initialValue = null)
                                val colRefs by viewModel.observeReferencesInCollection(colId)
                                    .collectAsStateWithLifecycle(initialValue = emptyList())

                                col?.let { collection ->
                                    CollectionDetailScreen(
                                        collection = collection,
                                        references = colRefs,
                                        onBack = { navController.popBackStack() },
                                        onUpdateCollection = viewModel::updateCollection,
                                        onDeleteCollection = {
                                            viewModel.deleteCollection(collection.id) {
                                                navController.popBackStack()
                                            }
                                        },
                                        onOpenReference = { id -> navController.navigate(DetailRoutes.referenceDetail(id)) },
                                        onRemoveReference = { refId -> viewModel.removeFromCollection(collection.id, refId) },
                                        onToggleFavorite = viewModel::toggleFavorite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isWideScreen) {
                Row(modifier = Modifier.fillMaxSize()) {
                    EditorialSidebar(
                        currentRoute = currentRoute,
                        inboxCount = inboxReferences.size,
                        onSelectSection = ::navigateToSection,
                        modifier = Modifier.width(248.dp).fillMaxHeight()
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        mainContent()
                    }
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = SidebarCharcoal,
                            drawerContentColor = SidebarOnSurface
                        ) {
                            EditorialSidebar(
                                currentRoute = currentRoute,
                                inboxCount = inboxReferences.size,
                                onSelectSection = { section ->
                                    scope.launch { drawerState.close() }
                                    navigateToSection(section)
                                },
                                modifier = Modifier.width(280.dp).fillMaxHeight()
                            )
                        }
                    }
                ) {
                    mainContent()
                }
            }
        }
    }
}

@Composable
private fun EditorialSidebar(
    currentRoute: String,
    inboxCount: Int,
    onSelectSection: (TopSection) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(SidebarCharcoal)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 20.dp, horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "THREADVAULT",
            style = MaterialTheme.typography.headlineMedium,
            color = SidebarOnSurface,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
        Text(
            text = "FASHION RESEARCH ARCHIVE",
            style = MaterialTheme.typography.labelSmall,
            color = SidebarMuted,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
        )
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Spacer(Modifier.height(10.dp))

        TopSection.entries.forEach { section ->
            val selected = currentRoute == section.route
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectSection(section) }
                    .testTag("sidebar_${section.route}"),
                color = if (selected) Color.White.copy(alpha = 0.12f) else Color.Transparent,
                shape = MaterialTheme.shapes.small
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) section.selectedIcon else section.unselectedIcon,
                            contentDescription = null,
                            tint = if (selected) SidebarOnSurface else SidebarMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = section.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) SidebarOnSurface else SidebarMuted
                        )
                    }
                    if (section == TopSection.SCREENSHOT_INBOX && inboxCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = inboxCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
