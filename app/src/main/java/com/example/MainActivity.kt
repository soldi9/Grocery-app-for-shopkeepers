package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.DailySales
import com.example.data.GroceryRepository
import com.example.data.Product
import com.example.data.PurchaseRecord
import com.example.ui.GroceryViewModel
import com.example.ui.theme.MyApplicationTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// --- Screens Sealed Interface ---
sealed interface Screen {
    object Home : Screen
    object Stock : Screen
    object DailySalesScreen : Screen
    object Purchase : Screen
    object Reports : Screen
    object Settings : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Room database and repository setup
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = GroceryRepository(database.groceryDao())

        // ViewModel custom factory initialization
        val viewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GroceryViewModel(repository, applicationContext) as T
            }
        })[GroceryViewModel::class.java]

        setContent {
            MyApplicationTheme {
                GroceryApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun GroceryApp(viewModel: GroceryViewModel) {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }

    // Intercept back presses to always return safely to the Home Dashboard
    if (currentScreen != Screen.Home) {
        BackHandler {
            currentScreen = Screen.Home
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            when (currentScreen) {
                is Screen.Home -> HomeScreen(
                    viewModel = viewModel,
                    onNavigate = { currentScreen = it }
                )
                is Screen.Stock -> StockScreen(
                    viewModel = viewModel,
                    onBack = { currentScreen = Screen.Home }
                )
                is Screen.DailySalesScreen -> DailySalesPage(
                    viewModel = viewModel,
                    onBack = { currentScreen = Screen.Home }
                )
                is Screen.Purchase -> PurchaseScreen(
                    viewModel = viewModel,
                    onBack = { currentScreen = Screen.Home }
                )
                is Screen.Reports -> ReportsScreen(
                    viewModel = viewModel,
                    onBack = { currentScreen = Screen.Home }
                )
                is Screen.Settings -> SettingsScreen(
                    viewModel = viewModel,
                    onBack = { currentScreen = Screen.Home }
                )
            }
        }
    }
}

// ==========================================
// 1. HOME SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: GroceryViewModel,
    onNavigate: (Screen) -> Unit
) {
    val products by viewModel.allProducts.collectAsState()
    val todaySales by viewModel.todaySales.collectAsState()
    val currency by viewModel.currencySymbol.collectAsState()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsState()
    val todayDateString by viewModel.todayDate.collectAsState()

    val cashSales = todaySales?.cashAmount ?: 0.0
    val onlineSales = todaySales?.onlineAmount ?: 0.0
    val totalSales = cashSales + onlineSales
    val profitToday = todaySales?.profit ?: 0.0
    val expensesToday = todaySales?.expenses ?: 0.0
    val netIncomeToday = totalSales - expensesToday

    val lowStockCount = products.count { it.currentQuantity <= (it.lowStockAlertThreshold) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEADDFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory,
                                contentDescription = "Store icon",
                                tint = Color(0xFF21005D),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = "QuickGrocery Manager",
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            color = Color(0xFF1D1B20)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { /* Visual only matching the design notification button */ }) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Notifications",
                            tint = Color(0xFF1D1B20)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFEF7FF)
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // --- Low Stock Alert Banner ---
            if (lowStockCount > 0) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(Screen.Stock) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Low Stock Warning",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "⚠️ Low Stock Alert: $lowStockCount products are running low!",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            // --- Action Grid (3 columns, High Density design matching tailwind h-24) ---
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeGridCard(
                            title = "Stock",
                            icon = Icons.Default.Inventory,
                            backgroundColor = Color(0xFFEADDFF),
                            contentColor = Color(0xFF21005D),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stock_button"),
                            onClick = { onNavigate(Screen.Stock) }
                        )
                        HomeGridCard(
                            title = "Daily Sales",
                            icon = Icons.Default.TrendingUp,
                            backgroundColor = Color(0xFFD0BCFF),
                            contentColor = Color(0xFF381E72),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("daily_sales_button"),
                            onClick = { onNavigate(Screen.DailySalesScreen) }
                        )
                        HomeGridCard(
                            title = "Purchase",
                            icon = Icons.Default.ShoppingCart,
                            backgroundColor = Color(0xFFF7F2FA),
                            contentColor = Color(0xFF1D1B20),
                            borderColor = Color(0xFFCAC4D0),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("purchase_button"),
                            onClick = { onNavigate(Screen.Purchase) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeGridCard(
                            title = "Reports",
                            icon = Icons.Default.BarChart,
                            backgroundColor = Color(0xFFF7F2FA),
                            contentColor = Color(0xFF1D1B20),
                            borderColor = Color(0xFFCAC4D0),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reports_button"),
                            onClick = { onNavigate(Screen.Reports) }
                        )
                        HomeGridCard(
                            title = "Settings",
                            icon = Icons.Default.Settings,
                            backgroundColor = Color(0xFFF7F2FA),
                            contentColor = Color(0xFF1D1B20),
                            borderColor = Color(0xFFCAC4D0),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_button"),
                            onClick = { onNavigate(Screen.Settings) }
                        )
                        HomeGridCard(
                            title = "Quick Sell",
                            icon = Icons.Default.Add,
                            backgroundColor = Color(0xFF6750A4),
                            contentColor = Color.White,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_sell_button"),
                            onClick = { onNavigate(Screen.DailySalesScreen) }
                        )
                    }
                }
            }

            // --- Today's Summary Card (High Density custom style) ---
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF3EDF7)
                    ),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TODAY'S SUMMARY",
                                color = Color(0xFF49454F),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Surface(
                                color = Color(0xFFE8DEF8),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = todayDateString,
                                    fontSize = 11.sp,
                                    color = Color(0xFF1D192B),
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Grid Content (Sales/Expenses)
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Cash Sales",
                                        fontSize = 12.sp,
                                        color = Color(0xFF49454F)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$currency${String.format(Locale.getDefault(), "%.2f", cashSales)}",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1D1B20)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Online Sales",
                                        fontSize = 12.sp,
                                        color = Color(0xFF49454F)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$currency${String.format(Locale.getDefault(), "%.2f", onlineSales)}",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF6750A4)
                                    )
                                }
                            }

                            // Total Sales Divider Line
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFCAC4D0).copy(alpha = 0.5f))
                                    .height(1.dp)
                            )

                            Column {
                                Text(
                                    text = "Total Sales (Auto)",
                                    fontSize = 12.sp,
                                    color = Color(0xFF49454F)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$currency${String.format(Locale.getDefault(), "%.2f", totalSales)}",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF21005D)
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Profit Today",
                                        fontSize = 12.sp,
                                        color = Color(0xFF49454F)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$currency${String.format(Locale.getDefault(), "%.2f", profitToday)}",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Expenses",
                                        fontSize = 12.sp,
                                        color = Color(0xFF49454F)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$currency${String.format(Locale.getDefault(), "%.2f", expensesToday)}",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB71C1C)
                                    )
                                }
                            }
                        }

                        // Net Income Highlight Banner
                        Surface(
                            color = Color(0xFF6750A4),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "NET INCOME",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White.copy(alpha = 0.8f),
                                        letterSpacing = 1.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$currency${String.format(Locale.getDefault(), "%.2f", netIncomeToday)}",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Save,
                                        contentDescription = "Wallet icon",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun HomeGridCard(
    title: String,
    icon: ImageVector,
    backgroundColor: Color,
    contentColor: Color,
    borderColor: Color? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(96.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        border = borderColor?.let { androidx.compose.foundation.BorderStroke(1.dp, it) },
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier.size(28.dp),
                tint = contentColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SummaryItem(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(text = label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

// ==========================================
// 2. STOCK / INVENTORY SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockScreen(
    viewModel: GroceryViewModel,
    onBack: () -> Unit
) {
    val products by viewModel.allProducts.collectAsState()
    val currency by viewModel.currencySymbol.collectAsState()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }

    val filteredProducts = products.filter {
        it.name.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Stock Management", fontWeight = FontWeight.Bold, color = Color(0xFF1D1B20)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1D1B20))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFEF7FF)
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_product_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Product", tint = Color.White)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // --- Search Bar ---
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search Products") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_product_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (filteredProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Inventory,
                            contentDescription = "Empty Stock",
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isEmpty()) "No products in stock yet" else "No matching products found",
                            color = MaterialTheme.colorScheme.outline,
                            fontWeight = FontWeight.Medium
                        )
                        if (searchQuery.isEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { showAddDialog = true }) {
                                Text("Add Your First Product")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredProducts) { product ->
                        val isLowStock = product.currentQuantity <= product.lowStockAlertThreshold
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isLowStock) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = product.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Stock: ",
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${product.currentQuantity} units",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isLowStock) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                                        )
                                        if (isLowStock) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "Low Stock",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Buy: $currency${product.purchasePrice} | Sell: $currency${product.sellingPrice}",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }

                                Row {
                                    IconButton(onClick = { editingProduct = product }) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Product",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteProduct(product) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete Product",
                                            tint = MaterialTheme.colorScheme.error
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

    // --- Add Product Dialog ---
    if (showAddDialog) {
        ProductFormDialog(
            title = "Add Product",
            lowStockDefault = lowStockThreshold,
            onDismiss = { showAddDialog = false },
            onSave = { name, qty, buyPrice, sellPrice, threshold ->
                viewModel.addProduct(name, qty, buyPrice, sellPrice, threshold)
                showAddDialog = false
            }
        )
    }

    // --- Edit Product Dialog ---
    if (editingProduct != null) {
        val prod = editingProduct!!
        ProductFormDialog(
            title = "Edit Product",
            product = prod,
            lowStockDefault = prod.lowStockAlertThreshold,
            onDismiss = { editingProduct = null },
            onSave = { name, qty, buyPrice, sellPrice, threshold ->
                viewModel.updateProduct(prod.copy(
                    name = name,
                    currentQuantity = qty,
                    purchasePrice = buyPrice,
                    sellingPrice = sellPrice,
                    lowStockAlertThreshold = threshold
                ))
                editingProduct = null
            }
        )
    }
}

@Composable
fun ProductFormDialog(
    title: String,
    product: Product? = null,
    lowStockDefault: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int, Double, Double, Int) -> Unit
) {
    var name by remember { mutableStateOf(product?.name ?: "") }
    var qtyString by remember { mutableStateOf(product?.currentQuantity?.toString() ?: "") }
    var buyString by remember { mutableStateOf(product?.purchasePrice?.toString() ?: "") }
    var sellString by remember { mutableStateOf(product?.sellingPrice?.toString() ?: "") }
    var thresholdString by remember { mutableStateOf(product?.lowStockAlertThreshold?.toString() ?: lowStockDefault.toString()) }

    var errorText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                )

                OutlinedTextField(
                    value = qtyString,
                    onValueChange = { qtyString = it },
                    label = { Text("Current Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("product_qty_input")
                )

                OutlinedTextField(
                    value = buyString,
                    onValueChange = { buyString = it },
                    label = { Text("Purchase Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("product_buy_input")
                )

                OutlinedTextField(
                    value = sellString,
                    onValueChange = { sellString = it },
                    label = { Text("Selling Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("product_sell_input")
                )

                OutlinedTextField(
                    value = thresholdString,
                    onValueChange = { thresholdString = it },
                    label = { Text("Low Stock Alert Threshold") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("product_threshold_input")
                )

                if (errorText.isNotEmpty()) {
                    Text(
                        text = errorText,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                errorText = "Please enter product name"
                                return@Button
                            }
                            val qty = qtyString.toIntOrNull() ?: 0
                            val buy = buyString.toDoubleOrNull() ?: 0.0
                            val sell = sellString.toDoubleOrNull() ?: 0.0
                            val threshold = thresholdString.toIntOrNull() ?: lowStockDefault

                            onSave(name, qty, buy, sell, threshold)
                        },
                        modifier = Modifier.weight(1f).testTag("save_product_button")
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. DAILY SALES PAGE
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailySalesPage(
    viewModel: GroceryViewModel,
    onBack: () -> Unit
) {
    val currency by viewModel.currencySymbol.collectAsState()
    val defaultMargin by viewModel.defaultProfitMargin.collectAsState()
    val allRecords by viewModel.allDailySales.collectAsState()
    val todaySales by viewModel.todaySales.collectAsState()

    var cashInput by remember { mutableStateOf(todaySales?.cashAmount?.toString() ?: "") }
    var onlineInput by remember { mutableStateOf(todaySales?.onlineAmount?.toString() ?: "") }
    var expensesInput by remember { mutableStateOf(todaySales?.expenses?.toString() ?: "") }
    var profitInput by remember { mutableStateOf(todaySales?.profit?.toString() ?: "") }

    var showSuccessBanner by remember { mutableStateOf(false) }

    // Synchronize initial input values when today's sales are loaded from Database
    remember(todaySales) {
        todaySales?.let {
            cashInput = it.cashAmount.toString()
            onlineInput = it.onlineAmount.toString()
            expensesInput = it.expenses.toString()
            profitInput = it.profit.toString()
        }
    }

    // Auto calculate totals in real-time
    val cashNum = cashInput.toDoubleOrNull() ?: 0.0
    val onlineNum = onlineInput.toDoubleOrNull() ?: 0.0
    val totalSales = cashNum + onlineNum

    // Auto-calculate suggested profit if profitInput is empty or matches previous auto-calculation
    val suggestedProfit = totalSales * (defaultMargin / 100f)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Daily Sales", fontWeight = FontWeight.Bold, color = Color(0xFF1D1B20)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1D1B20))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFEF7FF)
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // --- Save Earnings Form ---
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Save Today's Earnings",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = cashInput,
                            onValueChange = { cashInput = it },
                            label = { Text("Cash Amount") },
                            leadingIcon = { Text(text = currency, modifier = Modifier.padding(start = 12.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("cash_sales_input")
                        )

                        OutlinedTextField(
                            value = onlineInput,
                            onValueChange = { onlineInput = it },
                            label = { Text("Online Amount") },
                            leadingIcon = { Text(text = currency, modifier = Modifier.padding(start = 12.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("online_sales_input")
                        )

                        // Real-Time Total Preview Banner
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Total Sales Today (Auto):",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "$currency${String.format(Locale.getDefault(), "%.2f", totalSales)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        OutlinedTextField(
                            value = expensesInput,
                            onValueChange = { expensesInput = it },
                            label = { Text("Expenses Today") },
                            leadingIcon = { Text(text = currency, modifier = Modifier.padding(start = 12.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("expenses_sales_input")
                        )

                        OutlinedTextField(
                            value = profitInput,
                            onValueChange = { profitInput = it },
                            placeholder = { Text("Suggested: $currency${String.format(Locale.getDefault(), "%.2f", suggestedProfit)}") },
                            label = { Text("Profit Today (Editable)") },
                            leadingIcon = { Text(text = currency, modifier = Modifier.padding(start = 12.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("profit_sales_input")
                        )

                        Button(
                            onClick = {
                                val savedCash = cashInput.toDoubleOrNull() ?: 0.0
                                val savedOnline = onlineInput.toDoubleOrNull() ?: 0.0
                                val savedExp = expensesInput.toDoubleOrNull() ?: 0.0
                                val savedProfit = profitInput.toDoubleOrNull() ?: suggestedProfit

                                viewModel.saveDailySales(
                                    date = viewModel.getTodayDateString(),
                                    cash = savedCash,
                                    online = savedOnline,
                                    expenses = savedExp,
                                    profit = savedProfit
                                )
                                showSuccessBanner = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_earnings_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Save, contentDescription = "Save")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Today's Records", fontWeight = FontWeight.Bold)
                        }

                        if (showSuccessBanner) {
                            Surface(
                                color = Color(0xFFE8F5E9),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Success", tint = Color(0xFF2E7D32))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Today's sales saved offline successfully!",
                                        color = Color(0xFF1B5E20),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // --- Previous Daily Records ---
            item {
                Text(
                    text = "Previous Daily Records",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (allRecords.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No previous sales history recorded",
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                items(allRecords) { record ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = record.date,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Total: $currency${String.format(Locale.getDefault(), "%.2f", record.cashAmount + record.onlineAmount)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Cash: $currency${record.cashAmount} | Online: $currency${record.onlineAmount}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Exp: $currency${record.expenses} | Profit: $currency${record.profit}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

// ==========================================
// 4. PURCHASE SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseScreen(
    viewModel: GroceryViewModel,
    onBack: () -> Unit
) {
    val products by viewModel.allProducts.collectAsState()
    val purchases by viewModel.allPurchases.collectAsState()
    val currency by viewModel.currencySymbol.collectAsState()

    var supplierName by remember { mutableStateOf("") }
    var quantityInput by remember { mutableStateOf("") }
    var priceInput by remember { mutableStateOf("") }

    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }

    // Auto-calculating aggregate totals in real-time
    val qtyNum = quantityInput.toIntOrNull() ?: 0
    val priceNum = priceInput.toDoubleOrNull() ?: 0.0
    val totalAmount = qtyNum * priceNum

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Purchase Stock", fontWeight = FontWeight.Bold, color = Color(0xFF1D1B20)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1D1B20))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFEF7FF)
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // --- Form Card ---
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Add Purchased Items",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Dropdown Selector for product
                        Box {
                            OutlinedTextField(
                                value = selectedProduct?.name ?: "Select Product",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Select Product") },
                                trailingIcon = {
                                    IconButton(onClick = { dropdownExpanded = true }) {
                                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { dropdownExpanded = true }
                                    .testTag("select_product_dropdown")
                            )

                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false },
                                modifier = Modifier.fillMaxWidth(0.9f)
                            ) {
                                if (products.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("No products found. Add in Stock first.") },
                                        onClick = { dropdownExpanded = false }
                                    )
                                } else {
                                    products.forEach { prod ->
                                        DropdownMenuItem(
                                            text = { Text("${prod.name} (Current Stock: ${prod.currentQuantity})") },
                                            onClick = {
                                                selectedProduct = prod
                                                priceInput = prod.purchasePrice.toString()
                                                dropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = supplierName,
                            onValueChange = { supplierName = it },
                            label = { Text("Supplier Name") },
                            modifier = Modifier.fillMaxWidth().testTag("supplier_name_input")
                        )

                        OutlinedTextField(
                            value = quantityInput,
                            onValueChange = { quantityInput = it },
                            label = { Text("Quantity") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("quantity_input")
                        )

                        OutlinedTextField(
                            value = priceInput,
                            onValueChange = { priceInput = it },
                            label = { Text("Purchase Price Per Unit") },
                            leadingIcon = { Text(text = currency, modifier = Modifier.padding(start = 12.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth().testTag("purchase_price_input")
                        )

                        // Real-Time Total Card
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total Amount (Auto):",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "$currency${String.format(Locale.getDefault(), "%.2f", totalAmount)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }

                        if (errorMessage.isNotEmpty()) {
                            Text(
                                text = errorMessage,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (successMessage.isNotEmpty()) {
                            Text(
                                text = successMessage,
                                color = Color(0xFF2E7D32),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = {
                                val prod = selectedProduct
                                if (prod == null) {
                                    errorMessage = "Please select a product first!"
                                    successMessage = ""
                                    return@Button
                                }
                                if (supplierName.isBlank()) {
                                    errorMessage = "Please enter supplier name!"
                                    successMessage = ""
                                    return@Button
                                }
                                val qty = quantityInput.toIntOrNull() ?: 0
                                if (qty <= 0) {
                                    errorMessage = "Please enter a valid quantity greater than 0!"
                                    successMessage = ""
                                    return@Button
                                }
                                val price = priceInput.toDoubleOrNull() ?: 0.0
                                if (price <= 0) {
                                    errorMessage = "Please enter a valid price!"
                                    successMessage = ""
                                    return@Button
                                }

                                viewModel.addPurchase(
                                    productId = prod.id,
                                    supplierName = supplierName,
                                    quantity = qty,
                                    purchasePrice = price
                                )

                                successMessage = "Successfully saved! Stock increased automatically."
                                errorMessage = ""

                                // Reset form inputs
                                selectedProduct = null
                                supplierName = ""
                                quantityInput = ""
                                priceInput = ""
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_purchase_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Save, contentDescription = "Save")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Purchase Record", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // --- Historical Purchase Records ---
            item {
                Text(
                    text = "Recent Purchases",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (purchases.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No stock purchases recorded yet",
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                items(purchases) { record ->
                    val dateFormatted = remember(record.timestamp) {
                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(record.timestamp))
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = record.productName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Total: $currency${String.format(Locale.getDefault(), "%.2f", record.totalAmount)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Supplier: ${record.supplierName}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Qty: ${record.quantity} @ $currency${record.purchasePrice}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Date: $dateFormatted",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

// ==========================================
// 5. REPORTS SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: GroceryViewModel,
    onBack: () -> Unit
) {
    val currency by viewModel.currencySymbol.collectAsState()
    val salesHistory by viewModel.allDailySales.collectAsState()
    val purchaseHistory by viewModel.allPurchases.collectAsState()

    var selectedTabIndex by remember { mutableStateOf(0) } // 0 = Daily, 1 = Monthly, 2 = All-Time

    // Calculate aggregated statistics dynamically based on selected report window
    val reportStats = remember(salesHistory, purchaseHistory, selectedTabIndex) {
        val calendar = Calendar.getInstance()
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        val filteredSales = when (selectedTabIndex) {
            0 -> { // Daily (Today)
                val todayStr = format.format(Date())
                salesHistory.filter { it.date == todayStr }
            }
            1 -> { // Monthly
                val currentMonth = calendar.get(Calendar.MONTH)
                val currentYear = calendar.get(Calendar.YEAR)
                salesHistory.filter {
                    try {
                        val d = format.parse(it.date) ?: Date()
                        val c = Calendar.getInstance().apply { time = d }
                        c.get(Calendar.MONTH) == currentMonth && c.get(Calendar.YEAR) == currentYear
                    } catch (e: Exception) {
                        false
                    }
                }
            }
            else -> salesHistory // All-Time
        }

        val totalSalesAmt = filteredSales.sumOf { it.cashAmount + it.onlineAmount }
        val totalProfitAmt = filteredSales.sumOf { it.profit }
        val totalExpensesAmt = filteredSales.sumOf { it.expenses }
        val netIncomeAmt = totalSalesAmt - totalExpensesAmt

        ReportData(
            sales = totalSalesAmt,
            profit = totalProfitAmt,
            expenses = totalExpensesAmt,
            netIncome = netIncomeAmt,
            recordsCount = filteredSales.size
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Business Reports", fontWeight = FontWeight.Bold, color = Color(0xFF1D1B20)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1D1B20))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFEF7FF)
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Report Duration Tabs
            TabRow(selectedTabIndex = selectedTabIndex) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Daily") }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("Monthly") }
                )
                Tab(
                    selected = selectedTabIndex == 2,
                    onClick = { selectedTabIndex = 2 },
                    text = { Text("All Time") }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(8.dp)) }

                item {
                    Text(
                        text = when (selectedTabIndex) {
                            0 -> "Today's Financial Summary"
                            1 -> "This Month's Financial Summary"
                            else -> "All-Time Financial Summary"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Cards with aggregated parameters
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReportCard(
                            title = "Total Sales",
                            amount = "$currency${String.format(Locale.getDefault(), "%.2f", reportStats.sales)}",
                            icon = Icons.Default.TrendingUp,
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                        ReportCard(
                            title = "Total Profit",
                            amount = "$currency${String.format(Locale.getDefault(), "%.2f", reportStats.profit)}",
                            icon = Icons.Default.CheckCircle,
                            accentColor = Color(0xFF2E7D32)
                        )
                        ReportCard(
                            title = "Total Expenses",
                            amount = "$currency${String.format(Locale.getDefault(), "%.2f", reportStats.expenses)}",
                            icon = Icons.Default.TrendingDown,
                            accentColor = MaterialTheme.colorScheme.error
                        )
                        ReportCard(
                            title = "Net Income (Surplus)",
                            amount = "$currency${String.format(Locale.getDefault(), "%.2f", reportStats.netIncome)}",
                            icon = Icons.Default.BarChart,
                            accentColor = if (reportStats.netIncome >= 0) Color(0xFF1B5E20) else MaterialTheme.colorScheme.error
                        )
                    }
                }

                item {
                    Text(
                        text = "Aggregated Record Stats",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Days Accounted For:", fontSize = 14.sp)
                                Text("${reportStats.recordsCount} days", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Stock Purchase Logs:", fontSize = 14.sp)
                                Text("${purchaseHistory.size} records", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

data class ReportData(
    val sales: Double,
    val profit: Double,
    val expenses: Double,
    val netIncome: Double,
    val recordsCount: Int
)

@Composable
fun ReportCard(
    title: String,
    amount: String,
    icon: ImageVector,
    accentColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = amount,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
            Surface(
                color = accentColor.copy(alpha = 0.1f),
                shape = CircleShape,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = title, tint = accentColor)
                }
            }
        }
    }
}

// ==========================================
// 6. SETTINGS SCREEN
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: GroceryViewModel,
    onBack: () -> Unit
) {
    val currency by viewModel.currencySymbol.collectAsState()
    val defaultMargin by viewModel.defaultProfitMargin.collectAsState()
    val lowStockThreshold by viewModel.lowStockThreshold.collectAsState()

    var currencyInput by remember { mutableStateOf(currency) }
    var marginInput by remember { mutableStateOf(defaultMargin.toString()) }
    var thresholdInput by remember { mutableStateOf(lowStockThreshold.toString()) }

    var showSavedNotification by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold, color = Color(0xFF1D1B20)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF1D1B20))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFFEF7FF)
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Global Shop Settings",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = currencyInput,
                        onValueChange = { currencyInput = it },
                        label = { Text("Shop Currency Symbol") },
                        modifier = Modifier.fillMaxWidth().testTag("setting_currency_input")
                    )

                    OutlinedTextField(
                        value = marginInput,
                        onValueChange = { marginInput = it },
                        label = { Text("Default Profit Margin (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("setting_margin_input")
                    )

                    OutlinedTextField(
                        value = thresholdInput,
                        onValueChange = { thresholdInput = it },
                        label = { Text("Default Low Stock Threshold") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("setting_threshold_input")
                    )

                    Button(
                        onClick = {
                            val margin = marginInput.toFloatOrNull() ?: 20f
                            val thresh = thresholdInput.toIntOrNull() ?: 5

                            viewModel.updateCurrencySymbol(currencyInput)
                            viewModel.updateDefaultProfitMargin(margin)
                            viewModel.updateLowStockThreshold(thresh)

                            showSavedNotification = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_settings_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Save, contentDescription = "Save Settings")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Configurations", fontWeight = FontWeight.Bold)
                    }

                    if (showSavedNotification) {
                        Surface(
                            color = Color(0xFFE8F5E9),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Saved", tint = Color(0xFF2E7D32))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Settings successfully updated and saved locally!",
                                    color = Color(0xFF1B5E20),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
