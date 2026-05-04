package com.example.glint.data.model

import com.google.gson.annotations.SerializedName
import java.util.Locale

data class AuthRequest(
    val email: String,
    val password: String
)

data class AuthResponse(
    val token: String? = null,
    val message: String? = null
)

data class DeviceRegisterRequest(
    @SerializedName("fcmToken") val fcmToken: String
)

data class InventoryAmountRequest(
    val amount: Double
)

data class ApiMessageResponse(
    val message: String? = null
)

data class InventoryItem(
    @SerializedName(value = "product_key", alternate = ["id", "productId", "name"]) val productKey: String? = null,
    @SerializedName(value = "amount", alternate = ["quantity"]) val amount: Double? = null,
    @SerializedName("cached_product") val cachedProduct: Product? = null,
    @SerializedName("product_table_id") val productTableId: String? = null,
    @SerializedName("display_name") val displayNameApi: String? = null,
    @SerializedName("best_buy_price") val bestBuyPrice: String? = null,
    @SerializedName("best_sell_price") val bestSellPrice: String? = null
) {
    val resolvedProductKey: String
        get() = productKey ?: cachedProduct?.productKey ?: ""

    val displayName: String
        get() = cachedProduct?.displayName ?: displayNameApi ?: productKey ?: "Неизвестен продукт"

    val normalizedAmount: Double
        get() = amount ?: 0.0

    val resolvedBestSellPrice: String?
        get() = bestSellPrice ?: cachedProduct?.bestSellPrice ?: cachedProduct?.price ?: cachedProduct?.currentPrice

    val resolvedBestBuyPrice: String?
        get() = bestBuyPrice ?: cachedProduct?.bestBuyPrice ?: cachedProduct?.value

    val totalSellValue: Double?
        get() = resolvedBestSellPrice?.toComparablePriceOrNull()?.times(normalizedAmount)

    val totalBuyValue: Double?
        get() = resolvedBestBuyPrice?.toComparablePriceOrNull()?.times(normalizedAmount)

    val displayTotalSellValue: String
        get() = totalSellValue?.toDisplayBgn() ?: "Няма данни"

    val displayTotalBuyValue: String
        get() = totalBuyValue?.toDisplayBgn() ?: "Няма данни"
}

data class Product(
    val id: String, // Changed to String to handle both numeric and "1g-gold-bar" type IDs
    val name: String? = null,
    val title: String? = null,
    @SerializedName("display_name") val displayNameApi: String? = null,
    @SerializedName("product_key") val productKey: String? = null,
    @SerializedName("product_name") val productName: String? = null,
    @SerializedName("item_name") val itemName: String? = null,
    val label: String? = null,
    val exchange: String? = null,
    val symbol: String? = null,
    val price: String? = null,
    @SerializedName("current_price") val currentPrice: String? = null,
    val value: String? = null,
    val description: String? = null,
    val category: String? = null,
    @SerializedName("last_updated") val lastUpdated: String? = null,
    val history: List<PriceHistory>? = null
) {
    val displayName: String
        get() = displayNameApi ?: name ?: title ?: productName ?: itemName ?: label ?: productKey ?: exchange ?: symbol ?: description ?: "Продукт #$id"

    val displayPrice: String
        get() {
            val p = price ?: currentPrice ?: value ?: return "Няма данни"
            return if (p.contains("BGN", ignoreCase = true)) p else "$p BGN"
        }

    val bestSellPrice: String?
        get() {
            val historyCandidates = history.orEmpty().flatMap { entry ->
                entry.vendors.mapNotNull { it.sellPrice } + listOfNotNull(entry.price)
            }
            val directCandidates = listOfNotNull(price, currentPrice)
            return (historyCandidates + directCandidates).minComparablePrice()
        }

    val bestBuyPrice: String?
        get() {
            val historyCandidates = history.orEmpty().flatMap { entry ->
                entry.vendors.mapNotNull { it.buyPrice } + listOfNotNull(entry.value)
            }
            val directCandidates = listOfNotNull(value)
            return (historyCandidates + directCandidates).maxComparablePrice()
        }

    val displayBestSellPrice: String
        get() = bestSellPrice.formatBgnOrNa()

    val displayBestBuyPrice: String
        get() = bestBuyPrice.formatBgnOrNa()
}

data class ProductDetailsResponse(
    @SerializedName("product") val product: Product? = null,
    @SerializedName("product_history") val productHistory: List<ProductHistoryEntry>? = null
)

data class ProductHistoryEntry(
    val name: String? = null,
    @SerializedName("vendors_data") val vendorsData: Map<String, VendorData>? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class VendorData(
    @SerializedName("buy_price") val buyPrice: String? = null,
    @SerializedName("sell_price") val sellPrice: String? = null,
    val status: String? = null
)

fun ProductDetailsResponse.toProduct(): Product? {
    val baseProduct = product ?: return null
    val mappedHistory = productHistory.orEmpty().map { entry ->
        val vendors = entry.vendorsData.orEmpty()
            .toList()
            .sortedBy { (vendorName, _) -> vendorName }
            .map { (vendorName, vendorData) ->
                VendorPrice(
                    vendorName = vendorName,
                    buyPrice = vendorData.buyPrice,
                    sellPrice = vendorData.sellPrice,
                    status = vendorData.status
                )
            }

        PriceHistory(
            name = entry.name,
            timestamp = entry.createdAt,
            vendors = vendors,
            price = vendors.bestAvailableSellPrice(),
            value = vendors.bestAvailableBuyPrice()
        )
    }

    val historyBestSell = mappedHistory.mapNotNull { it.price }.minComparablePrice()
    val historyBestBuy = mappedHistory.mapNotNull { it.value }.maxComparablePrice()

    return baseProduct.copy(
        price = baseProduct.price ?: baseProduct.currentPrice ?: historyBestSell,
        value = baseProduct.value ?: historyBestBuy,
        lastUpdated = baseProduct.lastUpdated ?: mappedHistory.firstOrNull()?.timestamp,
        history = if (mappedHistory.isEmpty()) null else mappedHistory
    )
}

private fun List<VendorPrice>.bestAvailableSellPrice(): String? {
    val candidates = map { it.sellPrice }
    return candidates
        .mapNotNull { it?.toDoubleOrNull()?.let { numeric -> it to numeric } }
        .minByOrNull { (_, numeric) -> numeric }
        ?.first
}

private fun List<VendorPrice>.bestAvailableBuyPrice(): String? {
    val candidates = map { it.buyPrice }
    return candidates
        .mapNotNull { it?.toDoubleOrNull()?.let { numeric -> it to numeric } }
        .maxByOrNull { (_, numeric) -> numeric }
        ?.first
}

data class VendorPrice(
    val vendorName: String,
    val buyPrice: String? = null,
    val sellPrice: String? = null,
    val status: String? = null
) {
    val displayBuyPrice: String
        get() {
            val p = buyPrice ?: return "Няма данни"
            return if (p.contains("BGN", ignoreCase = true)) p else "$p BGN"
        }

    val displaySellPrice: String
        get() {
            val p = sellPrice ?: return "Няма данни"
            return if (p.contains("BGN", ignoreCase = true)) p else "$p BGN"
        }
}

data class PriceHistory(
    val name: String? = null,
    val timestamp: String? = null,
    val vendors: List<VendorPrice> = emptyList(),
    val price: String? = null,
    val value: String? = null
) {
    val displayPrice: String
        get() {
            val p = price ?: value ?: return "Няма данни"
            return if (p.contains("BGN", ignoreCase = true)) p else "$p BGN"
        }

    val displayValue: String
        get() = value.formatBgnOrNa()
}

private fun String?.formatBgnOrNa(): String {
    val p = this ?: return "Няма данни"
    return if (p.contains("BGN", ignoreCase = true)) p else "$p BGN"
}

private fun List<String>.minComparablePrice(): String? {
    return mapNotNull { raw -> raw.toComparablePriceOrNull()?.let { numeric -> raw to numeric } }
        .minByOrNull { (_, numeric) -> numeric }
        ?.first
}

private fun List<String>.maxComparablePrice(): String? {
    return mapNotNull { raw -> raw.toComparablePriceOrNull()?.let { numeric -> raw to numeric } }
        .maxByOrNull { (_, numeric) -> numeric }
        ?.first
}

private fun String.toComparablePriceOrNull(): Double? {
    val normalized = replace("BGN", "", ignoreCase = true)
        .replace(" ", "")
        .replace(",", ".")
    return normalized.toDoubleOrNull()
}

private fun Double.toDisplayBgn(): String = String.format(Locale.US, "%.2f BGN", this)

data class LastScrape(
    @SerializedName("last_scrape") val lastScrape: String? = null
)
