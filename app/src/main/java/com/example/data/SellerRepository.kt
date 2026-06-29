package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class SellerRepository(private val db: AppDatabase) {
    val products: Flow<List<Product>> = db.productDao().getAllProducts()
    val orders: Flow<List<Order>> = db.orderDao().getAllOrders()
    val logs: Flow<List<SyncLog>> = db.syncLogDao().getAllLogs()

    suspend fun getProductById(id: Int): Product? = db.productDao().getProductById(id)
    suspend fun getProductBySku(sku: String): Product? = db.productDao().getProductBySku(sku)

    suspend fun insertProduct(product: Product): Long = db.productDao().insertProduct(product)
    suspend fun updateProduct(product: Product) = db.productDao().updateProduct(product)
    suspend fun deleteProduct(product: Product) = db.productDao().deleteProduct(product)

    suspend fun insertOrder(order: Order): Long = db.orderDao().insertOrder(order)
    suspend fun updateOrder(order: Order) = db.orderDao().updateOrder(order)
    suspend fun deleteOrderById(id: Int) = db.orderDao().deleteOrderById(id)

    suspend fun insertLog(log: SyncLog): Long = db.syncLogDao().insertLog(log)
    suspend fun clearLogs() = db.syncLogDao().clearLogs()

    suspend fun populateMockDataIfEmpty() {
        val currentProducts = db.productDao().getAllProducts().first()
        if (currentProducts.isEmpty()) {
            // Mock Products
            val initialProducts = listOf(
                Product(
                    sku = "TSH-OVR-BLK-M",
                    name = "Premium Oversized Black Cotton T-Shirt",
                    category = "Apparel - Men's Wear",
                    description = "100% premium heavy-weight cotton oversized tee with drop shoulder design. Perfect for casual wear.",
                    basePrice = 899.0,
                    myntraPrice = 899.0,
                    ajioPrice = 849.0,
                    amazonPrice = 899.0,
                    myntraStock = 45,
                    ajioStock = 30,
                    amazonStock = 60,
                    imageUrl = "https://images.unsplash.com/photo-1521572267360-ee0c2909d518?w=500&q=80",
                    autoPricingEnabled = true
                ),
                Product(
                    sku = "DRS-FLR-RED-S",
                    name = "Summer Floral Print Maxi Dress",
                    category = "Apparel - Women's Wear",
                    description = "A flowing, lightweight floral printed georgette dress with a flared hem and elasticated waist.",
                    basePrice = 1499.0,
                    myntraPrice = 1499.0,
                    ajioPrice = 1399.0,
                    amazonPrice = 1499.0,
                    myntraStock = 12,
                    ajioStock = 15,
                    amazonStock = 8,
                    imageUrl = "https://images.unsplash.com/photo-1595777457583-95e059d581b8?w=500&q=80",
                    autoPricingEnabled = true
                ),
                Product(
                    sku = "SNK-SPRT-WHT-10",
                    name = "AeroPace Retro Sport Sneakers",
                    category = "Footwear",
                    description = "Chunky retro style sneakers with shock-absorbing soles and breathable mesh lining. Excellent comfort.",
                    basePrice = 2999.0,
                    myntraPrice = 2999.0,
                    ajioPrice = 2899.0,
                    amazonPrice = 2999.0,
                    myntraStock = 5, // Low stock!
                    ajioStock = 7,
                    amazonStock = 12,
                    imageUrl = "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=500&q=80",
                    autoPricingEnabled = false
                ),
                Product(
                    sku = "BAG-LTHR-BRW",
                    name = "Rustic Craft Genuine Leather Tote Bag",
                    category = "Accessories",
                    description = "Handcrafted genuine leather shoulder bag with a spacious interior compartment, heavy-duty brass zippers, and vintage tan finish.",
                    basePrice = 2499.0,
                    myntraPrice = 2499.0,
                    ajioPrice = 2599.0,
                    amazonPrice = 2399.0,
                    myntraStock = 18,
                    ajioStock = 14,
                    amazonStock = 20,
                    imageUrl = "https://images.unsplash.com/photo-1584917865442-de89df76afd3?w=500&q=80",
                    autoPricingEnabled = true
                ),
                Product(
                    sku = "DEN-JKT-BLU-L",
                    name = "Vintage Wash Rugged Denim Jacket",
                    category = "Apparel - Men's Wear",
                    description = "Classic denim trucker jacket with button closures and side welt pockets. Heavily faded wash for a retro aesthetic.",
                    basePrice = 1999.0,
                    myntraPrice = 1999.0,
                    ajioPrice = 1899.0,
                    amazonPrice = 1999.0,
                    myntraStock = 22,
                    ajioStock = 25,
                    amazonStock = 15,
                    imageUrl = "https://images.unsplash.com/photo-1576995853123-5a10305d93c0?w=500&q=80",
                    autoPricingEnabled = false
                )
            )

            for (p in initialProducts) {
                db.productDao().insertProduct(p)
            }

            // Mock Orders
            val initialOrders = listOf(
                Order(
                    orderId = "ORD-MYN-9843",
                    marketplace = "Myntra",
                    sku = "TSH-OVR-BLK-M",
                    productName = "Premium Oversized Black Cotton T-Shirt",
                    quantity = 2,
                    price = 1798.0,
                    customerName = "Rohan Sharma",
                    status = "Pending",
                    trackingId = ""
                ),
                Order(
                    orderId = "ORD-AJI-5612",
                    marketplace = "Ajio",
                    sku = "DRS-FLR-RED-S",
                    productName = "Summer Floral Print Maxi Dress",
                    quantity = 1,
                    price = 1399.0,
                    customerName = "Priya Patel",
                    status = "Packed",
                    trackingId = "TRK-AJI-82371"
                ),
                Order(
                    orderId = "ORD-AMZ-7734",
                    marketplace = "Amazon",
                    sku = "SNK-SPRT-WHT-10",
                    productName = "AeroPace Retro Sport Sneakers",
                    quantity = 1,
                    price = 2999.0,
                    customerName = "Anish Kumar",
                    status = "Shipped",
                    trackingId = "TRK-AMZ-44910"
                ),
                Order(
                    orderId = "ORD-MYN-1049",
                    marketplace = "Myntra",
                    sku = "BAG-LTHR-BRW",
                    productName = "Rustic Craft Genuine Leather Tote Bag",
                    quantity = 1,
                    price = 2499.0,
                    customerName = "Simran Kaur",
                    status = "Pending",
                    trackingId = ""
                ),
                Order(
                    orderId = "ORD-AJI-1102",
                    marketplace = "Ajio",
                    sku = "TSH-OVR-BLK-M",
                    productName = "Premium Oversized Black Cotton T-Shirt",
                    quantity = 1,
                    price = 849.0,
                    customerName = "Vikram Singh",
                    status = "Delivered",
                    trackingId = "TRK-AJI-90124"
                )
            )

            for (o in initialOrders) {
                db.orderDao().insertOrder(o)
            }

            // Mock Logs
            val initialLogs = listOf(
                SyncLog(
                    action = "System Startup",
                    details = "OmniSeller synchronization daemon successfully started. Connected to Myntra, Ajio, and Amazon REST gateways.",
                    marketplace = "All",
                    status = "Success"
                ),
                SyncLog(
                    action = "Stock Sync",
                    details = "Synchronized stock levels for 5 active SKUs across platforms. Total pool size: 300 units.",
                    marketplace = "All",
                    status = "Success"
                ),
                SyncLog(
                    action = "Dynamic Pricing",
                    details = "AI Engine updated price of DRS-FLR-RED-S to ₹1399 on Ajio based on competitor listing analysis.",
                    marketplace = "Ajio",
                    status = "Success"
                ),
                SyncLog(
                    action = "Stock Warning",
                    details = "SKU SNK-SPRT-WHT-10 is below threshold of 10 on Myntra (5 units) and Ajio (7 units). Adjusting pricing strategy.",
                    marketplace = "All",
                    status = "Alert"
                )
            )

            for (l in initialLogs) {
                db.syncLogDao().insertLog(l)
            }
        }
    }
}
