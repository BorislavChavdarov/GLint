package com.example.glint.data.repository

import com.example.glint.data.model.*
import com.example.glint.data.remote.GlintApi
import com.google.gson.JsonElement
import retrofit2.Response

class GlintRepository(private val api: GlintApi) {

    suspend fun login(request: AuthRequest): Response<AuthResponse> = api.login(request)
    
    suspend fun register(request: AuthRequest): Response<AuthResponse> = api.register(request)

    suspend fun registerDevice(token: String, request: DeviceRegisterRequest): Response<ApiMessageResponse> =
        api.registerDevice(token, request)

    suspend fun getProducts(): Response<List<Product>> = api.getProducts()

    suspend fun getProductDetails(id: String): Response<ProductDetailsResponse> = api.getProductDetails(id)

    suspend fun getInventory(token: String): Response<JsonElement> = api.getInventory(token)

    suspend fun getInventoryItem(token: String, productKey: String): Response<JsonElement> =
        api.getInventoryItem(token, productKey)

    suspend fun addInventoryItem(token: String, productKey: String, request: InventoryAmountRequest): Response<ApiMessageResponse> =
        api.addInventoryItem(token, productKey, request)

    suspend fun deleteInventoryItem(token: String, productKey: String): Response<ApiMessageResponse> =
        api.deleteInventoryItem(token, productKey)

    suspend fun getLastScrape(): Response<LastScrape> = api.getLastScrape()
}
