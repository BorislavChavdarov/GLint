package com.example.glint.ui.viewmodel

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.glint.R
import com.example.glint.data.model.AuthRequest
import com.example.glint.data.model.InventoryAmountRequest
import com.example.glint.data.model.InventoryItem
import com.example.glint.data.model.Product
import com.example.glint.data.model.toProduct
import com.example.glint.data.remote.RetrofitClient
import com.example.glint.data.repository.GlintRepository
import com.example.glint.notifications.AuthSessionStore
import com.example.glint.notifications.NotificationRegistrationManager
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Locale

sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}

class GlintViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GlintRepository(RetrofitClient.getClient())
    private val gson = Gson()
    private val appContext = application.applicationContext
    private var authToken: String? = AuthSessionStore.getAuthToken(appContext)

    private val _loginState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val loginState: StateFlow<UiState<String>> = _loginState

    private val _productsState = MutableStateFlow<UiState<List<Product>>>(UiState.Idle)
    val productsState: StateFlow<UiState<List<Product>>> = _productsState

    private val _selectedProductState = MutableStateFlow<UiState<Product>>(UiState.Idle)
    val selectedProductState: StateFlow<UiState<Product>> = _selectedProductState

    private val _inventoryState = MutableStateFlow<UiState<List<InventoryItem>>>(UiState.Idle)
    val inventoryState: StateFlow<UiState<List<InventoryItem>>> = _inventoryState

    private val _inventoryActionState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val inventoryActionState: StateFlow<UiState<String>> = _inventoryActionState

    private val _compareProductsState = MutableStateFlow<UiState<List<Product>>>(UiState.Idle)
    val compareProductsState: StateFlow<UiState<List<Product>>> = _compareProductsState

    init {
        authToken?.takeIf { it.isNotBlank() }?.let { savedToken ->
            NotificationRegistrationManager.registerCurrentDevice(appContext, savedToken, repository)
        }
    }

    fun logout() {
        authToken = null
        AuthSessionStore.clearAuthToken(appContext)
        _loginState.value = UiState.Idle
        _productsState.value = UiState.Idle
        _selectedProductState.value = UiState.Idle
        _inventoryState.value = UiState.Idle
        _inventoryActionState.value = UiState.Idle
        _compareProductsState.value = UiState.Idle
    }

    fun clearAuthState() {
        _loginState.value = UiState.Idle
    }

    fun clearInventoryActionState() {
        _inventoryActionState.value = UiState.Idle
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            val normalizedEmail = email.trim()
            if (!isValidEmail(normalizedEmail)) {
                _loginState.value = UiState.Error(appContext.getString(R.string.error_valid_email))
                return@launch
            }
            if (password.length < 8) {
                _loginState.value = UiState.Error(appContext.getString(R.string.error_password_min))
                return@launch
            }

            _loginState.value = UiState.Loading
            try {
                val response = repository.login(AuthRequest(normalizedEmail, password))
                val token = response.body()?.token
                if (response.isSuccessful && token != null) {
                    authToken = token
                    AuthSessionStore.saveAuthToken(appContext, token)
                    _loginState.value = UiState.Success(token)
                    registerDeviceForNotifications(token)
                } else {
                    _loginState.value = UiState.Error(
                        parseApiError(
                            response.code(),
                            response.errorBody()?.string(),
                            appContext.getString(R.string.error_login_failed)
                        )
                    )
                }
            } catch (e: Exception) {
                _loginState.value = UiState.Error(appContext.getString(R.string.error_network))
            }
        }
    }

    fun register(email: String, password: String) {
        viewModelScope.launch {
            val normalizedEmail = email.trim()
            if (!isValidEmail(normalizedEmail)) {
                _loginState.value = UiState.Error(appContext.getString(R.string.error_valid_email))
                return@launch
            }
            if (password.length < 8) {
                _loginState.value = UiState.Error(appContext.getString(R.string.error_password_min))
                return@launch
            }

            _loginState.value = UiState.Loading
            try {
                val response = repository.register(AuthRequest(normalizedEmail, password))
                if (response.isSuccessful) {
                    login(normalizedEmail, password)
                } else {
                    _loginState.value = UiState.Error(
                        parseApiError(
                            response.code(),
                            response.errorBody()?.string(),
                            appContext.getString(R.string.error_registration_failed)
                        )
                    )
                }
            } catch (e: Exception) {
                _loginState.value = UiState.Error(appContext.getString(R.string.error_network))
            }
        }
    }

    fun getProducts() {
        viewModelScope.launch {
            _productsState.value = UiState.Loading
            try {
                val response = repository.getProducts()
                if (response.isSuccessful) {
                    val products = response.body()?.filterNotNull() ?: emptyList()
                    _productsState.value = UiState.Success(products)
                } else {
                    _productsState.value = UiState.Error(appContext.getString(R.string.error_fetch_products, response.code()))
                }
            } catch (e: Exception) {
                _productsState.value = UiState.Error(appContext.getString(R.string.error_network))
            }
        }
    }

    fun getProductDetails(id: String) {
        viewModelScope.launch {
            _selectedProductState.value = UiState.Loading
            try {
                val response = repository.getProductDetails(id)
                val body = response.body()?.toProduct()
                if (response.isSuccessful && body != null) {
                    _selectedProductState.value = UiState.Success(body)
                } else {
                    _selectedProductState.value = UiState.Error(appContext.getString(R.string.error_fetch_product_details))
                }
            } catch (e: Exception) {
                _selectedProductState.value = UiState.Error(appContext.getString(R.string.error_network))
            }
        }
    }

    fun loadCompareProducts(ids: List<String>) {
        viewModelScope.launch {
            _compareProductsState.value = UiState.Loading
            try {
                val products = ids.mapNotNull { id ->
                    runCatching { repository.getProductDetails(id) }
                        .getOrNull()
                        ?.takeIf { it.isSuccessful }
                        ?.body()
                        ?.toProduct()
                }
                _compareProductsState.value = UiState.Success(products)
            } catch (e: Exception) {
                _compareProductsState.value = UiState.Error(appContext.getString(R.string.error_network))
            }
        }
    }

    fun getInventory() {
        viewModelScope.launch {
            val authHeader = bearerOrNull()
            if (authHeader == null) {
                _inventoryState.value = UiState.Error(appContext.getString(R.string.error_login_required))
                return@launch
            }

            _inventoryState.value = UiState.Loading
            try {
                val response = repository.getInventory(authHeader)
                if (response.isSuccessful) {
                    val baseItems = parseInventoryItems(response.body())
                    _inventoryState.value = UiState.Success(enrichInventoryItems(authHeader, baseItems))
                } else {
                    _inventoryState.value = UiState.Error(
                        parseApiError(
                            response.code(),
                            response.errorBody()?.string(),
                            appContext.getString(R.string.error_inventory_fetch_failed)
                        )
                    )
                }
            } catch (e: Exception) {
                _inventoryState.value = UiState.Error(appContext.getString(R.string.error_network))
            }
        }
    }

    fun addToInventory(productKey: String, amount: Double) {
        viewModelScope.launch {
            val authHeader = bearerOrNull()
            if (authHeader == null) {
                _inventoryActionState.value = UiState.Error(appContext.getString(R.string.error_login_required))
                return@launch
            }
            if (productKey.isBlank()) {
                _inventoryActionState.value = UiState.Error(appContext.getString(R.string.error_cannot_add_product))
                return@launch
            }
            if (amount <= 0.0) {
                _inventoryActionState.value = UiState.Error(appContext.getString(R.string.error_amount_positive))
                return@launch
            }

            _inventoryActionState.value = UiState.Loading
            try {
                val response = repository.addInventoryItem(authHeader, productKey, InventoryAmountRequest(amount))
                if (response.isSuccessful) {
                    _inventoryActionState.value = UiState.Success(response.body()?.message ?: appContext.getString(R.string.inventory_added))
                    getInventory()
                } else {
                    _inventoryActionState.value = UiState.Error(
                        parseApiError(
                            response.code(),
                            response.errorBody()?.string(),
                            appContext.getString(R.string.error_inventory_add_failed)
                        )
                    )
                }
            } catch (e: Exception) {
                _inventoryActionState.value = UiState.Error(appContext.getString(R.string.error_network))
            }
        }
    }

    fun removeFromInventory(productKey: String) {
        viewModelScope.launch {
            val authHeader = bearerOrNull()
            if (authHeader == null) {
                _inventoryActionState.value = UiState.Error(appContext.getString(R.string.error_login_required))
                return@launch
            }
            if (productKey.isBlank()) {
                _inventoryActionState.value = UiState.Error(appContext.getString(R.string.error_invalid_inventory_item))
                return@launch
            }

            _inventoryActionState.value = UiState.Loading
            try {
                val response = repository.deleteInventoryItem(authHeader, productKey)
                if (response.isSuccessful) {
                    _inventoryActionState.value = UiState.Success(response.body()?.message ?: appContext.getString(R.string.inventory_removed))
                    getInventory()
                } else {
                    _inventoryActionState.value = UiState.Error(
                        parseApiError(
                            response.code(),
                            response.errorBody()?.string(),
                            appContext.getString(R.string.error_inventory_remove_failed)
                        )
                    )
                }
            } catch (e: Exception) {
                _inventoryActionState.value = UiState.Error(appContext.getString(R.string.error_network))
            }
        }
    }

    private fun registerDeviceForNotifications(token: String) {
        NotificationRegistrationManager.registerCurrentDevice(appContext, token, repository)
    }

    private fun parseInventoryItems(payload: JsonElement?): List<InventoryItem> {
        if (payload == null || payload.isJsonNull) return emptyList()

        fun parseItem(item: JsonObject): InventoryItem {
            val key = item.getAny("product_key", "productKey", "id", "product_id", "name")?.asStringOrNull()
            val amount = item.getAny("amount", "quantity")?.asDoubleOrNull()
            val tableId = item.getAny("product_table_id", "productTableId")?.asStringOrNull()
            return InventoryItem(productKey = key, amount = amount, productTableId = tableId)
        }

        return try {
            when {
                payload.isJsonArray -> payload.asJsonArray
                    .mapNotNull { it.asJsonObjectOrNull() }
                    .map(::parseItem)

                payload.isJsonObject -> {
                    val obj = payload.asJsonObject
                    val itemsElement = obj.getAny("inventory", "items", "data")
                    if (itemsElement != null && itemsElement.isJsonArray) {
                        itemsElement.asJsonArray
                            .mapNotNull { it.asJsonObjectOrNull() }
                            .map(::parseItem)
                    } else {
                        emptyList()
                    }
                }

                else -> emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun enrichInventoryItems(authHeader: String, baseItems: List<InventoryItem>): List<InventoryItem> {
        return baseItems.map { baseItem ->
            val key = baseItem.resolvedProductKey
            if (key.isBlank()) {
                baseItem
            } else {
                // Also fetch inventory-specific item details for display name / amount
                val detailed = runCatching {
                    repository.getInventoryItem(authHeader, key)
                }.getOrNull()

                val detailedItem = if (detailed?.isSuccessful == true) {
                    parseInventoryItemDetails(detailed.body())
                } else {
                    null
                }

                // products/{id} expects numeric IDs on this backend, so prefer product_table_id.
                val detailsId = detailedItem?.productTableId
                    ?: baseItem.productTableId
                    ?: key

                val productDetails = runCatching {
                    repository.getProductDetails(detailsId)
                }.getOrNull()?.takeIf { it.isSuccessful }?.body()?.toProduct()

                val bestSell = productDetails?.bestSellPrice
                    ?: detailedItem?.bestSellPrice
                    ?: detailedItem?.cachedProduct?.bestSellPrice
                    ?: detailedItem?.cachedProduct?.price
                    ?: detailedItem?.cachedProduct?.currentPrice
                    ?: baseItem.bestSellPrice
                    ?: baseItem.cachedProduct?.bestSellPrice
                    ?: baseItem.cachedProduct?.price
                    ?: baseItem.cachedProduct?.currentPrice

                val bestBuy = productDetails?.bestBuyPrice
                    ?: detailedItem?.bestBuyPrice
                    ?: detailedItem?.cachedProduct?.bestBuyPrice
                    ?: detailedItem?.cachedProduct?.value
                    ?: baseItem.bestBuyPrice
                    ?: baseItem.cachedProduct?.bestBuyPrice
                    ?: baseItem.cachedProduct?.value

                val displayName = detailedItem?.displayNameApi
                    ?: productDetails?.displayName
                    ?: baseItem.displayNameApi

                baseItem.copy(
                    productKey = baseItem.productKey ?: detailedItem?.productKey,
                    cachedProduct = productDetails ?: detailedItem?.cachedProduct ?: baseItem.cachedProduct,
                    productTableId = detailedItem?.productTableId ?: baseItem.productTableId,
                    displayNameApi = displayName,
                    bestBuyPrice = bestBuy,
                    bestSellPrice = bestSell
                )
            }
        }
    }

    private fun parseInventoryItemDetails(payload: JsonElement?): InventoryItem? {
        if (payload == null || payload.isJsonNull) return null

        return try {
            when {
                payload.isJsonObject -> {
                    val obj = payload.asJsonObject
                        val inner = obj.getAny("item", "inventory_item") ?: obj

                    if (inner.isJsonObject && inner.asJsonObject.has("cached_product")) {
                        val detailedObj = inner.asJsonObject
                        val cached = detailedObj.getAny("cached_product", "cachedProduct")?.asJsonObjectOrNull()
                        val productKey = detailedObj.getAny("product_key", "productKey")?.asStringOrNull()
                            ?: cached?.getAny("product_key", "productKey")?.asStringOrNull()
                            ?: cached?.getAny("name")?.asStringOrNull()
                        val productId = productKey
                            ?: detailedObj.getAny("product_table_id", "productTableId")?.asStringOrNull()
                            ?: ""

                        val vendors = cached
                            ?.getAny("vendors_data", "vendorsData", "vendors")
                            ?.asJsonObjectOrNull()
                            ?.entrySet()
                            .orEmpty()

                        val directSell = listOfNotNull(
                            detailedObj.getAny("best_sell_price", "bestSellPrice")?.asComparablePriceOrNull(),
                            detailedObj.getAny("sell_price", "sellPrice")?.asComparablePriceOrNull(),
                            detailedObj.getAny("price", "current_price", "currentPrice")?.asComparablePriceOrNull(),
                            cached?.getAny("best_sell_price", "bestSellPrice")?.asComparablePriceOrNull(),
                            cached?.getAny("sell_price", "sellPrice")?.asComparablePriceOrNull(),
                            cached?.getAny("current_price", "currentPrice", "price")?.asComparablePriceOrNull()
                        ).minOrNull()

                        val directBuy = listOfNotNull(
                            detailedObj.getAny("best_buy_price", "bestBuyPrice")?.asComparablePriceOrNull(),
                            detailedObj.getAny("buy_price", "buyPrice")?.asComparablePriceOrNull(),
                            detailedObj.getAny("value")?.asComparablePriceOrNull(),
                            cached?.getAny("best_buy_price", "bestBuyPrice")?.asComparablePriceOrNull(),
                            cached?.getAny("buy_price", "buyPrice")?.asComparablePriceOrNull(),
                            cached?.getAny("value")?.asComparablePriceOrNull()
                        ).maxOrNull()

                        val bestSell = vendors
                            .mapNotNull { (_, value) -> value.asJsonObjectOrNull()?.getAny("sell_price", "sellPrice")?.asComparablePriceOrNull() }
                            .minOrNull()
                            ?: directSell

                        val bestBuy = vendors
                            .mapNotNull { (_, value) -> value.asJsonObjectOrNull()?.getAny("buy_price", "buyPrice")?.asComparablePriceOrNull() }
                            .maxOrNull()
                            ?: directBuy

                        val displayName = vendors
                            .asSequence()
                            .mapNotNull { (_, value) -> value.asJsonObjectOrNull()?.getAny("original_title", "originalTitle", "title", "name")?.asStringOrNull() }
                            .firstOrNull()
                            ?: cached?.getAny("display_name", "displayName", "title", "name")?.asStringOrNull()

                        InventoryItem(
                            productKey = productKey,
                            cachedProduct = Product(
                                id = productId,
                                name = cached?.getAny("name")?.asStringOrNull(),
                                title = cached?.getAny("title")?.asStringOrNull(),
                                displayNameApi = displayName,
                                productKey = productKey,
                                price = bestSell?.toPlainPriceString(),
                                currentPrice = bestSell?.toPlainPriceString(),
                                value = bestBuy?.toPlainPriceString()
                            ),
                            productTableId = detailedObj.getAny("product_table_id", "productTableId")?.asStringOrNull(),
                            displayNameApi = displayName,
                            bestBuyPrice = bestBuy?.toPlainPriceString(),
                            bestSellPrice = bestSell?.toPlainPriceString()
                        )
                    } else {
                        gson.fromJson(inner, InventoryItem::class.java)
                    }
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun JsonElement.asJsonObjectOrNull() = if (isJsonObject) asJsonObject else null

    private fun JsonObject.getAny(vararg keys: String): JsonElement? {
        for (key in keys) {
            if (has(key) && !get(key).isJsonNull) return get(key)
        }
        return null
    }

    private fun JsonElement.asStringOrNull(): String? {
        return runCatching {
            when {
                isJsonNull -> null
                asJsonPrimitive.isString -> asString
                asJsonPrimitive.isNumber -> asNumber.toString()
                else -> null
            }
        }.getOrNull()
    }

    private fun JsonElement.asDoubleOrNull(): Double? {
        return runCatching {
            when {
                isJsonNull -> null
                asJsonPrimitive.isNumber -> asDouble
                asJsonPrimitive.isString -> asString.toDoubleOrNull()
                else -> null
            }
        }.getOrNull()
    }

    private fun JsonElement.asComparablePriceOrNull(): Double? {
        return runCatching {
            when {
                isJsonNull -> null
                asJsonPrimitive.isNumber -> asDouble
                asJsonPrimitive.isString -> asString
                    .replace("BGN", "", ignoreCase = true)
                    .replace("лв.", "", ignoreCase = true)
                    .replace("лв", "", ignoreCase = true)
                    .replace(" ", "")
                    .replace("\u00A0", "")
                    .replace(",", ".")
                    .toDoubleOrNull()
                else -> null
            }
        }.getOrNull()
    }

    private fun Double.toPlainPriceString(): String = String.format(Locale.US, "%.2f", this)

    private fun bearerOrNull(): String? = authToken?.let { "Bearer $it" }

    private fun isValidEmail(email: String): Boolean {
        return email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    private fun parseApiError(code: Int, errorBody: String?, fallbackLabel: String): String {
        return appContext.getString(R.string.error_fallback_http, fallbackLabel, code)
    }
}
