package com.example.glint.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.glint.R
import com.example.glint.data.model.Product
import com.example.glint.ui.viewmodel.GlintViewModel
import com.example.glint.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComparisonScreen(viewModel: GlintViewModel, productIds: List<String>, onBack: () -> Unit) {
    val compareProductsState by viewModel.compareProductsState.collectAsState()

    LaunchedEffect(productIds) {
        viewModel.loadCompareProducts(productIds)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.comparison)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val state = compareProductsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = state.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val compareList = state.data
                    if (compareList.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.comparison_no_products))
                        }
                    } else {
                        LazyColumn(modifier = Modifier.padding(16.dp)) {
                            items(compareList) { product ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = product.displayName,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = product.category ?: "",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(R.string.comparison_sell, product.displayBestSellPrice),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = stringResource(R.string.comparison_buy, product.displayBestBuyPrice),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                        Text(
                                            text = product.displayPrice,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(24.dp))
                                val cheapestProduct: Product? = compareList
                                    .mapNotNull { product: Product ->
                                        val raw = product.bestSellPrice
                                            ?: product.price
                                            ?: product.currentPrice
                                            ?: product.value
                                        val numeric: Double = parsePriceToDouble(raw) ?: return@mapNotNull null
                                        Pair(product, numeric)
                                    }
                                    .minByOrNull { pair: Pair<Product, Double> -> pair.second }
                                    ?.first

                                if (cheapestProduct != null) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(text = stringResource(R.string.comparison_best_deal), style = MaterialTheme.typography.titleLarge)
                                            Text(text = cheapestProduct.displayName, style = MaterialTheme.typography.bodyLarge)
                                            Text(
                                                text = stringResource(R.string.comparison_best_sell_price, cheapestProduct.displayBestSellPrice),
                                                style = MaterialTheme.typography.headlineMedium
                                            )
                                            Text(
                                                text = stringResource(R.string.comparison_best_buy_price, cheapestProduct.displayBestBuyPrice),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

private fun parsePriceToDouble(rawPrice: String?): Double? {
    if (rawPrice.isNullOrBlank()) return null
    return rawPrice
        .replace("BGN", "", ignoreCase = true)
        .replace("лв.", "", ignoreCase = true)
        .replace(" ", "")
        .replace(",", ".")
        .trim()
        .toDoubleOrNull()
}

