package com.example.moneytracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.moneytracker.data.Transaction
import com.example.moneytracker.navigation.AppNavigation
import com.example.moneytracker.ui.auth.AuthViewModel
import com.example.moneytracker.viewmodel.TransactionViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------- Data ----------
enum class Screen { Home, All, Add }

val categories = listOf("Food", "Transport", "Airtime", "Utilities", "Fees", "Other")
const val CURRENCY = "MWK"

val IncomeGreen = Color(0xFF2E7D32)
val ExpenseRed = Color(0xFFC62828)

fun amount(value: Double) = "%,.2f".format(value)

private val AppColors = lightColorScheme(
    primary = Color(0xFF4527A0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE7F6),
    onPrimaryContainer = Color(0xFF1A0063),
    secondaryContainer = Color(0xFFE8DEF8),
    background = Color(0xFFF7F5FC),
    surface = Color.White
)

// ---------- Activity ----------
class MainActivity : ComponentActivity() {
    private val authVm: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = AppColors) {
                AppNavigation(authVm)
            }
        }
    }
}

// ---------- Root ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerApp(onLogout: () -> Unit) {
    val vm: TransactionViewModel = viewModel()
    val transactions by vm.transactions.collectAsState()
    val syncing by vm.isSyncing.collectAsState()
    val syncMessage by vm.syncMessage.collectAsState()
    var screen by remember { mutableStateOf(Screen.Home) }
    var hideAmounts by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(syncMessage) {
        syncMessage?.let {
            snackbar.showSnackbar(it)
            vm.clearSyncMessage()
        }
    }

    BackHandler(enabled = screen != Screen.Home) { screen = Screen.Home }

    pendingDelete?.let { t ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete transaction?") },
            text = { Text("${t.category}: $CURRENCY ${amount(t.amount)} on ${t.date}") },
            confirmButton = {
                TextButton(onClick = { vm.delete(t); pendingDelete = null }) {
                    Text("Delete", color = ExpenseRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (screen) {
                            Screen.Home -> "Money Tracker"
                            Screen.All -> "Transactions"
                            Screen.Add -> "Add Transaction"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    if (screen != Screen.Home) {
                        IconButton(onClick = { screen = Screen.Home }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = onLogout,
                        modifier = Modifier.padding(end = 8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Log out")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (screen != Screen.Add) {
                ExtendedFloatingActionButton(
                    onClick = { screen = Screen.Add },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add") }
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (screen) {
                Screen.Home -> HomeScreen(
                    transactions = transactions,
                    onViewAll = { screen = Screen.All },
                    hideAmounts = hideAmounts,
                    onToggleHide = { hideAmounts = !hideAmounts },
                    syncing = syncing,
                    onSync = { vm.sync() }
                )

                Screen.All -> AllTransactionsScreen(
                    transactions = transactions,
                    hidden = hideAmounts,
                    onDelete = { pendingDelete = it }
                )

                Screen.Add -> AddTransactionScreen(
                    onSave = { t ->
                        vm.add(t)
                        screen = Screen.Home
                    },
                    onCancel = { screen = Screen.Home }
                )
            }
        }
    }
}

// ---------- Home (dashboard) ----------
@Composable
fun HomeScreen(
    transactions: List<Transaction>,
    onViewAll: () -> Unit,
    hideAmounts: Boolean,
    onToggleHide: () -> Unit,
    syncing: Boolean,
    onSync: () -> Unit
) {
    val income = transactions.filter { it.isIncome }.sumOf { it.amount }
    val expenses = transactions.filter { !it.isIncome }.sumOf { it.amount }
    val balance = income - expenses
    val unsynced = transactions.count { !it.synced }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        SummaryCard(income, expenses, balance, hideAmounts, onToggleHide)
        Spacer(Modifier.height(12.dp))

        FilledTonalButton(
            onClick = onSync,
            enabled = !syncing,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(if (syncing) "Syncing..." else "Sync to cloud", fontWeight = FontWeight.SemiBold)
        }
        Text(
            text = if (unsynced == 0) "All changes backed up" else "$unsynced unsynced",
            fontSize = 12.sp,
            color = if (unsynced == 0) IncomeGreen else MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        )

        Spacer(Modifier.height(20.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onViewAll() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Transaction history", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Text(
                        if (transactions.isEmpty()) "No transactions yet. Tap Add to record one."
                        else "${transactions.size} transaction(s) recorded",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }
                Text("\u203A", fontSize = 28.sp, color = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(88.dp)) // space under the Add button
    }
}

@Composable
fun SummaryCard(
    income: Double,
    expenses: Double,
    balance: Double,
    hidden: Boolean,
    onToggleHide: () -> Unit
) {
    val balanceText = if (hidden) "\u2022\u2022\u2022\u2022\u2022\u2022" else amount(balance)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF4527A0), Color(0xFF283593))))
            .padding(20.dp)
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Net balance", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                Text(
                    if (hidden) "Show" else "Hide",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleHide() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    CURRENCY,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 16.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    balanceText,
                    color = Color.White,
                    fontSize = when {
                        balanceText.length > 14 -> 24.sp
                        balanceText.length > 11 -> 28.sp
                        else -> 34.sp
                    },
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Income", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    Text(
                        if (hidden) "\u2022\u2022\u2022\u2022" else amount(income),
                        color = Color(0xFF69F0AE),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        maxLines = 1
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Expenses", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    Text(
                        if (hidden) "\u2022\u2022\u2022\u2022" else amount(expenses),
                        color = Color(0xFFFF8A80),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ---------- Full transactions page ----------
@Composable
fun AllTransactionsScreen(
    transactions: List<Transaction>,
    hidden: Boolean,
    onDelete: (Transaction) -> Unit
) {
    var filter by remember { mutableStateOf("All") }
    val shown = transactions
        .filter {
            when (filter) {
                "Income" -> it.isIncome
                "Expense" -> !it.isIncome
                else -> true
            }
        }
        .sortedByDescending { it.id }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Income", "Expense").forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "${shown.size} transaction(s)",
            fontSize = 13.sp,
            color = Color.Gray
        )
        Spacer(Modifier.height(8.dp))

        if (shown.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Nothing to show here yet.", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown, key = { it.id }) { t ->
                    TransactionRow(t, hidden = hidden, onDelete = { onDelete(t) })
                }
                item { Spacer(Modifier.height(88.dp)) }
            }
        }
    }
}

@Composable
fun TransactionRow(t: Transaction, hidden: Boolean, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    t.category.first().toString(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t.category,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    t.date + if (t.synced) "" else "  \u2022  not synced",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = (if (t.isIncome) "+ " else "- ") + (if (hidden) "\u2022\u2022\u2022\u2022" else amount(t.amount)),
                color = if (t.isIncome) IncomeGreen else ExpenseRed,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color.Gray)
            }
        }
    }
}

// ---------- Add transaction ----------
@Composable
fun AddTransactionScreen(onSave: (Transaction) -> Unit, onCancel: () -> Unit) {
    var isIncome by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.first()) }
    var date by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
    }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = !isIncome,
                onClick = { isIncome = false },
                label = { Text("Expense", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                modifier = Modifier.weight(1f).height(44.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ExpenseRed.copy(alpha = 0.15f),
                    selectedLabelColor = ExpenseRed
                )
            )
            FilterChip(
                selected = isIncome,
                onClick = { isIncome = true },
                label = { Text("Income", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                modifier = Modifier.weight(1f).height(44.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = IncomeGreen.copy(alpha = 0.15f),
                    selectedLabelColor = IncomeGreen
                )
            )
        }

        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it; error = null },
            label = { Text("Amount ($CURRENCY)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            isError = error != null,
            supportingText = { error?.let { Text(it) } },
            shape = RoundedCornerShape(16.dp),
            textStyle = BigTextStyle,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Category", fontWeight = FontWeight.SemiBold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { c ->
                FilterChip(
                    selected = category == c,
                    onClick = { category = c },
                    label = { Text(c) }
                )
            }
        }

        OutlinedTextField(
            value = date,
            onValueChange = { date = it },
            label = { Text("Date (yyyy-MM-dd)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.weight(1f))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("Cancel") }
            Button(
                onClick = {
                    val value = amountText.toDoubleOrNull()
                    if (value == null || value <= 0) {
                        error = "Enter a valid amount"
                    } else {
                        onSave(
                            Transaction(
                                id = System.currentTimeMillis(),
                                amount = value,
                                isIncome = isIncome,
                                category = category,
                                date = date
                            )
                        )
                    }
                },
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("Save") }
        }
    }
}

private val BigTextStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold)