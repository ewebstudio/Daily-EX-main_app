package com.example.ui.screens

import android.app.Dialog
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.Expense
import com.example.data.CustomCategory
import com.example.ui.export.ReportExporter
import com.example.ui.translation.Translations
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MainAppScreen(viewModel: MainViewModel) {
    val expenses by viewModel.expenses.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    val selectedTheme by viewModel.selectedTheme.collectAsState()
    val monthlyBudget by viewModel.monthlyBudget.collectAsState()
    val isPinEnabled by viewModel.isPinEnabled.collectAsState()
    val pinCode by viewModel.pinCode.collectAsState()
    val isUserSignedIn by viewModel.isUserSignedIn.collectAsState()
    val userEmail by viewModel.userEmail.collectAsState()
    val lastSyncTime by viewModel.lastSyncTime.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()

    val context = LocalContext.current

    // Local authentication & screen state
    var isAppUnlocked by remember { mutableStateOf(!isPinEnabled) }
    var currentScreen by remember { mutableStateOf("dashboard") } // dashboard, reports, analytics, settings
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var expenseToEdit by remember { mutableStateOf<Expense?>(null) }

    // Synchronize lock state when isPinEnabled setting changes
    LaunchedEffect(isPinEnabled) {
        if (!isPinEnabled) {
            isAppUnlocked = true
        }
    }

    // Splash screen state
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1800)
        showSplash = false
    }

    // --- App security wall & splash ---
    if (showSplash) {
        AppSplashScreen(lang = selectedLanguage)
    } else if (isPinEnabled && !isAppUnlocked) {
        PinLockScreen(
            correctPin = pinCode,
            lang = selectedLanguage,
            onUnlocked = { isAppUnlocked = true }
        )
    } else if (!isUserSignedIn && currentScreen != "dashboard_offline") {
        // --- App login Wall (Google Sign-In simulation) ---
        GoogleLoginScreen(
            lang = selectedLanguage,
            onSignedIn = { email -> viewModel.signInUser(email) },
            onBrowseOffline = { currentScreen = "dashboard_offline" }
        )
    } else {
        // --- Core App Interface Scaffolding ---
        val effectiveScreen = if (currentScreen == "dashboard_offline") "dashboard" else currentScreen
        var selectedTab by remember { mutableStateOf(0) }

        Scaffold(
            topBar = {
                @OptIn(ExperimentalMaterial3Api::class)
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(com.example.ui.theme.ForestGreen, shape = RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = Translations.translate("app_name", selectedLanguage),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 20.sp
                                )
                                Text(
                                    text = if (isUserSignedIn) "GOOGLE SYNC ACTIVE" else "LOCAL ACCOUNT ACTIVE",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = com.example.ui.theme.ForestGreen,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    actions = {
                        if (isUserSignedIn) {
                            IconButton(
                                onClick = { viewModel.backupAndSyncGoogleSheets() },
                                modifier = Modifier.testTag("action_sync")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Sync Now",
                                    tint = if (isSyncing) com.example.ui.theme.ForestGreen.copy(alpha = 0.5f) else com.example.ui.theme.ForestGreen
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    val items = listOf("dashboard", "reports", "analytics", "settings")
                    val labels = listOf("Today", "reports", "analytics", "settings_m") // standard key maps
                    val icons = listOf(Icons.Default.Home, Icons.Default.Assessment, Icons.Default.PieChart, Icons.Default.Settings)

                    items.forEachIndexed { index, screenKey ->
                        val isSelected = selectedTab == index
                        val labelKey = when (screenKey) {
                            "dashboard" -> "history"
                            "reports" -> "reports"
                            "analytics" -> "analytics"
                            else -> "settings"
                        }
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                selectedTab = index
                                currentScreen = if (currentScreen == "dashboard_offline") "dashboard_offline" else screenKey
                            },
                            icon = { Icon(imageVector = icons[index], contentDescription = null) },
                            label = { Text(text = Translations.translate(labelKey, selectedLanguage), fontSize = 11.sp) }
                        )
                    }
                }
            },
            floatingActionButton = {
                if (effectiveScreen == "dashboard") {
                    FloatingActionButton(
                        onClick = {
                            expenseToEdit = null
                            showAddExpenseDialog = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = CircleShape,
                        modifier = Modifier.testTag("add_expense_fab")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add Expense")
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when (effectiveScreen) {
                    "dashboard" -> {
                        DashboardScreen(
                            viewModel = viewModel,
                            expenses = expenses,
                            lang = selectedLanguage,
                            onEditExpense = { expense ->
                                expenseToEdit = expense
                                showAddExpenseDialog = true
                            }
                        )
                    }
                    "reports" -> {
                        ReportsScreen(
                            expenses = expenses,
                            lang = selectedLanguage,
                            context = context
                        )
                    }
                    "analytics" -> {
                        AnalyticsScreen(
                            expenses = expenses,
                            lang = selectedLanguage
                        )
                    }
                    "settings" -> {
                        SettingsScreen(
                            viewModel = viewModel,
                            lang = selectedLanguage,
                            userEmail = userEmail,
                            isUserSignedIn = isUserSignedIn,
                            lastSyncTime = lastSyncTime,
                            onGoBackOffline = {
                                currentScreen = "dashboard_offline"
                            }
                        )
                    }
                }

                // Add / Edit Dialog
                if (showAddExpenseDialog) {
                    AddEditExpenseDialog(
                        expense = expenseToEdit,
                        categories = categories,
                        lang = selectedLanguage,
                        onDismiss = { showAddExpenseDialog = false },
                        onSave = { date, time, cat, desc, paid, amt, method, notes ->
                            if (expenseToEdit == null) {
                                viewModel.addExpense(date, time, cat, desc, paid, amt, method, notes)
                            } else {
                                viewModel.updateExpense(expenseToEdit!!.id, date, time, cat, desc, paid, amt, method, notes)
                            }
                            showAddExpenseDialog = false
                        },
                        onAddCategory = { newCat -> viewModel.addCustomCategory(newCat) }
                    )
                }
            }
        }
    }
}

// --- App PIN Lock Screen Component ---
@Composable
fun PinLockScreen(
    correctPin: String,
    lang: String,
    onUnlocked: () -> Unit
) {
    var pinValue by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface)))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "Secure Lock",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = Translations.translate("secure_pin", lang),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Enter your 4-digit PIN to access account details safely.",
            fontSize = 13.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))

        // Visual code indicators
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            repeat(4) { idx ->
                val filled = idx < pinValue.length
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) MaterialTheme.colorScheme.primary else Color.LightGray)
                )
            }
        }

        if (loginError) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Incorrect PIN code. Try again.",
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Grid of pin buttons
        val keysList = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "Fingerprint", "0", "Back")
        Column(
            modifier = Modifier.fillMaxWidth(0.8f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val context = LocalContext.current
            for (rowIdx in 0..3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (colIdx in 0..2) {
                        val key = keysList[rowIdx * 3 + colIdx]
                        if (key == "Fingerprint") {
                            IconButton(
                                onClick = {
                                    // Simulated high fidelity Fingerprint Auth Success
                                    Toast.makeText(context, "Biometric authentication verified!", Toast.LENGTH_SHORT).show()
                                    onUnlocked()
                                },
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "Simulate Fingerprint",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        } else if (key == "Back") {
                            IconButton(
                                onClick = {
                                    if (pinValue.isNotEmpty()) {
                                        pinValue = pinValue.dropLast(1)
                                        loginError = false
                                    }
                                },
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.LightGray.copy(alpha = 0.2f))
                            ) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Delete")
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (pinValue.length < 4) {
                                        pinValue += key
                                        loginError = false
                                        if (pinValue.length == 4) {
                                            if (pinValue == correctPin) {
                                                onUnlocked()
                                            } else {
                                                pinValue = ""
                                                loginError = true
                                            }
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(60.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                elevation = ButtonDefaults.buttonElevation(2.dp)
                            ) {
                                Text(text = key, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
        Text(
            text = "Developed by Kiran Sabale (E Web Studio)",
            fontSize = 11.sp,
            color = Color.LightGray
        )
    }
}

// --- Google Login Simulation Screen ---
@Composable
fun GoogleLoginScreen(
    lang: String,
    onSignedIn: (email: String) -> Unit,
    onBrowseOffline: () -> Unit
) {
    var emailInput by remember { mutableStateOf("") }
    var showSelfSignIn by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(16.dp),
            modifier = Modifier.fillMaxWidth(0.95f)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = "Wallet",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = Translations.translate("app_name", lang),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "A secure cloud backup expense ledger in your drive.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (!showSelfSignIn) {
                    Button(
                        onClick = { showSelfSignIn = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("google_login_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4285F4),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = Translations.translate("login_google", lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Select Google Account (Email)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (emailInput.contains("@")) {
                                onSignedIn(emailInput)
                            } else {
                                onSignedIn("testuser@gmail.com")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Connect Account", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(
                    onClick = { onBrowseOffline() },
                    modifier = Modifier.testTag("guest_mode_btn")
                ) {
                    Text(
                        text = Translations.translate("guest_mode", lang),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))

                Divider(color = Color.LightGray.copy(alpha = 0.5f))

                Spacer(modifier = Modifier.height(12.dp))

                DeveloperCreditBanner(lang = lang, modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}

// --- Home Dashboard Component ---
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    expenses: List<Expense>,
    lang: String,
    onEditExpense: (Expense) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterCategory by remember { mutableStateOf("All") }
    var selectedFilterMethod by remember { mutableStateOf("All") }

    // Aggregate values
    val todayTotal = viewModel.getTodayTotal(expenses)
    val weeklyTotal = viewModel.getWeeklyTotal(expenses)
    val monthlyTotal = viewModel.getMonthlyTotal(expenses)
    val yearlyTotal = viewModel.getYearlyTotal(expenses)
    val totalExpenseSum = expenses.sumOf { it.amount }
    val totalRecordsCount = expenses.size

    val monthlyBudgetSetting by viewModel.monthlyBudget.collectAsState()
    val isBudgetExceeded = monthlyTotal > monthlyBudgetSetting

    // Filter list
    val filteredExpenses = expenses.filter {
        val matchesSearch = it.description.contains(searchQuery, ignoreCase = true) ||
                it.paidTo.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true)
        val matchesCategory = selectedFilterCategory == "All" || it.category == selectedFilterCategory
        val matchesMethod = selectedFilterMethod == "All" || it.paymentMethod == selectedFilterMethod
        matchesSearch && matchesCategory && matchesMethod
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Stat Cards Scrollable Row ---
        item {
            Column {
                Text(
                    text = Translations.translate("budget_status", lang).uppercase(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = com.example.ui.theme.SoftGray,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Budget tracking meter card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isBudgetExceeded) MaterialTheme.colorScheme.error else com.example.ui.theme.ForestGreen,
                        contentColor = if (isBudgetExceeded) MaterialTheme.colorScheme.onError else Color.White
                    ),
                    elevation = CardDefaults.cardElevation(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "MONTHLY SPENDING STATUS",
                                    color = if (isBudgetExceeded) MaterialTheme.colorScheme.onError.copy(alpha = 0.8f) else Color(0xFFE1EAD3),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "₹${monthlyTotal.toInt()}.00",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (isBudgetExceeded) MaterialTheme.colorScheme.onError else Color.White,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            
                            val currentMonth = SimpleDateFormat("MMMM", Locale.getDefault()).format(Date()).uppercase()
                            Box(
                                modifier = Modifier
                                    .background(Color.White.copy(alpha = 0.15f), shape = RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = currentMonth,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Spent: ₹${monthlyTotal.toInt()}",
                                fontSize = 12.sp,
                                color = if (isBudgetExceeded) MaterialTheme.colorScheme.onError.copy(alpha = 0.9f) else Color(0xFFE1EAD3),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Limit: ₹${monthlyBudgetSetting.toInt()}",
                                fontSize = 12.sp,
                                color = if (isBudgetExceeded) MaterialTheme.colorScheme.onError.copy(alpha = 0.9f) else Color(0xFFE1EAD3),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val percentage = if (monthlyBudgetSetting > 0) (monthlyTotal / monthlyBudgetSetting).toFloat() else 0f
                        LinearProgressIndicator(
                            progress = { percentage.coerceAtMost(1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = if (isBudgetExceeded) MaterialTheme.colorScheme.onError else Color(0xFFE1EAD3),
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )

                        if (isBudgetExceeded) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Alert",
                                    tint = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = Translations.translate("budget_alert_text", lang),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onError
                                )
                            }
                        }
                    }
                }
            }
        }

        // Horizontal Grid of spending cards
        item {
            Column {
                Text(
                    text = "FINANCIAL OVERVIEW",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = com.example.ui.theme.SoftGray,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OverviewStatCard(
                        title = Translations.translate("today", lang),
                        value = "₹${todayTotal.toInt()}",
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    OverviewStatCard(
                        title = Translations.translate("weekly", lang),
                        value = "₹${weeklyTotal.toInt()}",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OverviewStatCard(
                        title = Translations.translate("monthly", lang),
                        value = "₹${monthlyTotal.toInt()}",
                        color = Color(0xFF1B5E20),
                        modifier = Modifier.weight(1f)
                    )
                    OverviewStatCard(
                        title = Translations.translate("yearly", lang),
                        value = "₹${yearlyTotal.toInt()}",
                        color = com.example.ui.theme.AccentAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OverviewStatCard(
                        title = Translations.translate("total", lang),
                        value = "₹${totalExpenseSum.toInt()}",
                        color = Color.DarkGray,
                        modifier = Modifier.weight(1.3f)
                    )
                    OverviewStatCard(
                        title = Translations.translate("records", lang),
                        value = "$totalRecordsCount",
                        color = Color(0xFF455A64),
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
        }

        // --- Filter section ---
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(Translations.translate("search_placeholder", lang)) },
                        leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Category filtering dropdown simulate
                        var openCatMenu by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { openCatMenu = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Cat: $selectedFilterCategory",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            DropdownMenu(expanded = openCatMenu, onDismissRequest = { openCatMenu = false }) {
                                listOf("All", "Food", "Travel", "Fuel", "Shopping", "Medical", "Rent", "Electricity", "Mobile Recharge", "Internet", "Education", "Entertainment", "Personal", "Other").forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat) },
                                        onClick = {
                                            selectedFilterCategory = cat
                                            openCatMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        // Payment method dropdown simulate
                        var openMethodMenu by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { openMethodMenu = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Pay: $selectedFilterMethod",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            DropdownMenu(expanded = openMethodMenu, onDismissRequest = { openMethodMenu = false }) {
                                listOf("All", "UPI", "Cash", "Credit Card", "Debit Card", "Net Banking").forEach { pay ->
                                    DropdownMenuItem(
                                        text = { Text(pay) },
                                        onClick = {
                                            selectedFilterMethod = pay
                                            openMethodMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- History List Title ---
        item {
            Text(
                text = Translations.translate("history", lang).uppercase(),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = com.example.ui.theme.SoftGray,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (filteredExpenses.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Translations.translate("no_expenses", lang),
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            items(filteredExpenses) { expense ->
                ExpenseRowItem(
                    expense = expense,
                    lang = lang,
                    onEdit = { onEditExpense(expense) },
                    onDelete = { viewModel.deleteExpense(expense.id) }
                )
            }
        }

        // --- Persistent Developer Acknowledgement Footer ---
        item {
            DeveloperCreditBanner(lang = lang, modifier = Modifier.padding(vertical = 16.dp))
        }
    }
}

@Composable
fun OverviewStatCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFF0F4EF)),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFF8FBF8)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title.uppercase(),
                fontSize = 10.sp,
                color = com.example.ui.theme.SoftGray,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 18.sp,
                color = if (color == Color.DarkGray) com.example.ui.theme.ForestGreen else color,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun ExpenseRowItem(
    expense: Expense,
    lang: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expandedMenu by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Color(0xFFF0F4EF)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() },
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Category Tag Box Indicator (Square aspect with rounded corners matching mockup)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(com.example.ui.theme.AccentGreenIconBg),
                    contentAlignment = Alignment.Center
                ) {
                    val initial = if (expense.category.isNotEmpty()) expense.category[0].toString().uppercase() else "E"
                    Text(
                        text = initial,
                        color = com.example.ui.theme.ForestGreen,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    val mainTitle = if (expense.description.isNotBlank()) expense.description else expense.category
                    val subTitle = "${expense.category} • ${expense.paymentMethod}"

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = mainTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (expense.synced) {
                            Icon(
                                imageVector = Icons.Default.CloudQueue,
                                contentDescription = "Synced",
                                modifier = Modifier.size(13.dp),
                                tint = com.example.ui.theme.ForestGreen
                            )
                        }
                    }

                    Text(
                        text = subTitle,
                        fontSize = 11.sp,
                        color = com.example.ui.theme.SoftGray,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${expense.date} • ${expense.time}",
                            fontSize = 10.sp,
                            color = com.example.ui.theme.SoftGray.copy(alpha = 0.8f)
                        )
                        if (expense.paidTo.isNotBlank()) {
                            Text(
                                text = "• To: ${expense.paidTo}",
                                fontSize = 10.sp,
                                color = com.example.ui.theme.SoftGray.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "-₹${expense.amount.toInt()}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = com.example.ui.theme.AccentRed
                )

                // Quick delete option menu
                Box {
                    IconButton(onClick = { expandedMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More",
                            tint = com.example.ui.theme.SoftGray
                        )
                    }
                    DropdownMenu(expanded = expandedMenu, onDismissRequest = { expandedMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                expandedMenu = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = Color.Red) },
                            onClick = {
                                expandedMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

// --- Add & Edit Expense Overlay Form Component ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditExpenseDialog(
    expense: Expense?,
    categories: List<CustomCategory>,
    lang: String,
    onDismiss: () -> Unit,
    onSave: (date: String, time: String, category: String, description: String, paidTo: String, amount: Double, paymentMethod: String, notes: String) -> Unit,
    onAddCategory: (String) -> Unit
) {
    var amount by remember { mutableStateOf(expense?.amount?.toString() ?: "") }
    var category by remember { mutableStateOf(expense?.category ?: "Food") }
    var description by remember { mutableStateOf(expense?.description ?: "") }
    var paidTo by remember { mutableStateOf(expense?.paidTo ?: "") }
    val todayDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val currentTime = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    var date by remember { mutableStateOf(expense?.date ?: todayDate) }
    var time by remember { mutableStateOf(expense?.time ?: currentTime) }
    var paymentMethod by remember { mutableStateOf(expense?.paymentMethod ?: "UPI") }
    var notes by remember { mutableStateOf(expense?.notes ?: "") }

    var categoryDropdownOpen by remember { mutableStateOf(false) }
    var methodDropdownOpen by remember { mutableStateOf(false) }
    var showCustomCategoryCreator by remember { mutableStateOf(false) }
    var newCustomCategoryName by remember { mutableStateOf("") }

    val context = LocalContext.current
    val calendar = Calendar.getInstance()

    // Parse existing date or default to now
    val dateParts = date.split("-")
    val initialYear = if (dateParts.size == 3) dateParts[0].toIntOrNull() ?: calendar.get(Calendar.YEAR) else calendar.get(Calendar.YEAR)
    val initialMonth = if (dateParts.size == 3) (dateParts[1].toIntOrNull() ?: (calendar.get(Calendar.MONTH) + 1)) - 1 else calendar.get(Calendar.MONTH)
    val initialDay = if (dateParts.size == 3) dateParts[2].toIntOrNull() ?: calendar.get(Calendar.DAY_OF_MONTH) else calendar.get(Calendar.DAY_OF_MONTH)

    val datePickerDialog = remember(date) {
        android.app.DatePickerDialog(
            context,
            { _, pYear, pMonth, pDayOfMonth ->
                val formattedMonth = String.format("%02d", pMonth + 1)
                val formattedDay = String.format("%02d", pDayOfMonth)
                date = "$pYear-$formattedMonth-$formattedDay"
            },
            initialYear,
            initialMonth,
            initialDay
        )
    }

    // Parse existing time or default to now
    val timeParts = time.split(":")
    val initialHour = if (timeParts.size == 2) timeParts[0].toIntOrNull() ?: calendar.get(Calendar.HOUR_OF_DAY) else calendar.get(Calendar.HOUR_OF_DAY)
    val initialMinute = if (timeParts.size == 2) timeParts[1].toIntOrNull() ?: calendar.get(Calendar.MINUTE) else calendar.get(Calendar.MINUTE)

    val timePickerDialog = remember(time) {
        android.app.TimePickerDialog(
            context,
            { _, pHourOfDay, pMinute ->
                val formattedHour = String.format("%02d", pHourOfDay)
                val formattedMinute = String.format("%02d", pMinute)
                time = "$formattedHour:$formattedMinute"
            },
            initialHour,
            initialMinute,
            true
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (expense == null) Translations.translate("add_expense", lang) else Translations.translate("edit_expense", lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                // Amount
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(Translations.translate("amount", lang)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("amount_field")
                )

                // Category Selection & Trigger Dialog Creator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { },
                            readOnly = true,
                            label = { Text(Translations.translate("category", lang)) },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { categoryDropdownOpen = true }) {
                                    Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            }
                        )
                        DropdownMenu(
                            expanded = categoryDropdownOpen,
                            onDismissRequest = { categoryDropdownOpen = false }
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        category = cat.name
                                        categoryDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { showCustomCategoryCreator = true },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f), CircleShape)
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add custom category",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(Translations.translate("description", lang)) },
                    modifier = Modifier.fillMaxWidth()
                )

                // Paid To
                OutlinedTextField(
                    value = paidTo,
                    onValueChange = { paidTo = it },
                    label = { Text(Translations.translate("paid_to", lang)) },
                    modifier = Modifier.fillMaxWidth()
                )

                // Date & Time (Auto-detected & Editable with interactive native pickers)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text(Translations.translate("date", lang) + " (YYYY-MM-DD)") },
                        modifier = Modifier.weight(1.1f),
                        trailingIcon = {
                            IconButton(onClick = { datePickerDialog.show() }) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = "Pick Date",
                                    tint = com.example.ui.theme.ForestGreen
                                )
                            }
                        }
                    )
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        label = { Text(Translations.translate("time", lang) + " (HH:MM)") },
                        modifier = Modifier.weight(0.9f),
                        trailingIcon = {
                            IconButton(onClick = { timePickerDialog.show() }) {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = "Pick Time",
                                    tint = com.example.ui.theme.ForestGreen
                                )
                            }
                        }
                    )
                }

                // Payment Method Dropdown Selection
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = paymentMethod,
                        onValueChange = { },
                        readOnly = true,
                        label = { Text(Translations.translate("payment_method", lang)) },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = { methodDropdownOpen = true }) {
                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }
                    )
                    DropdownMenu(
                        expanded = methodDropdownOpen,
                        onDismissRequest = { methodDropdownOpen = false }
                    ) {
                        listOf("UPI", "Cash", "Credit Card", "Debit Card", "Net Banking").forEach { pm ->
                            DropdownMenuItem(
                                text = { Text(pm) },
                                onClick = {
                                    paymentMethod = pm
                                    methodDropdownOpen = false
                                }
                            )
                        }
                    }
                }

                // Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(Translations.translate("notes", lang)) },
                    modifier = Modifier.fillMaxWidth()
                )

                // Confirmation / Save Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = Translations.translate("cancel", lang)
                        )
                    }
                    Button(
                        onClick = {
                            val amt = amount.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0) {
                                onSave(date, time, category, description, paidTo, amt, paymentMethod, notes)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("save_expense_btn")
                    ) {
                        Text(
                            text = Translations.translate("save", lang),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // --- Custom Category Prompt Sheet Modal ---
        if (showCustomCategoryCreator) {
            Dialog(onDismissRequest = { showCustomCategoryCreator = false }) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = Translations.translate("custom_category_add", lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        OutlinedTextField(
                            value = newCustomCategoryName,
                            onValueChange = { newCustomCategoryName = it },
                            placeholder = { Text(Translations.translate("custom_category_field", lang)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { showCustomCategoryCreator = false }) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    if (newCustomCategoryName.isNotBlank()) {
                                        onAddCategory(newCustomCategoryName)
                                        category = newCustomCategoryName
                                        newCustomCategoryName = ""
                                        showCustomCategoryCreator = false
                                    }
                                }
                            ) {
                                Text(Translations.translate("custom_category_add_btn", lang))
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- Reports & Export Components Drawer ---
@Composable
fun ReportsScreen(
    expenses: List<Expense>,
    lang: String,
    context: Context
) {
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var selectedReportType by remember { mutableStateOf("all") } // all, daily, monthly, yearly, category

    // Apply filtration to get target report items
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val reportExpenses = expenses.filter { exp ->
        when (selectedReportType) {
            "daily" -> {
                val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                exp.date == todayStr
            }
            "monthly" -> {
                val currentMonthStr = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
                exp.date.startsWith(currentMonthStr)
            }
            "yearly" -> {
                val currentYearStr = SimpleDateFormat("yyyy", Locale.getDefault()).format(Date())
                exp.date.startsWith(currentYearStr)
            }
            "custom" -> {
                if (startDate.isNotBlank() && endDate.isNotBlank()) {
                    try {
                        val dExp = sdf.parse(exp.date)
                        val dStart = sdf.parse(startDate)
                        val dEnd = sdf.parse(endDate)
                        dExp != null && dStart != null && dEnd != null && !dExp.before(dStart) && !dExp.after(dEnd)
                    } catch (e: Exception) {
                        true
                    }
                } else {
                    true
                }
            }
            else -> true
        }
    }

    val finalSum = reportExpenses.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = Translations.translate("reports", lang),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(text = "Choose Report Parameters:", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                // Grid of options
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RadioButtonWithLabel(
                            selected = selectedReportType == "all",
                            onClick = { selectedReportType = "all" },
                            label = "All Transactions",
                            modifier = Modifier.weight(1f)
                        )
                        RadioButtonWithLabel(
                            selected = selectedReportType == "daily",
                            onClick = { selectedReportType = "daily" },
                            label = Translations.translate("today_only", lang),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RadioButtonWithLabel(
                            selected = selectedReportType == "monthly",
                            onClick = { selectedReportType = "monthly" },
                            label = Translations.translate("this_month", lang),
                            modifier = Modifier.weight(1f)
                        )
                        RadioButtonWithLabel(
                            selected = selectedReportType == "yearly",
                            onClick = { selectedReportType = "yearly" },
                            label = Translations.translate("this_year", lang),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RadioButtonWithLabel(
                            selected = selectedReportType == "custom",
                            onClick = { selectedReportType = "custom" },
                            label = Translations.translate("date_range", lang),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (selectedReportType == "custom") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            label = { Text(Translations.translate("start_date", lang) + " (YYYY-MM-DD)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endDate,
                            onValueChange = { endDate = it },
                            label = { Text(Translations.translate("end_date", lang) + " (YYYY-MM-DD)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Summary Card display
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Summary results:", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Transactions Filtered:", fontWeight = FontWeight.Bold)
                    Text(text = "${reportExpenses.size}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Total Spend Amount:", fontWeight = FontWeight.Bold)
                    Text(text = "₹${String.format("%.2f", finalSum)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Download actionable buttons
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val reportTitle = when (selectedReportType) {
                        "daily" -> "Daily Expense Report"
                        "monthly" -> "Monthly Expense Report"
                        "yearly" -> "Yearly Expense Report"
                        "custom" -> "Report ($startDate to $endDate)"
                        else -> "All Expenses Report"
                    }
                    val file = ReportExporter.exportToPdf(context, reportExpenses, reportTitle)
                    if (file != null) {
                        Toast.makeText(context, "PDF Report successfully generated in Cache folder!", Toast.LENGTH_LONG).show()
                        ReportExporter.shareFile(context, file, "application/pdf")
                    } else {
                        Toast.makeText(context, "Failed to compile PDF document", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("download_pdf_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null)
                    Text(text = Translations.translate("export_pdf", lang), fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = {
                    val file = ReportExporter.exportToExcel(context, reportExpenses)
                    if (file != null) {
                        Toast.makeText(context, "Excel CSV exported successfully!", Toast.LENGTH_LONG).show()
                        ReportExporter.shareFile(context, file, "text/csv")
                    } else {
                        Toast.makeText(context, "Failed to format CSV data.", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("download_excel_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.GridOn, contentDescription = null)
                    Text(text = Translations.translate("export_excel", lang), fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        DeveloperCreditBanner(lang = lang)
    }
}

@Composable
fun RadioButtonWithLabel(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text = label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// --- Custom Composable Analytics Charts (Pure Canvas Drawings) ---
@Composable
fun AnalyticsScreen(
    expenses: List<Expense>,
    lang: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = Translations.translate("analytics", lang),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.primary
        )

        if (expenses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Add expense records to populate interactive charts.", color = Color.Gray, textAlign = TextAlign.Center)
            }
            return
        }

        // Chart 1: Category Pie Chart
        Text(text = "Category Wise Distribution (Pie Chart)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                CategoryPieChart(expenses = expenses)
            }
        }

        // Chart 2: Monthly Expenses Trend (Bar Chart)
        Text(text = "Monthly Expense (Bar Chart)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                MonthlyBarChart(expenses = expenses)
            }
        }

        // Chart 3: Daily Expense Trend (Line Chart)
        Text(text = "Expense Trend (Line Chart)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                DailyLineChart(expenses = expenses)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        DeveloperCreditBanner(lang = lang)
    }
}

@Composable
fun CategoryPieChart(expenses: List<Expense>) {
    // Group expenses by category
    val groupData = expenses.groupBy { it.category }
        .mapValues { (_, list) -> list.sumOf { it.amount } }

    val totalSum = groupData.values.sum()
    if (totalSum <= 0.0) return

    val sliceColors = listOf(
        Color(0xFF2E7D32), Color(0xFF4CAF50), Color(0xFF81C784),
        Color(0xFFFFB300), Color(0xFFFF8F00), Color(0xFFD32F2F),
        Color(0xFF00838F), Color(0xFF1565C0), Color(0xFF4527A0),
        Color(0xFFAD1457), Color(0xFFEF6C00), Color(0xFF283593)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Draw the Arc Pie
        Canvas(
            modifier = Modifier
                .size(130.dp)
                .weight(1f)
        ) {
            var currentAngle = 0f
            groupData.values.forEachIndexed { i, amount ->
                val sweep = ((amount / totalSum) * 360f).toFloat()
                val color = sliceColors[i % sliceColors.size]
                drawArc(
                    color = color,
                    startAngle = currentAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    size = Size(size.width, size.height)
                )
                currentAngle += sweep
            }
        }

        // Ledger Side legends
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            groupData.entries.forEachIndexed { i, entry ->
                val color = sliceColors[i % sliceColors.size]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Text(
                        text = "${entry.key}: ₹${entry.value.toInt()} (${((entry.value/totalSum)*100).toInt()}%)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.W600,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyBarChart(expenses: List<Expense>) {
    // Compute spending per month
    // Month formats from date: YYYY-MM-DD
    val monthlyTotals = mutableMapOf<String, Double>()
    expenses.forEach { exp ->
        val parts = exp.date.split("-")
        if (parts.size >= 2) {
            val monthKey = parts[1] // "01" to "12"
            val readableMonth = when (monthKey) {
                "01" -> "Jan"
                "02" -> "Feb"
                "03" -> "Mar"
                "04" -> "Apr"
                "05" -> "May"
                "06" -> "Jun"
                "07" -> "Jul"
                "08" -> "Aug"
                "09" -> "Sep"
                "10" -> "Oct"
                "11" -> "Nov"
                "12" -> "Dec"
                else -> "M"
            }
            monthlyTotals[readableMonth] = (monthlyTotals[readableMonth] ?: 0.0) + exp.amount
        }
    }

    val maxAmount = (monthlyTotals.values.maxOrNull() ?: 1.0)
    val monthOrder = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val displayMonths = monthOrder.filter { monthlyTotals.containsKey(it) || expenses.size < 5 } // show at least populated ones

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier
            .fillMaxWidth()
            .weight(1f)) {
            val barWidth = 32.dp.toPx()
            val spacing = (size.width - (barWidth * displayMonths.size)) / (displayMonths.size + 1)
            val canvasHeight = size.height

            displayMonths.forEachIndexed { i, month ->
                val amt = monthlyTotals[month] ?: 0.0
                val heightPercent = (amt / maxAmount).toFloat()
                val barHeight = canvasHeight * heightPercent * 0.82f

                val x = spacing + (i * (barWidth + spacing))
                val y = canvasHeight - barHeight

                // Draw solid bar with neat rounded tops
                drawRect(
                    color = Color(0xFF2E7D32),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight)
                )

                // Add small top accent
                drawRect(
                    color = Color(0xFF81C784),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, 4.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            displayMonths.forEach { month ->
                val amt = monthlyTotals[month] ?: 0.0
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = month, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(text = "₹${amt.toInt()}", fontSize = 8.sp, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun DailyLineChart(expenses: List<Expense>) {
    // Day trends: take last 7 distinct active days to draw line graph
    val dailySums = expenses.groupBy { it.date }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
        .toList()
        .sortedBy { it.first }
        .takeLast(7)

    if (dailySums.size < 2) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Insufficent daily records to draw bezier line graph.", fontSize = 11.sp, color = Color.Gray)
        }
        return
    }

    val maxAmount = dailySums.maxOf { it.second }
    val minAmount = dailySums.minOf { it.second }
    val range = if (maxAmount - minAmount > 0) maxAmount - minAmount else 1.0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            val stepX = size.width / (dailySums.size - 1)
            val graphHeight = size.height
            val points = dailySums.mapIndexed { idx, pair ->
                val heightPercent = ((pair.second - minAmount) / range).toFloat()
                val y = graphHeight - (heightPercent * (graphHeight * 0.75f)) - (graphHeight * 0.1f)
                Offset(idx * stepX, y)
            }

            // Draw line curve path
            val path = Path().apply {
                if (points.isNotEmpty()) {
                    moveTo(points[0].x, points[0].y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }
            }

            drawPath(
                path = path,
                color = Color(0xFF4CAF50),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Draw circular vertices bubbles
            points.forEach { point ->
                drawCircle(
                    color = Color(0xFF2E7D32),
                    radius = 5.dp.toPx(),
                    center = point
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.dp.toPx(),
                    center = point
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dailySums.forEach { (date, sum) ->
                val dayLabel = date.split("-").lastOrNull() ?: date
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "d-$dayLabel", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(text = "₹${sum.toInt()}", fontSize = 8.sp, color = Color.Gray)
                }
            }
        }
    }
}

// --- App Settings Drawer Screens Component ---
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    lang: String,
    userEmail: String,
    isUserSignedIn: Boolean,
    lastSyncTime: String,
    onGoBackOffline: () -> Unit
) {
    val syncLogs by viewModel.syncLogs.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val monthlyBudgetSetting by viewModel.monthlyBudget.collectAsState()
    val isPinEnabled by viewModel.isPinEnabled.collectAsState()
    val pinCode by viewModel.pinCode.collectAsState()

    var showBudgetUpdater by remember { mutableStateOf(false) }
    var budgetValueField by remember { mutableStateOf(monthlyBudgetSetting.toInt().toString()) }

    var showPinUpdater by remember { mutableStateOf(false) }
    var pinValueField by remember { mutableStateOf(pinCode) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = Translations.translate("settings", lang),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.primary
        )

        // Account management segment card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(text = "Google Sync Account Profile", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (isUserSignedIn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = Translations.translate("google_signed_in", lang), fontSize = 11.sp, color = Color.Gray)
                            Text(text = userEmail, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Button(
                            onClick = { viewModel.logoutUser() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray.copy(alpha = 0.4f), contentColor = Color.Black),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(text = Translations.translate("logout", lang), fontSize = 12.sp)
                        }
                    }

                    Divider()

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Spreadsheet Target: Daily Expense Tracker\nLast Successful Sync: $lastSyncTime",
                        fontSize = 11.sp,
                        color = Color.DarkGray
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { viewModel.backupAndSyncGoogleSheets() },
                        modifier = Modifier.fillMaxWidth().testTag("backup_sync_settings_btn"),
                        enabled = !isSyncing
                    ) {
                        Text(text = if (isSyncing) "Syncing..." else Translations.translate("sync_now", lang))
                    }

                    // Shell Console Logger output inside sheet settings
                    if (syncLogs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black)
                                .verticalScroll(rememberScrollState())
                                .padding(8.dp)
                        ) {
                            Column {
                                syncLogs.forEach { logLine ->
                                    Text(
                                        text = logLine,
                                        color = Color.Green,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Sign in to activate quarterly partition cloud backups on Google Sheets automatically.",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Button(
                        onClick = { onGoBackOffline() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null)
                            Text(text = Translations.translate("login_google", lang))
                        }
                    }
                }
            }
        }

        // Language toggle options
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(text = Translations.translate("language", lang), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LanguageButton(
                        label = "English",
                        active = lang == "en",
                        onClick = { viewModel.changeLanguage("en") },
                        modifier = Modifier.weight(1f)
                    )
                    LanguageButton(
                        label = "मराठी",
                        active = lang == "mr",
                        onClick = { viewModel.changeLanguage("mr") },
                        modifier = Modifier.weight(1f)
                    )
                    LanguageButton(
                        label = "हिंदी",
                        active = lang == "hi",
                        onClick = { viewModel.changeLanguage("hi") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Budget settings
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(text = Translations.translate("monthly_budget", lang), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Current limit: ₹${monthlyBudgetSetting.toInt()}", fontWeight = FontWeight.W600, fontSize = 13.sp)
                    Button(
                        onClick = { showBudgetUpdater = true },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(text = "Modify Limit", fontSize = 12.sp)
                    }
                }
            }
        }

        // Security Pin lock setup
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(text = "PIN Security Preferences", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = Translations.translate("pin_enable", lang), fontWeight = FontWeight.W600, fontSize = 13.sp)
                        if (isPinEnabled) {
                            Text(text = "App is locked with 4-digit code.", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                    Switch(
                        checked = isPinEnabled,
                        onCheckedChange = { active ->
                            if (active) {
                                showPinUpdater = true
                            } else {
                                viewModel.changePinLock(false, "")
                            }
                        }
                    )
                }
            }
        }

        // About Info
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = Translations.translate("about_app", lang), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                Text(
                    text = Translations.translate("about_text", lang),
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )
                Spacer(modifier = Modifier.height(4.dp))
                Divider()
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "App Version: 1.0.0 (Release build)\nCreator: Kiran Sabale (E Web Studio)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        DeveloperCreditBanner(lang = lang)
    }

    // Modal budget updater popup
    if (showBudgetUpdater) {
        Dialog(onDismissRequest = { showBudgetUpdater = false }) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = Translations.translate("monthly_budget", lang), fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = budgetValueField,
                        onValueChange = { budgetValueField = it },
                        label = { Text(Translations.translate("budget_limit", lang)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showBudgetUpdater = false }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                val dLimit = budgetValueField.toDoubleOrNull() ?: 15000.0
                                viewModel.changeBudget(dLimit)
                                showBudgetUpdater = false
                            }
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }

    // Modal PIN setter popup
    if (showPinUpdater) {
        Dialog(onDismissRequest = { showPinUpdater = false }) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Secure PIN Settings", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = pinValueField,
                        onValueChange = { if (it.length <= 4) pinValueField = it },
                        label = { Text("Set 4-Digit Secure PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = {
                            showPinUpdater = false
                        }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (pinValueField.length == 4) {
                                    viewModel.changePinLock(true, pinValueField)
                                    showPinUpdater = false
                                }
                            }
                        ) {
                            Text("Lock App")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (active) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.3f),
            contentColor = if (active) MaterialTheme.colorScheme.onPrimary else Color.Black
        ),
        modifier = modifier
    ) {
        Text(text = label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
fun DeveloperCreditBanner(lang: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .background(com.example.ui.theme.AccentGreenLight, shape = RoundedCornerShape(50))
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = Translations.translate("developed_by", lang).uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = com.example.ui.theme.ForestGreen,
            letterSpacing = 0.5.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AppSplashScreen(lang: String) {
    var startAnim by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0.82f,
        animationSpec = tween(
            durationMillis = 1000,
            easing = FastOutSlowInEasing
        )
    )
    val alpha by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(
            durationMillis = 1000,
            easing = FastOutSlowInEasing
        )
    )

    LaunchedEffect(Unit) {
        startAnim = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.LightGreenBg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // High Resolution Brand Icon, exact same logo as app icon
            Image(
                painter = painterResource(id = com.example.R.drawable.app_icon_fg_1780853069320),
                contentDescription = "DET Splash Logo",
                modifier = Modifier
                    .size(130.dp)
                    .scale(scale)
                    .alpha(alpha)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White)
                    .padding(8.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Elegant, high-end title
            Text(
                text = "DET",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = com.example.ui.theme.ForestGreen,
                letterSpacing = 2.sp,
                modifier = Modifier.alpha(alpha)
            )

            // Subtitle
            Text(
                text = "DAILY EXPENSE TRACKER",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = com.example.ui.theme.SoftGray,
                letterSpacing = 1.5.sp,
                modifier = Modifier
                    .alpha(alpha)
                    .padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Professional, minimal loading activity feedback
            CircularProgressIndicator(
                color = com.example.ui.theme.ForestGreen,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(24.dp)
                    .alpha(alpha)
            )
        }
    }
}

