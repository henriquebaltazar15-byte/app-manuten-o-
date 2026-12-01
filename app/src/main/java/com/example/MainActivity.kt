package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.ReformaRepository
import com.example.model.Client
import com.example.ui.screens.*
import com.example.ui.theme.ReformaProTheme
import com.example.viewmodel.ReformaViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class MainNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    DASHBOARD("Painel", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    QUOTES("Orçamentos", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_quotes"),
    WORKS("Obras", Icons.Filled.Construction, Icons.Outlined.Construction, "nav_works"),
    FINANCE("Financeiro", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
    MORE("Cadastros", Icons.Filled.GridView, Icons.Outlined.GridView, "nav_more")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReformaProTheme {
                ReformaProRoot()
            }
        }
    }
}

@Composable
fun ReformaProRoot() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedReformaApp(
                currentUserId = user.uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedReformaApp(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: ReformaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ReformaViewModel(ReformaRepository(db), currentUserId)
            }
        }
    )

    val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by remember { mutableStateOf(MainNavTab.DASHBOARD) }
    var moreSection by remember { mutableStateOf(MoreSection.HUB) }
    var financeTab by remember { mutableStateOf(FinanceTab.RECEITAS) }

    // Pending deep-link / shortcut triggers
    var triggerNewClient by remember { mutableStateOf(false) }
    var triggerNewService by remember { mutableStateOf(false) }
    var triggerNewQuote by remember { mutableStateOf(false) }
    var initialClientForQuote by remember { mutableStateOf<Client?>(null) }
    var triggerNewPayment by remember { mutableStateOf(false) }
    var triggerNewExpense by remember { mutableStateOf(false) }
    var triggerNewAppointment by remember { mutableStateOf(false) }

    if (currentTab == MainNavTab.MORE && moreSection != MoreSection.HUB) {
        BackHandler {
            moreSection = MoreSection.HUB
        }
    } else if (currentTab != MainNavTab.DASHBOARD) {
        BackHandler {
            currentTab = MainNavTab.DASHBOARD
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        MainNavTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab == MainNavTab.MORE && currentTab == MainNavTab.MORE) {
                                        moreSection = MoreSection.HUB
                                    }
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tab.tag)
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
                if (useRail) {
                    NavigationRail(
                        windowInsets = WindowInsets.statusBars
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        MainNavTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab == MainNavTab.MORE && currentTab == MainNavTab.MORE) {
                                        moreSection = MoreSection.HUB
                                    }
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxSize()

                    when (val state = workspaceState) {
                        UiState.Loading -> {
                            Box(
                                modifier = contentModifier,
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = "Carregando dados do Reforma Pro...",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }

                        is UiState.Error -> {
                            Box(
                                modifier = contentModifier.padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "Erro ao sincronizar dados",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            signOutUser(credentialManager, scope)
                                        }
                                    ) {
                                        Text("Trocar conta Google")
                                    }
                                }
                            }
                        }

                        is UiState.Success -> {
                            val data = state.data
                            when (currentTab) {
                                MainNavTab.DASHBOARD -> DashboardScreen(
                                    data = data,
                                    onQuickNewClient = {
                                        triggerNewClient = true
                                        moreSection = MoreSection.CLIENTS
                                        currentTab = MainNavTab.MORE
                                    },
                                    onQuickNewQuote = {
                                        triggerNewQuote = true
                                        currentTab = MainNavTab.QUOTES
                                    },
                                    onQuickNewService = {
                                        triggerNewService = true
                                        moreSection = MoreSection.SERVICES
                                        currentTab = MainNavTab.MORE
                                    },
                                    onQuickRegisterPayment = {
                                        financeTab = FinanceTab.RECEITAS
                                        triggerNewPayment = true
                                        currentTab = MainNavTab.FINANCE
                                    },
                                    onQuickRegisterExpense = {
                                        financeTab = FinanceTab.DESPESAS
                                        triggerNewExpense = true
                                        currentTab = MainNavTab.FINANCE
                                    },
                                    onQuickScheduleVisit = {
                                        triggerNewAppointment = true
                                        moreSection = MoreSection.AGENDA
                                        currentTab = MainNavTab.MORE
                                    },
                                    onNavigateQuotes = { currentTab = MainNavTab.QUOTES },
                                    onNavigateWorks = { currentTab = MainNavTab.WORKS },
                                    onNavigateFinance = { currentTab = MainNavTab.FINANCE },
                                    onNavigateAgenda = {
                                        moreSection = MoreSection.AGENDA
                                        currentTab = MainNavTab.MORE
                                    },
                                    onOpenSettings = {
                                        moreSection = MoreSection.SETTINGS
                                        currentTab = MainNavTab.MORE
                                    },
                                    modifier = contentModifier
                                )

                                MainNavTab.QUOTES -> QuotesScreen(
                                    data = data,
                                    openNewQuoteInitially = triggerNewQuote,
                                    initialClientForQuote = initialClientForQuote,
                                    onConsumedInitialAction = {
                                        triggerNewQuote = false
                                        initialClientForQuote = null
                                    },
                                    onSaveQuote = viewModel::saveQuote,
                                    onDuplicateQuote = viewModel::duplicateQuote,
                                    onUseTemplate = viewModel::useTemplateForClient,
                                    onDeleteQuote = viewModel::deleteQuote,
                                    onConvertToWorkOrder = { quote ->
                                        viewModel.convertQuoteToWorkOrder(quote)
                                        currentTab = MainNavTab.WORKS
                                    },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    modifier = contentModifier
                                )

                                MainNavTab.WORKS -> WorkOrdersScreen(
                                    data = data,
                                    onSaveWorkOrder = viewModel::saveWorkOrder,
                                    onDeleteWorkOrder = viewModel::deleteWorkOrder,
                                    onToggleStage = viewModel::toggleWorkStage,
                                    onSavePhoto = viewModel::savePhoto,
                                    onDeletePhoto = viewModel::deletePhoto,
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    modifier = contentModifier
                                )

                                MainNavTab.FINANCE -> FinanceScreen(
                                    data = data,
                                    initialTab = financeTab,
                                    openNewPaymentInitially = triggerNewPayment,
                                    openNewExpenseInitially = triggerNewExpense,
                                    onConsumedInitialAction = {
                                        triggerNewPayment = false
                                        triggerNewExpense = false
                                    },
                                    onSavePayment = viewModel::savePayment,
                                    onDeletePayment = viewModel::deletePayment,
                                    onSaveReceivable = viewModel::saveReceivable,
                                    onRegisterReceivablePayment = viewModel::registerReceivablePayment,
                                    onDeleteReceivable = viewModel::deleteReceivable,
                                    onSaveExpense = viewModel::saveExpense,
                                    onDeleteExpense = viewModel::deleteExpense,
                                    modifier = contentModifier
                                )

                                MainNavTab.MORE -> MoreHubScreen(
                                    data = data,
                                    section = moreSection,
                                    openNewClientInitially = triggerNewClient,
                                    openNewServiceInitially = triggerNewService,
                                    openNewAppointmentInitially = triggerNewAppointment,
                                    onConsumedInitialAction = {
                                        triggerNewClient = false
                                        triggerNewService = false
                                        triggerNewAppointment = false
                                    },
                                    onSelectSection = { moreSection = it },
                                    onSaveClient = viewModel::saveClient,
                                    onDeleteClient = viewModel::deleteClient,
                                    onCreateQuoteForClient = { client ->
                                        initialClientForQuote = client
                                        currentTab = MainNavTab.QUOTES
                                    },
                                    onSaveService = viewModel::saveService,
                                    onDeleteService = viewModel::deleteService,
                                    onAddCategory = viewModel::saveCategory,
                                    onSaveAppointment = viewModel::saveAppointment,
                                    onDeleteAppointment = viewModel::deleteAppointment,
                                    onSaveCompanyProfile = viewModel::saveCompanyProfile,
                                    userEmail = userEmail,
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    },
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
