package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.AlwaysUsRepository
import com.example.data.CouplePhoto
import com.example.data.CoupleSpace
import com.example.data.LoveLetter
import com.example.data.UiState
import com.example.data.VisitedPlace
import com.example.ui.auth.CoupleSetupScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.AlbumScreen
import com.example.ui.screens.HomeCounterScreen
import com.example.ui.screens.LettersScreen
import com.example.ui.screens.MapPlacesScreen
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_ALBUM = "album"
const val ROUTE_LETTERS = "letters"
const val ROUTE_MAP = "map"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavDestinationItem(ROUTE_HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    NavDestinationItem(ROUTE_ALBUM, R.string.nav_album, Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    NavDestinationItem(ROUTE_LETTERS, R.string.nav_letters, Icons.Filled.Email, Icons.Outlined.Email),
    NavDestinationItem(ROUTE_MAP, R.string.nav_map, Icons.Filled.Map, Icons.Outlined.Map)
)

@Composable
fun AlwaysUsAuthenticatedRoot(
    currentUserId: String,
    currentUserDisplayName: String,
    currentUserEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AlwaysUsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AlwaysUsViewModel(
                    repository = AlwaysUsRepository(db),
                    currentUserId = currentUserId,
                    currentUserDisplayName = currentUserDisplayName,
                    currentUserEmail = currentUserEmail
                )
            }
        }
    )

    val coupleState by viewModel.coupleState.collectAsStateWithLifecycle()
    val photosState by viewModel.photosState.collectAsStateWithLifecycle()
    val lettersState by viewModel.lettersState.collectAsStateWithLifecycle()
    val placesState by viewModel.placesState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    when (val state = coupleState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Cargando AlwaysUs...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Hubo un problema al conectar",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(onClick = { signOut(credentialManager, scope) }) {
                        Text(stringResource(R.string.sign_out))
                    }
                }
            }
        }

        is UiState.Success -> {
            val couple = state.data
            if (couple == null) {
                CoupleSetupScreen(
                    defaultUserName = currentUserDisplayName,
                    isSubmitting = isSubmitting,
                    errorMessage = errorMessage,
                    onCreateCouple = { cName, p1, p2, startMs ->
                        viewModel.clearMessages()
                        viewModel.createCoupleSpace(cName, p1, p2, startMs)
                    },
                    onJoinCouple = { code, myName ->
                        viewModel.clearMessages()
                        viewModel.joinCoupleSpace(code, myName)
                    },
                    onSignOut = { signOut(credentialManager, scope) }
                )
            } else {
                val photos = (photosState as? UiState.Success<List<CouplePhoto>>)?.data.orEmpty()
                val letters = (lettersState as? UiState.Success<List<LoveLetter>>)?.data.orEmpty()
                val places = (placesState as? UiState.Success<List<VisitedPlace>>)?.data.orEmpty()

                AlwaysUsMainShell(
                    couple = couple,
                    photos = photos,
                    letters = letters,
                    places = places,
                    currentUserId = currentUserId,
                    isSubmitting = isSubmitting,
                    feedbackMessage = feedbackMessage,
                    errorMessage = errorMessage,
                    onClearMessages = viewModel::clearMessages,
                    onUpdateStartDate = { millis -> viewModel.updateStartDate(couple.id, millis) },
                    onUpdateCoupleDetails = { cName, p1, p2 ->
                        viewModel.updateCoupleDetails(couple.id, cName, p1, p2)
                    },
                    onAddPhoto = { uri, caption, loc, dateLabel, onDone ->
                        viewModel.addPhotoFromUri(context, couple, uri, caption, loc, dateLabel, onDone)
                    },
                    onTogglePhotoFavorite = viewModel::togglePhotoFavorite,
                    onDeletePhoto = viewModel::deletePhoto,
                    onAddLetter = { title, body, mood, openWhen, onDone ->
                        viewModel.addLetter(couple, title, body, mood, openWhen, onDone)
                    },
                    onOpenLetter = viewModel::markLetterOpened,
                    onToggleLetterFavorite = viewModel::toggleLetterFavorite,
                    onDeleteLetter = viewModel::deleteLetter,
                    onAddPlace = { name, city, note, dateLabel, cat, lat, lng, googlePlaceId, address, onDone ->
                        viewModel.addPlace(couple, name, city, note, dateLabel, cat, lat, lng, googlePlaceId, address, onDone)
                    },
                    onDeletePlace = viewModel::deletePlace,
                    onSignOut = { signOut(credentialManager, scope) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlwaysUsMainShell(
    couple: CoupleSpace,
    photos: List<CouplePhoto>,
    letters: List<LoveLetter>,
    places: List<VisitedPlace>,
    currentUserId: String,
    isSubmitting: Boolean,
    feedbackMessage: String?,
    errorMessage: String?,
    onClearMessages: () -> Unit,
    onUpdateStartDate: (Long) -> Unit,
    onUpdateCoupleDetails: (String, String, String) -> Unit,
    onAddPhoto: (android.net.Uri, String, String, String, () -> Unit) -> Unit,
    onTogglePhotoFavorite: (CouplePhoto) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onAddLetter: (String, String, com.example.data.LetterMood, String, () -> Unit) -> Unit,
    onOpenLetter: (LoveLetter) -> Unit,
    onToggleLetterFavorite: (LoveLetter) -> Unit,
    onDeleteLetter: (String) -> Unit,
    onAddPlace: (String, String, String, String, com.example.data.PlaceCategory, Double, Double, String, String, () -> Unit) -> Unit,
    onDeletePlace: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    val snackbarHostState = remember { SnackbarHostState() }
    val snackScope = rememberCoroutineScope()
    var showSettingsDialog by remember { mutableStateOf(false) }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val useNavRail = screenWidthDp >= 600

    LaunchedEffect(feedbackMessage, errorMessage) {
        val msg = errorMessage ?: feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearMessages()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = couple.coupleName.ifBlank { "Gabi & Jair" },
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("couple_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Ajustes de pareja"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!useNavRail) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets(0, 0, 0, 0)
                ) {
                    navItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = stringResource(item.labelRes)
                                )
                            },
                            label = { Text(stringResource(item.labelRes)) },
                            modifier = Modifier.testTag("nav_${item.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useNavRail) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    Spacer(modifier = Modifier.height(12.dp))
                    navItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = stringResource(item.labelRes)
                                )
                            },
                            label = { Text(stringResource(item.labelRes)) },
                            modifier = Modifier.testTag("rail_nav_${item.route}")
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = ROUTE_HOME,
                modifier = Modifier.weight(1f)
            ) {
                composable(ROUTE_HOME) {
                    HomeCounterScreen(
                        couple = couple,
                        photos = photos,
                        letters = letters,
                        places = places,
                        currentUserId = currentUserId,
                        onUpdateStartDate = onUpdateStartDate,
                        onNavigateToAlbum = { navigateToTab(ROUTE_ALBUM) },
                        onNavigateToLetters = { navigateToTab(ROUTE_LETTERS) },
                        onNavigateToMap = { navigateToTab(ROUTE_MAP) },
                        onCodeCopied = {
                            snackScope.launch {
                                snackbarHostState.showSnackbar("Código ${couple.inviteCode} copiado")
                            }
                        }
                    )
                }
                composable(ROUTE_ALBUM) {
                    AlbumScreen(
                        couple = couple,
                        photos = photos,
                        isSubmitting = isSubmitting,
                        onAddPhoto = onAddPhoto,
                        onToggleFavorite = onTogglePhotoFavorite,
                        onDeletePhoto = onDeletePhoto
                    )
                }
                composable(ROUTE_LETTERS) {
                    LettersScreen(
                        letters = letters,
                        currentUserId = currentUserId,
                        isSubmitting = isSubmitting,
                        onAddLetter = onAddLetter,
                        onOpenLetter = onOpenLetter,
                        onToggleFavorite = onToggleLetterFavorite,
                        onDeleteLetter = onDeleteLetter
                    )
                }
                composable(ROUTE_MAP) {
                    MapPlacesScreen(
                        places = places,
                        isSubmitting = isSubmitting,
                        onAddPlace = onAddPlace,
                        onDeletePlace = onDeletePlace
                    )
                }
            }
        }
    }

    if (showSettingsDialog) {
        CoupleSettingsDialog(
            couple = couple,
            onDismiss = { showSettingsDialog = false },
            onSave = { cName, p1, p2 ->
                onUpdateCoupleDetails(cName, p1, p2)
                showSettingsDialog = false
            },
            onSignOut = {
                showSettingsDialog = false
                onSignOut()
            }
        )
    }
}

@Composable
private fun CoupleSettingsDialog(
    couple: CoupleSpace,
    onDismiss: () -> Unit,
    onSave: (coupleName: String, p1: String, p2: String) -> Unit,
    onSignOut: () -> Unit
) {
    var coupleName by remember(couple.id) { mutableStateOf(couple.coupleName) }
    var partner1Name by remember(couple.id) { mutableStateOf(couple.partner1Name) }
    var partner2Name by remember(couple.id) { mutableStateOf(couple.partner2Name) }
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "Nuestro espacio",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Código para tu pareja",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = couple.inviteCode,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        FilledTonalButton(onClick = {
                            clipboard.setText(AnnotatedString(couple.inviteCode))
                            copied = true
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (copied) "Copiado" else "Copiar")
                        }
                    }
                }

                OutlinedTextField(
                    value = coupleName,
                    onValueChange = { if (it.length <= 60) coupleName = it },
                    label = { Text("Nombre del espacio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = partner1Name,
                    onValueChange = { if (it.length <= 40) partner1Name = it },
                    label = { Text("Nombre 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = partner2Name,
                    onValueChange = { if (it.length <= 40) partner2Name = it },
                    label = { Text("Nombre 2") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .testTag("settings_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cerrar sesión", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(coupleName, partner1Name, partner2Name) },
                enabled = coupleName.isNotBlank() && partner1Name.isNotBlank()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
