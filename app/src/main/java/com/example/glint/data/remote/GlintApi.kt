package com.example.glint.data.remote

import com.example.glint.data.model.*
import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.*

interface GlintApi {
    @GET("test")
    suspend fun testHealth(): Response<Unit>

    @GET("last_scrape")
    suspend fun getLastScrape(): Response<LastScrape>

    @POST("auth/register")
    suspend fun register(@Body request: AuthRequest): Response<AuthResponse>

    @POST("auth/login")
    suspend fun login(@Body request: AuthRequest): Response<AuthResponse>

    @POST("auth/devices/register")
    suspend fun registerDevice(
        @Header("Authorization") token: String,
        @Body request: DeviceRegisterRequest
    ): Response<ApiMessageResponse>

    @GET("products")
    suspend fun getProducts(): Response<List<Product>>

    @GET("products/{id}")
    suspend fun getProductDetails(@Path("id") id: String): Response<ProductDetailsResponse>

    @GET("inventory")
    suspend fun getInventory(@Header("Authorization") token: String): Response<JsonElement>

    @GET("inventory/{id}")
    suspend fun getInventoryItem(@Header("Authorization") token: String, @Path("id") id: String): Response<JsonElement>

    @POST("inventory/add/{id}")
    suspend fun addInventoryItem(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body request: InventoryAmountRequest
    ): Response<ApiMessageResponse>

    @DELETE("inventory/delete/{id}")
    suspend fun deleteInventoryItem(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Response<ApiMessageResponse>

    companion object {
        const val BASE_URL = "http://10.0.2.2:3000/"
    }
}
