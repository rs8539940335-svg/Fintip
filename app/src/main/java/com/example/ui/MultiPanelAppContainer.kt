package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.Order
import com.example.data.Product
import com.example.data.SyncLog
import kotlin.math.roundToInt
import kotlin.random.Random


@Composable
fun MultiPanelAppContainer(viewModel: SellerViewModel) {
    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                ) {
                    // Title and Vibe Indicator
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (currentRole) {
                                    "ADMIN" -> Icons.Default.AdminPanelSettings
                                    "CUSTOMER" -> Icons.Default.LocalMall
                                    else -> Icons.Default.Storefront
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "OmniChannel Hub",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = 0.5.sp
                            )
                        }

                        // Role Tag & Optional Seller Refresh Button
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (currentRole == "SELLER") {
                                val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
                                IconButton(
                                    onClick = { viewModel.runDynamicPricingOptimization() },
                                    enabled = !isSyncing,
                                    modifier = Modifier.testTag("global_sync_button").size(36.dp)
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = "Manual sync channels",
                                            modifier = Modifier.size(20.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        when (currentRole) {
                                            "ADMIN" -> MaterialTheme.colorScheme.errorContainer
                                            "CUSTOMER" -> MaterialTheme.colorScheme.tertiaryContainer
                                            else -> MaterialTheme.colorScheme.primaryContainer
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = currentRole,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (currentRole) {
                                        "ADMIN" -> MaterialTheme.colorScheme.onErrorContainer
                                        "CUSTOMER" -> MaterialTheme.colorScheme.onTertiaryContainer
                                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            }
                        }
                    }

                    // Role Switcher Navigation Tabs
                    TabRow(
                        selectedTabIndex = when (currentRole) {
                            "ADMIN" -> 0
                            "SELLER" -> 1
                            else -> 2
                        },
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Tab(
                            selected = currentRole == "ADMIN",
                            onClick = { viewModel.setRole("ADMIN") },
                            modifier = Modifier.testTag("role_tab_admin")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Admin", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                        Tab(
                            selected = currentRole == "SELLER",
                            onClick = { viewModel.setRole("SELLER") },
                            modifier = Modifier.testTag("role_tab_seller")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Seller", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                        Tab(
                            selected = currentRole == "CUSTOMER",
                            onClick = { viewModel.setRole("CUSTOMER") },
                            modifier = Modifier.testTag("role_tab_customer")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocalMall, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Customer", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentRole) {
                "ADMIN" -> AdminPanelView(viewModel)
                "SELLER" -> DashboardScreen(viewModel = viewModel)
                "CUSTOMER" -> CustomerStorefrontView(viewModel)
            }
        }
    }
}

// ==========================================
// 👑 ADMIN PANEL VIEW
// ==========================================
@Composable
fun AdminPanelView(viewModel: SellerViewModel) {
    val myntraMarkup by viewModel.myntraMarkup.collectAsStateWithLifecycle()
    val ajioMarkup by viewModel.ajioMarkup.collectAsStateWithLifecycle()
    val amazonMarkup by viewModel.amazonMarkup.collectAsStateWithLifecycle()

    val myntraStatus by viewModel.myntraStatus.collectAsStateWithLifecycle()
    val ajioStatus by viewModel.ajioStatus.collectAsStateWithLifecycle()
    val amazonStatus by viewModel.amazonStatus.collectAsStateWithLifecycle()

    val simulationDelay by viewModel.orderSimulationDelaySeconds.collectAsStateWithLifecycle()
    val isSimulationPaused by viewModel.isSimulationPaused.collectAsStateWithLifecycle()

    val products by viewModel.products.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()

    var showAddMockProductDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Section
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Global Admin Dashboard",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Configure system variables, simulate network disruptions, and manage global database seed values.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // System Wide Metrics
        item {
            Text("System Health Metrics", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "Database Items",
                    value = "${products.size} Items",
                    icon = Icons.Default.Layers,
                    color = InfoColor
                )
                MetricMiniCard(
                    modifier = Modifier.weight(1f),
                    title = "Orders Lodged",
                    value = "${orders.size} Orders",
                    icon = Icons.Default.ShoppingCart,
                    color = SuccessColor
                )
            }
        }

        // Marketplace Sync Status (Disruption Simulator)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Channel Network Simulator", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Icon(Icons.Default.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        "Force live platform sync disruptions to test offline resilient systems.",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    HorizontalDivider()

                    Spacer(modifier = Modifier.height(12.dp))

                    ChannelStatusRow("Myntra", myntraStatus, onStatusChange = { viewModel.setChannelStatus("Myntra", it) })
                    Spacer(modifier = Modifier.height(12.dp))
                    ChannelStatusRow("AJIO", ajioStatus, onStatusChange = { viewModel.setChannelStatus("Ajio", it) })
                    Spacer(modifier = Modifier.height(12.dp))
                    ChannelStatusRow("Amazon", amazonStatus, onStatusChange = { viewModel.setChannelStatus("Amazon", it) })
                }
            }
        }

        // Markups and Commisson Setup
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Global Channel Markup Config", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        "Adjust base markups added dynamically to retail listings.",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    HorizontalDivider()

                    Spacer(modifier = Modifier.height(12.dp))

                    MarkupSlider("Myntra Pricing Premium", myntraMarkup, onValueChange = {
                        viewModel.updateMarkups(it, ajioMarkup, amazonMarkup)
                    })
                    Spacer(modifier = Modifier.height(12.dp))
                    MarkupSlider("AJIO Trends Markup", ajioMarkup, onValueChange = {
                        viewModel.updateMarkups(myntraMarkup, it, amazonMarkup)
                    })
                    Spacer(modifier = Modifier.height(12.dp))
                    MarkupSlider("Amazon Volume Pricing", amazonMarkup, onValueChange = {
                        viewModel.updateMarkups(myntraMarkup, ajioMarkup, it)
                    })
                }
            }
        }

        // Automatic Orders Simulator settings
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Background Order Simulator", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Icon(Icons.Default.Autorenew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isSimulationPaused) "Simulation is PAUSED" else "Simulation active: Order every $simulationDelay seconds",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSimulationPaused) DangerColor else SuccessColor
                        )
                        Switch(
                            checked = !isSimulationPaused,
                            onCheckedChange = { viewModel.setSimulationPaused(!it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SuccessColor,
                                checkedTrackColor = SuccessColor.copy(alpha = 0.4f)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Simulation Delay Interval: ${simulationDelay}s", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = simulationDelay.toFloat(),
                        onValueChange = { viewModel.setSimulationDelay(it.roundToInt()) },
                        valueRange = 5f..120f,
                        steps = 23
                    )
                }
            }
        }

        // Seed / Factory Reset Operations
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("System Controls & Diagnostics", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showAddMockProductDialog = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Seed Item", fontSize = 11.sp)
                        }

                        Button(
                            onClick = { viewModel.clearAllProducts() },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = DangerColor)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear DB", fontSize = 11.sp)
                        }

                        Button(
                            onClick = { viewModel.clearAllLogs() },
                            modifier = Modifier.weight(1.2f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
                        ) {
                            Icon(Icons.Default.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Logs", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    if (showAddMockProductDialog) {
        Dialog(onDismissRequest = { showAddMockProductDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                var sku by remember { mutableStateOf("SKU-MOD-${Random.nextInt(100, 999)}") }
                var name by remember { mutableStateOf("") }
                var category by remember { mutableStateOf("Apparel - Casual Wear") }
                var desc by remember { mutableStateOf("") }
                var priceStr by remember { mutableStateOf("") }
                var myntraS by remember { mutableStateOf("15") }
                var ajioS by remember { mutableStateOf("20") }
                var amazonS by remember { mutableStateOf("30") }

                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Seed New Product Asset", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("Product SKU") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = priceStr, onValueChange = { priceStr = it }, label = { Text("Base Price (₹)") }, modifier = Modifier.fillMaxWidth())

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = myntraS, onValueChange = { myntraS = it }, label = { Text("Myntra Stock") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ajioS, onValueChange = { ajioS = it }, label = { Text("AJIO Stock") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = amazonS, onValueChange = { amazonS = it }, label = { Text("Amazon Stock") }, modifier = Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddMockProductDialog = false }) { Text("Cancel") }
                        Button(onClick = {
                            val basePrice = priceStr.toDoubleOrNull() ?: 499.0
                            viewModel.seedProduct(
                                sku = sku,
                                name = name.ifBlank { "Exclusive Classic Hoodie" },
                                category = category,
                                description = desc.ifBlank { "Premium combed cotton with stylish design" },
                                basePrice = basePrice,
                                myntraStock = myntraS.toIntOrNull() ?: 10,
                                ajioStock = ajioS.toIntOrNull() ?: 15,
                                amazonStock = amazonS.toIntOrNull() ?: 20,
                                imageUrl = ""
                            )
                            showAddMockProductDialog = false
                        }) {
                            Text("Seed Now")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelStatusRow(channelName: String, currentStatus: String, onStatusChange: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        when (currentStatus) {
                            "Online" -> SuccessColor
                            "Degraded" -> WarningColor
                            else -> DangerColor
                        }
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(channelName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    text = "API Status: $currentStatus",
                    fontSize = 10.sp,
                    color = Color.Gray
                )
            }
        }

        // Toggle Status Pills
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Online", "Degraded", "Offline").forEach { status ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (currentStatus == status) {
                                when (status) {
                                    "Online" -> SuccessColor.copy(alpha = 0.2f)
                                    "Degraded" -> WarningColor.copy(alpha = 0.2f)
                                    else -> DangerColor.copy(alpha = 0.2f)
                                }
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            }
                        )
                        .border(
                            1.dp,
                            if (currentStatus == status) {
                                when (status) {
                                    "Online" -> SuccessColor
                                    "Degraded" -> WarningColor
                                    else -> DangerColor
                                }
                            } else Color.Transparent,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { onStatusChange(status) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = status,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (currentStatus == status) {
                            when (status) {
                                "Online" -> SuccessColor
                                "Degraded" -> WarningColor
                                else -> DangerColor
                            }
                        } else Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
fun MarkupSlider(title: String, currentValue: Double, onValueChange: (Double) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("+${String.format("%.1f", currentValue)}%", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = currentValue.toFloat(),
            onValueChange = { onValueChange(it.toDouble()) },
            valueRange = 0f..30f,
            steps = 29,
            modifier = Modifier.padding(vertical = 0.dp)
        )
    }
}

@Composable
fun MetricMiniCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, fontSize = 10.sp, color = Color.Gray)
                Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// ==========================================
// 🛍️ CUSTOMER STOREFRONT VIEW
// ==========================================
@Composable
fun CustomerStorefrontView(viewModel: SellerViewModel) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()

    var customerTab by remember { mutableStateOf(0) } // 0: Shop, 1: My Orders
    var selectedProductForDetail by remember { mutableStateOf<Product?>(null) }
    var selectedCategory by remember { mutableStateOf("All") }

    val categories = listOf("All") + products.map { it.category.substringBefore(" - ") }.distinct()

    Column(modifier = Modifier.fillMaxSize()) {
        // Customer Sub-Navigation Tabs
        TabRow(
            selectedTabIndex = customerTab,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(selected = customerTab == 0, onClick = { customerTab = 0 }) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Fashion Catalogue", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            Tab(selected = customerTab == 1, onClick = { customerTab = 1 }) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("My Orders", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        if (customerTab == 0) {
            // SHOP CATALOGUE VIEW
            Column(modifier = Modifier.fillMaxSize()) {
                // Summer Promotional Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(100.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFFFF4081), Color(0xFFFF80AB))
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(16.dp)
                    ) {
                        Text("Summer Collection Fest", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Compare real-time rates across Myntra, AJIO, & Amazon!", color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
                    }
                    Icon(
                        Icons.Default.LocalMall,
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 16.dp)
                            .size(60.dp),
                        tint = Color.White.copy(alpha = 0.2f)
                    )
                }

                // Category Scrollable Filter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = cat,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val filteredProducts = if (selectedCategory == "All") products
                else products.filter { it.category.startsWith(selectedCategory) }

                if (filteredProducts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Inbox, contentDescription = null, modifier = Modifier.size(50.dp), tint = Color.LightGray)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No catalog assets found", color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredProducts) { product ->
                            RetailProductGridItem(product = product, onClick = { selectedProductForDetail = product })
                        }
                    }
                }
            }
        } else {
            // MY ORDERS VIEW
            val guestOrders = orders.filter { it.customerName == "Retail Customer Guest" || it.customerName == "Customer Portal Guest" }

            if (guestOrders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null, modifier = Modifier.size(60.dp), tint = Color.LightGray)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("You haven't placed any orders yet.", fontWeight = FontWeight.Medium, color = Color.Gray)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Go to storefront tab to buy your favorite apparel!", fontSize = 12.sp, color = Color.LightGray)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(guestOrders) { order ->
                        RetailOrderCard(order = order)
                    }
                }
            }
        }
    }

    if (selectedProductForDetail != null) {
        val product = selectedProductForDetail!!
        RetailProductDetailDialog(
            product = product,
            viewModel = viewModel,
            onDismiss = { selectedProductForDetail = null }
        )
    }
}

@Composable
fun RetailProductGridItem(product: Product, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(product.imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
                contentScale = ContentScale.Crop
            )

            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = product.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(product.category, fontSize = 9.sp, color = Color.Gray)

                Spacer(modifier = Modifier.height(6.dp))

                // Lowest price indicator
                val lowestPrice = listOf(product.myntraPrice, product.ajioPrice, product.amazonPrice).minOrNull() ?: product.basePrice
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("From ₹${lowestPrice.roundToInt()}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(SuccessColor.copy(alpha = 0.15f))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("Best Price", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = SuccessColor)
                    }
                }
            }
        }
    }
}

@Composable
fun RetailProductDetailDialog(
    product: Product,
    viewModel: SellerViewModel,
    onDismiss: () -> Unit
) {
    val myntraStatus by viewModel.myntraStatus.collectAsStateWithLifecycle()
    val ajioStatus by viewModel.ajioStatus.collectAsStateWithLifecycle()
    val amazonStatus by viewModel.amazonStatus.collectAsStateWithLifecycle()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Product Header Image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(product.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Text(product.name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(product.category, fontSize = 11.sp, color = Color.Gray)
                Text(product.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                HorizontalDivider()

                Text("Dynamic Multi-Channel Price Comparison", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)

                // Platform Pricing comparison cards
                PlatformCheckoutCard(
                    platformName = "Myntra",
                    price = product.myntraPrice,
                    stock = product.myntraStock,
                    apiStatus = myntraStatus,
                    onBuyClick = {
                        viewModel.placeCustomerOrder(product, "Myntra", 1)
                        onDismiss()
                    }
                )

                PlatformCheckoutCard(
                    platformName = "AJIO",
                    price = product.ajioPrice,
                    stock = product.ajioStock,
                    apiStatus = ajioStatus,
                    onBuyClick = {
                        viewModel.placeCustomerOrder(product, "Ajio", 1)
                        onDismiss()
                    }
                )

                PlatformCheckoutCard(
                    platformName = "Amazon",
                    price = product.amazonPrice,
                    stock = product.amazonStock,
                    apiStatus = amazonStatus,
                    onBuyClick = {
                        viewModel.placeCustomerOrder(product, "Amazon", 1)
                        onDismiss()
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
fun PlatformCheckoutCard(
    platformName: String,
    price: Double,
    stock: Int,
    apiStatus: String,
    onBuyClick: () -> Unit
) {
    val isOffline = apiStatus == "Offline"
    val isOutOfStock = stock <= 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(platformName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isOffline -> DangerColor
                                    apiStatus == "Degraded" -> WarningColor
                                    else -> SuccessColor
                                }
                            )
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("₹${price.roundToInt()}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isOutOfStock -> "Sold Out"
                            stock < 5 -> "$stock left! (Hurry)"
                            else -> "In Stock ($stock)"
                        },
                        fontSize = 10.sp,
                        color = if (isOutOfStock || stock < 5) DangerColor else SuccessColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = onBuyClick,
                enabled = !isOffline && !isOutOfStock,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when (platformName) {
                        "Myntra" -> Color(0xFFFF4081)
                        "AJIO" -> Color(0xFF2196F3)
                        else -> Color(0xFFFF9800)
                    }
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text(
                    text = if (isOffline) "Offline" else if (isOutOfStock) "No Stock" else "Checkout",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun RetailOrderCard(order: Order) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(order.orderId, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Gray)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            when (order.status) {
                                "Pending" -> WarningColor.copy(alpha = 0.15f)
                                "Packed" -> InfoColor.copy(alpha = 0.15f)
                                "Shipped" -> MaterialTheme.colorScheme.primaryContainer
                                else -> SuccessColor.copy(alpha = 0.15f)
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = order.status,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (order.status) {
                            "Pending" -> WarningColor
                            "Packed" -> InfoColor
                            "Shipped" -> MaterialTheme.colorScheme.primary
                            else -> SuccessColor
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Body
            Text(order.productName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${order.quantity} unit(s) • via ${order.marketplace}", fontSize = 11.sp, color = Color.Gray)
                Text("Total Paid: ₹${order.price.roundToInt()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            // Logistics progress stepper
            Text("Shipping Progress Status", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val currentStep = when (order.status) {
                    "Pending" -> 0
                    "Packed" -> 1
                    "Shipped" -> 2
                    "Delivered" -> 3
                    else -> 0
                }

                listOf("Pending", "Packed", "Shipped", "Delivered").forEachIndexed { index, label ->
                    val isActive = index <= currentStep
                    val isCompleted = index < currentStep

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCompleted) SuccessColor
                                    else if (isActive) MaterialTheme.colorScheme.primary
                                    else Color.LightGray.copy(alpha = 0.4f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCompleted) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(10.dp), tint = Color.White)
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isActive) Color.White else Color.Gray)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            fontSize = 8.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isActive) MaterialTheme.colorScheme.onSurface else Color.LightGray
                        )
                    }
                }
            }
        }
    }
}
