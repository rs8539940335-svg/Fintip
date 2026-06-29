package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.scale
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import com.example.data.AppDatabase
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.Order
import com.example.data.Product
import com.example.data.SyncLog
import com.example.data.OptimizedListing
import com.example.data.PricingStrategy
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

// Marketplace Colors
val MyntraColor = Color(0xFFE61B66)
val AjioColor = Color(0xFFB18E5E)
val AmazonColor = Color(0xFFFF9900)

// Theme Accents
val SuccessColor = Color(0xFF4CAF50)
val WarningColor = Color(0xFFFF9800)
val DangerColor = Color(0xFFF44336)
val InfoColor = Color(0xFF2196F3)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: SellerViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isAutoPricingEnabled by viewModel.isAutoPricingEnabled.collectAsStateWithLifecycle()
    val isAutoFulfillmentEnabled by viewModel.isAutoFulfillmentEnabled.collectAsStateWithLifecycle()
    val apiWarningMessage by viewModel.apiWarningMessage.collectAsStateWithLifecycle()

    var showAddProductDialog by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { viewModel.setTab(0) },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                    label = { Text("Dashboard") },
                    modifier = Modifier.testTag("nav_dashboard")
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { viewModel.setTab(1) },
                    icon = { Icon(Icons.Default.Inventory, contentDescription = "Inventory") },
                    label = { Text("Inventory") },
                    modifier = Modifier.testTag("nav_inventory")
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { viewModel.setTab(2) },
                    icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Orders") },
                    label = { Text("Orders") },
                    modifier = Modifier.testTag("nav_orders")
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { viewModel.setTab(3) },
                    icon = { Icon(Icons.Default.Sync, contentDescription = "Sync Center") },
                    label = { Text("Sync") },
                    modifier = Modifier.testTag("nav_sync")
                )
            }
        },
        floatingActionButton = {
            if (currentTab == 1) {
                FloatingActionButton(
                    onClick = { showAddProductDialog = true },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag("add_product_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Product")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // API Warning Banner
            apiWarningMessage?.let { msg ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = "API warning",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = msg,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            when (currentTab) {
                0 -> DashboardView(viewModel, products, orders, logs)
                1 -> InventoryView(viewModel, products)
                2 -> OrdersView(viewModel, orders)
                3 -> SyncCenterView(viewModel, logs)
            }
        }
    }

    if (showAddProductDialog) {
        AddProductDialog(
            onDismiss = { showAddProductDialog = false },
            onAdd = { sku, name, category, desc, price, mS, aS, amS, img ->
                viewModel.addProduct(sku, name, category, desc, price, mS, aS, amS, img)
                showAddProductDialog = false
            }
        )
    }
}

// --- TAB 0: DASHBOARD ---
@Composable
fun DashboardView(
    viewModel: SellerViewModel,
    products: List<Product>,
    orders: List<Order>,
    logs: List<SyncLog>
) {
    val isAutoPricingEnabled by viewModel.isAutoPricingEnabled.collectAsStateWithLifecycle()
    val isAutoFulfillmentEnabled by viewModel.isAutoFulfillmentEnabled.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

    val pendingOrders = orders.filter { it.status == "Pending" }
    val lowStockCount = products.count { it.totalStock < 10 }
    val totalRevenue = orders.filter { it.status == "Delivered" || it.status == "Shipped" }.sumOf { it.price }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Hero Banner
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(R.drawable.ic_dashboard_banner)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Dashboard Illustration",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Dark Gradient overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        "Marketplace Command Center",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        "Synchronized with AJIO, Myntra, and Amazon",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Live Channel Status Banners
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChannelStatusBadge("Myntra", MyntraColor, Modifier.weight(1f))
                ChannelStatusBadge("AJIO", AjioColor, Modifier.weight(1f))
                ChannelStatusBadge("Amazon", AmazonColor, Modifier.weight(1f))
            }
        }

        // Fast Statistics Cards Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "Delivered Revenue",
                    value = "₹${NumberFormat.getNumberInstance(Locale.US).format(totalRevenue.toInt())}",
                    icon = Icons.Default.TrendingUp,
                    color = SuccessColor,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Pending Orders",
                    value = pendingOrders.size.toString(),
                    icon = Icons.Default.HourglassEmpty,
                    color = if (pendingOrders.isNotEmpty()) WarningColor else InfoColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "Low Stock SKU Alerts",
                    value = lowStockCount.toString(),
                    icon = Icons.Default.Warning,
                    color = if (lowStockCount > 0) DangerColor else SuccessColor,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Total Active Catalog",
                    value = products.size.toString(),
                    icon = Icons.Default.Category,
                    color = InfoColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Automation Control Panel Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        "Fulfillment & Pricing Automation",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = WarningColor)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("AI Dynamic Pricing Engine", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Auto-tweak pricing based on catalog stock levels", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                        Switch(
                            checked = isAutoPricingEnabled,
                            onCheckedChange = { viewModel.toggleAutoPricingGlobal(it) },
                            modifier = Modifier.testTag("toggle_auto_pricing")
                        )
                    }

                    Divider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Autorenew, contentDescription = null, tint = InfoColor)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Auto-Fulfill Queue Daemon", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Auto-transition Pending orders to Packed/Shipped", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                        Switch(
                            checked = isAutoFulfillmentEnabled,
                            onCheckedChange = { viewModel.toggleAutoFulfillment(it) },
                            modifier = Modifier.testTag("toggle_auto_fulfillment")
                        )
                    }

                    if (pendingOrders.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.processAllPendingOrders() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fulfill_all_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Process All (${pendingOrders.size}) Pending Orders Now")
                        }
                    }
                }
            }
        }

        // Live Sync Center activity feed preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Live Operation Log Feed",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    "View All",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { viewModel.setTab(3) }
                )
            }
        }

        val displayLogs = logs.take(4)
        if (displayLogs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No logs currently generated. Start adding or selling items!", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        } else {
            items(displayLogs) { log ->
                SyncLogItem(log)
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun ChannelStatusBadge(name: String, brandColor: Color, modifier: Modifier = Modifier) {
    Surface(
        color = brandColor.copy(alpha = 0.12f),
        contentColor = brandColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, brandColor.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(SuccessColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
fun StatCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(title, fontSize = 11.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// --- TAB 1: INVENTORY MANAGEMENT ---
@Composable
fun InventoryView(viewModel: SellerViewModel, products: List<Product>) {
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    val filteredProducts = products.filter {
        it.name.contains(searchQuery, ignoreCase = true) || it.sku.contains(searchQuery, ignoreCase = true)
    }

    var selectedProductForAI by remember { mutableStateOf<Product?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search catalog SKU or title...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("inventory_search_input"),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        if (filteredProducts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.Gray)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("No products found in catalog.", fontWeight = FontWeight.Bold, color = Color.Gray)
                    Text("Click the '+' button to add your first product.", fontSize = 12.sp, color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredProducts) { product ->
                    ProductListingCard(
                        product = product,
                        onDelete = { viewModel.deleteProduct(product) },
                        onToggleAutoPrice = { viewModel.toggleAutoPricing(product.id, it) },
                        onAIOptimize = { selectedProductForAI = product }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(80.dp)) // Offset FAB
                }
            }
        }
    }

    selectedProductForAI?.let { product ->
        AIOptimizeDialog(
            product = product,
            viewModel = viewModel,
            onDismiss = { selectedProductForAI = null },
            onApply = { newTitle, newDesc ->
                coroutineScope.launch {
                    val updated = product.copy(name = newTitle, description = newDesc)
                    viewModel.updateProductStock(updated.sku, updated.myntraStock, updated.ajioStock, updated.amazonStock)
                    // Also make sure title and desc are updated (we can reuse updateProduct)
                    AppDatabase.getDatabase(viewModel.getApplication()).productDao().updateProduct(updated)
                    viewModel.logSyncActivity("Catalog Optimize", "Applied AI optimized listing details to SKU ${product.sku}.", "All", "Success")
                }
                selectedProductForAI = null
            }
        )
    }
}

@Composable
fun ProductListingCard(
    product: Product,
    onDelete: () -> Unit,
    onToggleAutoPrice: (Boolean) -> Unit,
    onAIOptimize: () -> Unit
) {
    var expandedMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Title & Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Product Image
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(product.imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = product.name,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.LightGray),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))

                // Name & SKU
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        product.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "SKU: ${product.sku}  •  ${product.category}",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                }

                Box {
                    IconButton(onClick = { expandedMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options")
                    }
                    DropdownMenu(
                        expanded = expandedMenu,
                        onDismissRequest = { expandedMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Row {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = InfoColor)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("AI Optimize Content")
                            }},
                            onClick = {
                                expandedMenu = false
                                onAIOptimize()
                            }
                        )
                        DropdownMenuItem(
                            text = { Row {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = DangerColor)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Delete Product", color = DangerColor)
                            }},
                            onClick = {
                                expandedMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Divider(modifier = Modifier.padding(vertical = 10.dp))

            // Marketplace Live Synced Channels Matrix
            Text("Active Channel Price & Inventory Sync:", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MarketplaceChannelStatusCard(
                    platform = "Myntra",
                    color = MyntraColor,
                    price = product.myntraPrice,
                    stock = product.myntraStock,
                    modifier = Modifier.weight(1f)
                )
                MarketplaceChannelStatusCard(
                    platform = "AJIO",
                    color = AjioColor,
                    price = product.ajioPrice,
                    stock = product.ajioStock,
                    modifier = Modifier.weight(1f)
                )
                MarketplaceChannelStatusCard(
                    platform = "Amazon",
                    color = AmazonColor,
                    price = product.amazonPrice,
                    stock = product.amazonStock,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer controls (Auto Pricing state indicator)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AutoGraph,
                        contentDescription = null,
                        tint = if (product.autoPricingEnabled) SuccessColor else Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (product.autoPricingEnabled) "Dynamic Pricing Engine Active" else "Static Marketplace Pricing",
                        fontSize = 11.sp,
                        color = if (product.autoPricingEnabled) SuccessColor else Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                }
                Switch(
                    checked = product.autoPricingEnabled,
                    onCheckedChange = onToggleAutoPrice,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SuccessColor,
                        checkedTrackColor = SuccessColor.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .scale(0.8f)
                        .testTag("toggle_pricing_for_${product.sku}")
                )
            }
        }
    }
}



@Composable
fun MarketplaceChannelStatusCard(
    platform: String,
    color: Color,
    price: Double,
    stock: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                platform.uppercase(),
                color = color,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "₹${price.toInt()}",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "Stock: $stock",
                fontSize = 11.sp,
                color = if (stock < 10) DangerColor else SuccessColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// --- TAB 2: ACTIVE RECURRING ORDERS ---
@Composable
fun OrdersView(viewModel: SellerViewModel, orders: List<Order>) {
    var selectedTabState by remember { mutableStateOf(0) } // 0: All, 1: Pending, 2: Processed
    val filteredOrders = when (selectedTabState) {
        1 -> orders.filter { it.status == "Pending" }
        2 -> orders.filter { it.status != "Pending" }
        else -> orders
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTabState) {
            Tab(
                selected = selectedTabState == 0,
                onClick = { selectedTabState = 0 },
                text = { Text("All (${orders.size})") }
            )
            Tab(
                selected = selectedTabState == 1,
                onClick = { selectedTabState = 1 },
                text = {
                    val count = orders.count { it.status == "Pending" }
                    Text("Pending ($count)", color = if (count > 0) WarningColor else MaterialTheme.colorScheme.onSurface)
                }
            )
            Tab(
                selected = selectedTabState == 2,
                onClick = { selectedTabState = 2 },
                text = { Text("Processed (${orders.count { it.status != "Pending" }})") }
            )
        }

        if (filteredOrders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.HourglassEmpty, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.Gray)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("No orders match this category.", fontWeight = FontWeight.Bold, color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredOrders) { order ->
                    OrderCard(order = order, onProcess = { viewModel.processOrderFulfillment(order) })
                }
            }
        }
    }
}

@Composable
fun OrderCard(order: Order, onProcess: () -> Unit) {
    val brandColor = when (order.marketplace) {
        "Myntra" -> MyntraColor
        "Ajio" -> AjioColor
        else -> AmazonColor
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top platform line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(brandColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(order.marketplace, fontWeight = FontWeight.Bold, color = brandColor, fontSize = 12.sp)
                }
                // Status Chip
                val statusBg = when (order.status) {
                    "Pending" -> WarningColor.copy(alpha = 0.15f)
                    "Packed" -> InfoColor.copy(alpha = 0.15f)
                    "Shipped" -> SuccessColor.copy(alpha = 0.15f)
                    else -> Color.Gray.copy(alpha = 0.15f)
                }
                val statusText = when (order.status) {
                    "Pending" -> WarningColor
                    "Packed" -> InfoColor
                    "Shipped" -> SuccessColor
                    else -> Color.Gray
                }
                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = order.status.uppercase(),
                        color = statusText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Order specifications
            Text(order.productName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("SKU: ${order.sku}  •  Qty: ${order.quantity}", fontSize = 12.sp, color = Color.Gray)
                Text("₹${order.price.toInt()}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }

            Divider(modifier = Modifier.padding(vertical = 12.dp))

            // Buyer info
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                Spacer(modifier = Modifier.width(6.dp))
                Text(order.customerName, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.width(12.dp))
                Text("ID: ${order.orderId}", fontSize = 11.sp, color = Color.Gray)
            }

            if (order.trackingId.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tracking ID: ${order.trackingId}", fontSize = 11.sp, color = Color.Gray)
                }
            }

            // Visual fulfillment pipeline graph
            Spacer(modifier = Modifier.height(16.dp))
            FulfillmentStepIndicator(currentStatus = order.status)

            // Dynamic Action Button
            if (order.status != "Delivered") {
                Spacer(modifier = Modifier.height(16.dp))
                val actionLabel = when (order.status) {
                    "Pending" -> "Generate Invoice & Pack"
                    "Packed" -> "Dispatch Package & Ship"
                    else -> "Complete Delivery Checkpoint"
                }
                val actionIcon = when (order.status) {
                    "Pending" -> Icons.Default.Inventory
                    "Packed" -> Icons.Default.LocalShipping
                    else -> Icons.Default.Verified
                }
                Button(
                    onClick = onProcess,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("action_${order.orderId}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when (order.status) {
                            "Pending" -> WarningColor
                            "Packed" -> InfoColor
                            else -> SuccessColor
                        }
                    )
                ) {
                    Icon(actionIcon, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

// Custom layout utility helper
fun Modifier.size(size: androidx.compose.ui.unit.Dp): Modifier = this.size(size, size)

@Composable
fun FulfillmentStepIndicator(currentStatus: String) {
    val steps = listOf("Pending", "Packed", "Shipped", "Delivered")
    val activeIndex = steps.indexOf(currentStatus)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, step ->
            val isActive = index <= activeIndex
            val stepColor = if (isActive) SuccessColor else Color.Gray.copy(alpha = 0.4f)

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                // Node dot
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(stepColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (index < activeIndex) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                    } else if (index == activeIndex) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color.White))
                    }
                }

                // Connecting Line (if not last)
                if (index < steps.lastIndex) {
                    val nextActive = index < activeIndex
                    val lineColor = if (nextActive) SuccessColor else Color.Gray.copy(alpha = 0.3f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(lineColor)
                    )
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(4.dp))
    Row(modifier = Modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, step ->
            val isActive = index == activeIndex
            Text(
                text = step,
                fontSize = 9.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                color = if (isActive) SuccessColor else Color.Gray,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

// --- TAB 3: SYNC CENTER FEED ---
@Composable
fun SyncCenterView(viewModel: SellerViewModel, logs: List<SyncLog>) {
    var selectedFilter by remember { mutableStateOf("All") }
    val filteredLogs = if (selectedFilter == "All") logs else logs.filter { it.marketplace == selectedFilter }

    Column(modifier = Modifier.fillMaxSize()) {
        // Platform selection tags row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedFilter == "All",
                onClick = { selectedFilter = "All" },
                label = { Text("All Logs") }
            )
            FilterChip(
                selected = selectedFilter == "Myntra",
                onClick = { selectedFilter = "Myntra" },
                label = { Text("Myntra") }
            )
            FilterChip(
                selected = selectedFilter == "Ajio",
                onClick = { selectedFilter = "Ajio" },
                label = { Text("AJIO") }
            )
            FilterChip(
                selected = selectedFilter == "Amazon",
                onClick = { selectedFilter = "Amazon" },
                label = { Text("Amazon") }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Audit Trail Logs (${filteredLogs.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                "Clear Log Trail",
                color = DangerColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { viewModel.clearAllLogs() }
                    .testTag("clear_logs_button")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredLogs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No sync activity recorded.", fontWeight = FontWeight.Bold, color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredLogs) { log ->
                    SyncLogItem(log)
                }
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
fun SyncLogItem(log: SyncLog) {
    val dateText = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))

    val icon = when (log.action) {
        "New Order Received" -> Icons.Default.ShoppingCart
        "Order Processing", "Order Shipped" -> Icons.Default.LocalShipping
        "Stock Sync", "Low Stock Alert" -> Icons.Default.Inventory
        "AI Pricing Sync", "Algorithmic Pricing", "Auto Dynamic Pricing" -> Icons.Default.Bolt
        else -> Icons.Default.Sync
    }

    val iconColor = when (log.status) {
        "Success" -> SuccessColor
        "Alert", "Failed" -> DangerColor
        "Pending" -> WarningColor
        else -> InfoColor
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Indicator
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Log details
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(log.action, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(dateText, fontSize = 10.sp, color = Color.Gray)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    log.details,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

// --- DIALOG: ADD PRODUCT FORM ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductDialog(
    onDismiss: () -> Unit,
    onAdd: (sku: String, name: String, category: String, desc: String, price: Double, myntraStock: Int, ajioStock: Int, amazonStock: Int, imageUrl: String) -> Unit
) {
    var sku by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Apparel") }
    var desc by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var mStockText by remember { mutableStateOf("15") }
    var aStockText by remember { mutableStateOf("15") }
    var amStockText by remember { mutableStateOf("15") }
    var imageUrl by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Add Product Listing", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Register SKU and set initial cross-channel inventory", fontSize = 11.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(4.dp))
                }

                item {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text("Product SKU Code (e.g. TSH-BLK-M)") },
                        modifier = Modifier.fillMaxWidth().testTag("add_sku_field"),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Product Title / Name") },
                        modifier = Modifier.fillMaxWidth().testTag("add_name_field"),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Product Description") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }

                item {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Base Retail Price (₹)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text("Image URL (Unsplash/Web Link)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                // Platform specific starting stocks
                item {
                    Text("Initial Marketplace Stocks Allocation:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = mStockText,
                            onValueChange = { mStockText = it },
                            label = { Text("Myntra") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = aStockText,
                            onValueChange = { aStockText = it },
                            label = { Text("AJIO") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = amStockText,
                            onValueChange = { amStockText = it },
                            label = { Text("Amazon") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = {
                                if (sku.isNotBlank() && name.isNotBlank()) {
                                    val finalPrice = priceText.toDoubleOrNull() ?: 500.0
                                    val mS = mStockText.toIntOrNull() ?: 10
                                    val aS = aStockText.toIntOrNull() ?: 10
                                    val amS = amStockText.toIntOrNull() ?: 10
                                    onAdd(sku, name, category, desc, finalPrice, mS, aS, amS, imageUrl)
                                }
                            },
                            modifier = Modifier.testTag("confirm_add_product")
                        ) {
                            Text("Create & Publish")
                        }
                    }
                }
            }
        }
    }
}

// --- DIALOG: AI OPTIMIZE LISTING ---
@Composable
fun AIOptimizeDialog(
    product: Product,
    viewModel: SellerViewModel,
    onDismiss: () -> Unit,
    onApply: (newTitle: String, newDesc: String) -> Unit
) {
    val aiOptimizing by viewModel.aiOptimizing.collectAsStateWithLifecycle()

    var optimizedTitle by remember { mutableStateOf("") }
    var optimizedDesc by remember { mutableStateOf("") }
    var optimizedTags by remember { mutableStateOf(listOf<String>()) }
    var loadedOptimizedResult by remember { mutableStateOf(false) }

    // Trigger AI Optimization on Dialog Launch
    LaunchedEffect(Unit) {
        viewModel.optimizeListingWithAI(product.name, product.category, product.description) { result ->
            optimizedTitle = result.title
            optimizedDesc = result.description
            optimizedTags = result.tags
            loadedOptimizedResult = true
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = !aiOptimizing, dismissOnClickOutside = !aiOptimizing)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = InfoColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Catalog SEO Optimizer", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (aiOptimizing || !loadedOptimizedResult) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Gemini is curating high-impact fashion tags...", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text("Original Product Title:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Gray)
                            Text(product.name, fontSize = 13.sp)
                        }

                        item {
                            Text("AI Optimized Title (Myntra/AJIO standards):", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = InfoColor)
                            OutlinedTextField(
                                value = optimizedTitle,
                                onValueChange = { optimizedTitle = it },
                                modifier = Modifier.fillMaxWidth().testTag("ai_title_output"),
                                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                                singleLine = true
                            )
                        }

                        item {
                            Text("AI Optimized Bullet-Point Description:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = InfoColor)
                            OutlinedTextField(
                                value = optimizedDesc,
                                onValueChange = { optimizedDesc = it },
                                modifier = Modifier.fillMaxWidth().testTag("ai_description_output"),
                                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                minLines = 4
                            )
                        }

                        item {
                            Text("Generated Trend Tags:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                optimizedTags.forEach { tag ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            tag,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = { onApply(optimizedTitle, optimizedDesc) },
                            modifier = Modifier.testTag("apply_ai_optimized_listing")
                        ) {
                            Text("Apply AI Listing")
                        }
                    }
                }
            }
        }
    }
}
