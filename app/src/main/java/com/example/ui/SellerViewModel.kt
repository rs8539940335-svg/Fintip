package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppDatabase
import com.example.data.GeminiClient
import com.example.data.OptimizedListing
import com.example.data.PricingStrategy
import com.example.data.Order
import com.example.data.Product
import com.example.data.SellerRepository
import com.example.data.SyncLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

class SellerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: SellerRepository

    val products: StateFlow<List<Product>>
    val orders: StateFlow<List<Order>>
    val logs: StateFlow<List<SyncLog>>

    // UI Configuration States
    private val _currentTab = MutableStateFlow(0) // 0: Dashboard, 1: Inventory, 2: Orders, 3: Sync Center
    val currentTab = _currentTab.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing = _isSyncing.asStateFlow()

    private val _isAutoPricingEnabled = MutableStateFlow(true)
    val isAutoPricingEnabled = _isAutoPricingEnabled.asStateFlow()

    private val _isAutoFulfillmentEnabled = MutableStateFlow(true)
    val isAutoFulfillmentEnabled = _isAutoFulfillmentEnabled.asStateFlow()

    private val _aiOptimizing = MutableStateFlow(false)
    val aiOptimizing = _aiOptimizing.asStateFlow()

    private val _apiWarningMessage = MutableStateFlow<String?>(null)
    val apiWarningMessage = _apiWarningMessage.asStateFlow()

    // NEW Multi-Panel States
    private val _currentRole = MutableStateFlow("SELLER") // "ADMIN", "SELLER", "CUSTOMER"
    val currentRole = _currentRole.asStateFlow()

    private val _myntraMarkup = MutableStateFlow(12.0)
    val myntraMarkup = _myntraMarkup.asStateFlow()

    private val _ajioMarkup = MutableStateFlow(6.0)
    val ajioMarkup = _ajioMarkup.asStateFlow()

    private val _amazonMarkup = MutableStateFlow(2.0)
    val amazonMarkup = _amazonMarkup.asStateFlow()

    private val _myntraStatus = MutableStateFlow("Online") // "Online", "Degraded", "Offline"
    val myntraStatus = _myntraStatus.asStateFlow()

    private val _ajioStatus = MutableStateFlow("Online")
    val ajioStatus = _ajioStatus.asStateFlow()

    private val _amazonStatus = MutableStateFlow("Online")
    val amazonStatus = _amazonStatus.asStateFlow()

    private val _orderSimulationDelaySeconds = MutableStateFlow(45)
    val orderSimulationDelaySeconds = _orderSimulationDelaySeconds.asStateFlow()

    private val _isSimulationPaused = MutableStateFlow(false)
    val isSimulationPaused = _isSimulationPaused.asStateFlow()

    fun setRole(role: String) {
        _currentRole.value = role
    }

    fun updateMarkups(myntra: Double, ajio: Double, amazon: Double) {
        _myntraMarkup.value = myntra
        _ajioMarkup.value = ajio
        _amazonMarkup.value = amazon
        viewModelScope.launch {
            logSyncActivity("Admin Config", "Global marketplace markups set: Myntra ${myntra}%, Ajio ${ajio}%, Amazon ${amazon}%.", "All", "Success")
        }
    }

    fun setChannelStatus(channel: String, status: String) {
        when (channel) {
            "Myntra" -> _myntraStatus.value = status
            "Ajio" -> _ajioStatus.value = status
            "Amazon" -> _amazonStatus.value = status
        }
        viewModelScope.launch {
            logSyncActivity("Admin Action", "$channel sync channel set to $status.", channel, "Success")
        }
    }

    fun setSimulationDelay(seconds: Int) {
        _orderSimulationDelaySeconds.value = seconds
    }

    fun setSimulationPaused(paused: Boolean) {
        _isSimulationPaused.value = paused
        viewModelScope.launch {
            logSyncActivity("Admin Action", "Automated customer orders simulation ${if (paused) "PAUSED" else "RESUMED"}.", "All", "Success")
        }
    }

    fun seedProduct(
        sku: String,
        name: String,
        category: String,
        description: String,
        basePrice: Double,
        myntraStock: Int,
        ajioStock: Int,
        amazonStock: Int,
        imageUrl: String
    ) {
        addProduct(sku, name, category, description, basePrice, myntraStock, ajioStock, amazonStock, imageUrl)
    }

    fun clearAllProducts() {
        viewModelScope.launch {
            val all = products.value
            for (p in all) {
                repository.deleteProduct(p)
            }
            logSyncActivity("Admin Action", "Global inventory cleared by Administrator.", "All", "Success")
        }
    }

    fun placeCustomerOrder(product: Product, platform: String, quantity: Int) {
        viewModelScope.launch {
            val status = when (platform) {
                "Myntra" -> _myntraStatus.value
                "Ajio" -> _ajioStatus.value
                "Amazon" -> _amazonStatus.value
                else -> "Online"
            }

            if (status == "Offline") {
                logSyncActivity(
                    "Order Rejected",
                    "Failed to place customer order on $platform because channel API is OFFLINE.",
                    platform,
                    "Failed"
                )
                return@launch
            }

            val singlePrice = when (platform) {
                "Myntra" -> product.myntraPrice
                "Ajio" -> product.ajioPrice
                else -> product.amazonPrice
            }
            val finalPrice = singlePrice * quantity

            val currentStock = when (platform) {
                "Myntra" -> product.myntraStock
                "Ajio" -> product.ajioStock
                "Amazon" -> product.amazonStock
                else -> 0
            }

            if (currentStock < quantity) {
                logSyncActivity(
                    "Order Rejected",
                    "Customer order for ${product.name} on $platform failed due to Insufficient Stock ($currentStock unit(s) available).",
                    platform,
                    "Failed"
                )
                return@launch
            }

            // Deduct stock immediately to show real-time checkout effect
            val updatedProduct = when (platform) {
                "Myntra" -> product.copy(myntraStock = product.myntraStock - quantity)
                "Ajio" -> product.copy(ajioStock = product.ajioStock - quantity)
                else -> product.copy(amazonStock = product.amazonStock - quantity)
            }
            repository.updateProduct(updatedProduct)

            val newOrder = Order(
                orderId = "ORD-RETAIL-${platform.take(3).uppercase()}-${Random.nextInt(1000, 9999)}",
                marketplace = platform,
                sku = product.sku,
                productName = product.name,
                quantity = quantity,
                price = finalPrice,
                customerName = "Retail Customer Guest",
                status = "Pending"
            )
            repository.insertOrder(newOrder)

            logSyncActivity(
                "Order Created",
                "New storefront order ${newOrder.orderId} placed for $quantity x ${product.name} on $platform. Price: ₹$finalPrice.",
                platform,
                "Success"
            )
        }
    }

    init {
        val database = AppDatabase.getDatabase(application)
        repository = SellerRepository(database)
        products = repository.products.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        orders = repository.orders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        logs = repository.logs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        // Initialize mock data
        viewModelScope.launch {
            repository.populateMockDataIfEmpty()
            startAutomationDaemons()
            checkGeminiApiKey()
        }
    }

    fun setTab(index: Int) {
        _currentTab.value = index
    }

    private fun checkGeminiApiKey() {
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            _apiWarningMessage.value = "Gemini API Key is missing or using placeholder. Setup key in Secrets panel for live AI pricing and listing generation."
        } else {
            _apiWarningMessage.value = null
        }
    }

    // --- Product Actions ---
    fun addProduct(
        sku: String,
        name: String,
        category: String,
        description: String,
        basePrice: Double,
        myntraStock: Int,
        ajioStock: Int,
        amazonStock: Int,
        imageUrl: String
    ) {
        viewModelScope.launch {
            val product = Product(
                sku = sku,
                name = name,
                category = category,
                description = description,
                basePrice = basePrice,
                myntraPrice = basePrice,
                ajioPrice = basePrice,
                amazonPrice = basePrice,
                myntraStock = myntraStock,
                ajioStock = ajioStock,
                amazonStock = amazonStock,
                imageUrl = imageUrl.ifBlank { "https://images.unsplash.com/photo-1523381210434-271e8be1f52b?w=500&q=80" },
                autoPricingEnabled = true
            )
            repository.insertProduct(product)
            logSyncActivity("Product Created", "SKU $sku added to inventory. Initiating marketplace sync.", "All", "Success")
            simulateMarketplacePublish(product)
        }
    }

    fun updateProductStock(sku: String, myntraStock: Int, ajioStock: Int, amazonStock: Int) {
        viewModelScope.launch {
            val existing = repository.getProductBySku(sku)
            if (existing != null) {
                val updated = existing.copy(
                    myntraStock = myntraStock,
                    ajioStock = ajioStock,
                    amazonStock = amazonStock
                )
                repository.updateProduct(updated)
                logSyncActivity(
                    "Stock Sync",
                    "Stock updated for $sku. Myntra: $myntraStock, Ajio: $ajioStock, Amazon: $amazonStock.",
                    "All",
                    "Success"
                )
            }
        }
    }

    fun toggleAutoPricing(productId: Int, enabled: Boolean) {
        viewModelScope.launch {
            val existing = repository.getProductById(productId)
            if (existing != null) {
                repository.updateProduct(existing.copy(autoPricingEnabled = enabled))
                logSyncActivity(
                    "Pricing Config",
                    "Dynamic pricing ${if (enabled) "enabled" else "disabled"} for SKU ${existing.sku}.",
                    "All",
                    "Success"
                )
            }
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            logSyncActivity("Product Removed", "SKU ${product.sku} deleted. Marketplace listings deactivated.", "All", "Success")
        }
    }

    // --- Dynamic Pricing Engine ---
    fun runDynamicPricingOptimization() {
        viewModelScope.launch {
            _isSyncing.value = true
            logSyncActivity("Manual Sync", "Initiating global marketplace inventory & price optimization.", "All", "Pending")
            delay(1500) // Visual progress feedback

            val allProducts = products.value
            for (p in allProducts) {
                if (p.autoPricingEnabled) {
                    val aiResult = GeminiClient.generatePricingStrategy(p.name, p.category, p.basePrice, p.totalStock)
                    if (aiResult != null) {
                        // AI-driven pricing update
                        val updated = p.copy(
                            myntraPrice = aiResult.myntraPrice,
                            ajioPrice = aiResult.ajioPrice,
                            amazonPrice = aiResult.amazonPrice
                        )
                        repository.updateProduct(updated)
                        logSyncActivity(
                            "AI Pricing Sync",
                            "Optimized SKU ${p.sku}: Myntra ₹${aiResult.myntraPrice}, Ajio ₹${aiResult.ajioPrice}, Amazon ₹${aiResult.amazonPrice}. ${aiResult.rationale}",
                            "All",
                            "Success"
                        )
                    } else {
                        // High-fidelity algorithmic backup pricing rules
                        val updated = calculateAlgorithmicPricing(p)
                        repository.updateProduct(updated)
                        logSyncActivity(
                            "Algorithmic Pricing",
                            "Dynamic adjust for ${p.sku} based on inventory metrics (Total stock: ${p.totalStock} units).",
                            "All",
                            "Success"
                        )
                    }
                }
            }
            _isSyncing.value = false
            logSyncActivity("Manual Sync", "All marketplace pricing channels successfully synchronized.", "All", "Success")
        }
    }

    private fun calculateAlgorithmicPricing(p: Product): Product {
        // Scarcity/Velocity pricing rules:
        // Case 1: Low Stock Alert (< 10 units total) - Raise price on premium channel (Myntra) to maximize margin, lower slightly on volume (Amazon)
        // Case 2: High Stock (> 50 units) - Provide discount to clear stock.
        // Case 3: Standard fluctuation to simulate live market competition
        val total = p.totalStock
        val deltaMyntra: Double
        val deltaAjio: Double
        val deltaAmazon: Double

        when {
            total < 10 -> {
                deltaMyntra = p.basePrice * 0.10 // +10%
                deltaAjio = p.basePrice * 0.05   // +5%
                deltaAmazon = 0.0                // Keep base
            }
            total > 50 -> {
                deltaMyntra = -p.basePrice * 0.05 // -5%
                deltaAjio = -p.basePrice * 0.08   // -8%
                deltaAmazon = -p.basePrice * 0.10 // -10%
            }
            else -> {
                // Simulate small daily fluctuation
                deltaMyntra = Random.nextInt(-15, 15).toDouble()
                deltaAjio = Random.nextInt(-20, 10).toDouble()
                deltaAmazon = Random.nextInt(-10, 20).toDouble()
            }
        }

        val baseMyntra = p.basePrice * (1.0 + _myntraMarkup.value / 100.0)
        val baseAjio = p.basePrice * (1.0 + _ajioMarkup.value / 100.0)
        val baseAmazon = p.basePrice * (1.0 + _amazonMarkup.value / 100.0)

        return p.copy(
            myntraPrice = Math.max(baseMyntra * 0.7, baseMyntra + deltaMyntra),
            ajioPrice = Math.max(baseAjio * 0.7, baseAjio + deltaAjio),
            amazonPrice = Math.max(baseAmazon * 0.7, baseAmazon + deltaAmazon)
        )
    }

    // --- Order & Fulfillment Automation ---
    fun toggleAutoFulfillment(enabled: Boolean) {
        _isAutoFulfillmentEnabled.value = enabled
        viewModelScope.launch {
            logSyncActivity(
                "Fulfillment Config",
                "Automated order fulfillment daemon has been ${if (enabled) "activated" else "paused"}.",
                "All",
                "Success"
            )
        }
    }

    fun toggleAutoPricingGlobal(enabled: Boolean) {
        _isAutoPricingEnabled.value = enabled
        viewModelScope.launch {
            logSyncActivity(
                "Pricing Config",
                "Periodic dynamic pricing engine has been ${if (enabled) "activated" else "paused"}.",
                "All",
                "Success"
            )
        }
    }

    fun processOrderFulfillment(order: Order) {
        viewModelScope.launch {
            when (order.status) {
                "Pending" -> {
                    // Move to Packed
                    val updated = order.copy(
                        status = "Packed",
                        trackingId = "TRK-${order.marketplace.take(3).uppercase()}-${Random.nextInt(10000, 99999)}"
                    )
                    repository.updateOrder(updated)
                    logSyncActivity(
                        "Order Processing",
                        "Order ${order.orderId} from ${order.marketplace} is PACKED. Invoice generated.",
                        order.marketplace,
                        "Success"
                    )
                }
                "Packed" -> {
                    // Ship order and decrement stock
                    val updated = order.copy(status = "Shipped")
                    repository.updateOrder(updated)

                    // Decrement stock in the specific marketplace database
                    val product = repository.getProductBySku(order.sku)
                    if (product != null) {
                        val newProduct = when (order.marketplace) {
                            "Myntra" -> product.copy(myntraStock = Math.max(0, product.myntraStock - order.quantity))
                            "Ajio" -> product.copy(ajioStock = Math.max(0, product.ajioStock - order.quantity))
                            "Amazon" -> product.copy(amazonStock = Math.max(0, product.amazonStock - order.quantity))
                            else -> product
                        }
                        repository.updateProduct(newProduct)

                        logSyncActivity(
                            "Order Shipped",
                            "Order ${order.orderId} dispatched via logistics. Stock synchronized across other marketplaces.",
                            order.marketplace,
                            "Success"
                        )

                        // Check low stock warning
                        if (newProduct.totalStock < 8) {
                            logSyncActivity(
                                "Low Stock Alert",
                                "SKU ${newProduct.sku} is running low (${newProduct.totalStock} left). Auto-raising margins.",
                                "All",
                                "Alert"
                            )
                        }
                    }
                }
                "Shipped" -> {
                    // Transition to Delivered
                    val updated = order.copy(status = "Delivered")
                    repository.updateOrder(updated)
                    logSyncActivity(
                        "Order Delivered",
                        "Order ${order.orderId} successfully delivered to buyer.",
                        order.marketplace,
                        "Success"
                    )
                }
            }
        }
    }

    fun processAllPendingOrders() {
        viewModelScope.launch {
            _isSyncing.value = true
            logSyncActivity("Automation", "Running automated fulfillment pipeline for all pending orders.", "All", "Pending")
            delay(1500)

            val pendingList = orders.value.filter { it.status == "Pending" }
            if (pendingList.isEmpty()) {
                logSyncActivity("Automation", "Fulfillment check: No pending orders found.", "All", "Success")
            } else {
                for (order in pendingList) {
                    processOrderFulfillment(order)
                    delay(300) // Visual staging effect
                }
                logSyncActivity("Automation", "Fulfillment check completed. processed ${pendingList.size} orders.", "All", "Success")
            }
            _isSyncing.value = false
        }
    }

    // --- AI Product Listing Optimizer Tool ---
    fun optimizeListingWithAI(
        name: String,
        category: String,
        description: String,
        onResult: (OptimizedListing) -> Unit
    ) {
        viewModelScope.launch {
            _aiOptimizing.value = true
            val response = GeminiClient.generateOptimizedDescription(name, category, description)
            if (response != null) {
                onResult(response)
                logSyncActivity("AI Catalog", "Optimized catalog details for product '$name' using Gemini AI.", "All", "Success")
            } else {
                // Return high-quality offline optimized listing as backup
                val mockOptimized = OptimizedListing(
                    title = "[AI Optimized] " + name.take(30) + " Classic",
                    description = "$description\n\n⭐ Trend Highlights:\n• Premium design curated for modern aesthetics.\n• Premium finish and ultra-durable premium-feel materials.\n• Synced perfectly across multi-channel retail platforms.",
                    tags = listOf("curated", "premium", "trending", category.substringAfter(" - ").lowercase())
                )
                delay(1500) // Slower simulation for natural feel
                onResult(mockOptimized)
                logSyncActivity("Catalog Optimize", "Catalog item optimized using local fashion SEO heuristics.", "All", "Success")
            }
            _aiOptimizing.value = false
        }
    }

    // --- Helper Sync Logger ---
    fun logSyncActivity(action: String, details: String, marketplace: String, status: String) {
        viewModelScope.launch {
            val log = SyncLog(
                action = action,
                details = details,
                marketplace = marketplace,
                status = status
            )
            repository.insertLog(log)
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    // --- Background Daemon Simulator ---
    private fun startAutomationDaemons() {
        // 1. Daemon for periodic price changes
        viewModelScope.launch {
            while (true) {
                delay(40000) // Every 40 seconds
                if (_isAutoPricingEnabled.value) {
                    val allProducts = products.value.filter { it.autoPricingEnabled }
                    if (allProducts.isNotEmpty()) {
                        val luckyProduct = allProducts.random()
                        val updated = calculateAlgorithmicPricing(luckyProduct)
                        repository.updateProduct(updated)
                        logSyncActivity(
                            "Auto Dynamic Pricing",
                            "Dynamic pricing adjusted for SKU ${luckyProduct.sku} (Total stock: ${luckyProduct.totalStock} units). Synchronized to AJIO, Myntra, Amazon.",
                            "All",
                            "Success"
                        )
                    }
                }
            }
        }

        // 2. Daemon for automatic pending order simulation
        viewModelScope.launch {
            while (true) {
                val delayTime = _orderSimulationDelaySeconds.value * 1000L
                delay(delayTime)
                if (!_isSimulationPaused.value) {
                    simulateNewIncomingOrder()
                }
            }
        }

        // 3. Daemon for auto-fulfillment
        viewModelScope.launch {
            while (true) {
                delay(25000) // Every 25 seconds, check and fulfill if auto-fulfillment is enabled
                if (_isAutoFulfillmentEnabled.value) {
                    val pending = orders.value.firstOrNull { it.status == "Pending" }
                    if (pending != null) {
                        processOrderFulfillment(pending)
                    }
                }
            }
        }
    }

    private suspend fun simulateNewIncomingOrder() {
        val currentProducts = products.value
        if (currentProducts.isNotEmpty()) {
            val product = currentProducts.random()
            val platforms = listOf("Myntra", "Ajio", "Amazon")
            val platform = platforms.random()

            // Check if status is Offline
            val status = when (platform) {
                "Myntra" -> _myntraStatus.value
                "Ajio" -> _ajioStatus.value
                "Amazon" -> _amazonStatus.value
                else -> "Online"
            }
            if (status == "Offline") {
                logSyncActivity(
                    "Incoming Order Blocked",
                    "A potential incoming order on $platform was blocked because channel API is manually set to OFFLINE by Admin.",
                    platform,
                    "Failed"
                )
                return
            }
            val quantity = Random.nextInt(1, 3)
            val price = when (platform) {
                "Myntra" -> product.myntraPrice
                "Ajio" -> product.ajioPrice
                else -> product.amazonPrice
            } * quantity

            val customers = listOf(
                "Rajesh Malhotra", "Meera Sen", "Karan Johar", "Sneha Roy",
                "Arjun Mehta", "Kriti Sanon", "Aditya Roy", "Deepika P"
            )
            val newOrder = Order(
                orderId = "ORD-${platform.take(3).uppercase()}-${Random.nextInt(1000, 9999)}",
                marketplace = platform,
                sku = product.sku,
                productName = product.name,
                quantity = quantity,
                price = price,
                customerName = customers.random(),
                status = "Pending"
            )
            repository.insertOrder(newOrder)
            logSyncActivity(
                "New Order Received",
                "Incoming order ${newOrder.orderId} for $quantity x ${product.name} received on $platform.",
                platform,
                "Success"
            )
        }
    }

    private suspend fun simulateMarketplacePublish(product: Product) {
        delay(1000)
        logSyncActivity(
            "Marketplace Sync",
            "Listing published successfully to Myntra. Live Price: ₹${product.myntraPrice}.",
            "Myntra",
            "Success"
        )
        delay(400)
        logSyncActivity(
            "Marketplace Sync",
            "Listing published successfully to AJIO. Live Price: ₹${product.ajioPrice}.",
            "Ajio",
            "Success"
        )
        delay(400)
        logSyncActivity(
            "Marketplace Sync",
            "Listing published successfully to Amazon. Live Price: ₹${product.amazonPrice}.",
            "Amazon",
            "Success"
        )
    }
}
