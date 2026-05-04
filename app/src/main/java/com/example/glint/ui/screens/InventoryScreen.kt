package com.example.glint.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.GetContent
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.glint.R
import com.example.glint.data.local.ReceiptStore
import com.example.glint.data.model.InventoryItem
import com.example.glint.ui.components.EmptyStateCard
import com.example.glint.ui.components.MetricCard
import com.example.glint.ui.viewmodel.GlintViewModel
import com.example.glint.ui.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(viewModel: GlintViewModel, onBack: () -> Unit) {
    val inventoryState by viewModel.inventoryState.collectAsState()
    val inventoryActionState by viewModel.inventoryActionState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.getInventory()
    }

    LaunchedEffect(inventoryActionState) {
        when (val state = inventoryActionState) {
            is UiState.Success -> {
                snackbarHostState.showSnackbar(state.data)
                viewModel.clearInventoryActionState()
            }
            is UiState.Error -> {
                snackbarHostState.showSnackbar(state.message)
                viewModel.clearInventoryActionState()
            }
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f)
                    )
                )
            )
    ) {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.inventory)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                )
            }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (val state = inventoryState) {
                    is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    is UiState.Success -> {
                        val items = state.data
                        if (items.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                                EmptyStateCard(
                                    title = stringResource(R.string.inventory_empty_title),
                                    message = stringResource(R.string.inventory_empty_message)
                                )
                            }
                        } else {
                            val totalSell = items.sumOf { it.totalSellValue ?: 0.0 }
                            val totalBuy = items.sumOf { it.totalBuyValue ?: 0.0 }

                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(30.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(20.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = stringResource(R.string.inventory_highlight_title),
                                                        style = MaterialTheme.typography.headlineSmall
                                                    )
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = stringResource(R.string.inventory_highlight_subtitle),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Image(
                                                    painter = painterResource(R.drawable.ic_gold_stack),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(70.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                MetricCard(
                                                    label = stringResource(R.string.inventory_total_sell),
                                                    value = toDisplayBgn(totalSell),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                MetricCard(
                                                    label = stringResource(R.string.inventory_total_buy),
                                                    value = toDisplayBgn(totalBuy),
                                                    modifier = Modifier.weight(1f),
                                                    accent = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                        }
                                    }
                                }

                                items(items) { item ->
                                    InventoryItemCard(
                                        item = item,
                                        isRemoving = inventoryActionState is UiState.Loading,
                                        onRemoveClick = {
                                            viewModel.removeFromInventory(item.resolvedProductKey)
                                        }
                                    )
                                }
                                item { Spacer(modifier = Modifier.height(18.dp)) }
                            }
                        }
                    }
                    is UiState.Error -> Text(
                        text = state.message,
                        modifier = Modifier.padding(16.dp).align(Alignment.Center),
                        color = MaterialTheme.colorScheme.error
                    )
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun InventoryItemCard(item: InventoryItem, isRemoving: Boolean, onRemoveClick: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val productKey = item.resolvedProductKey
    var receiptPath by remember(productKey) { mutableStateOf(ReceiptStore.getReceiptPath(context, productKey)) }
    var showSourceDialog by remember { mutableStateOf(false) }
    var showFullScreenImage by remember { mutableStateOf(false) }
    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(TakePicture()) { success ->
        if (success) {
            pendingPhotoFile?.absolutePath?.let { path ->
                ReceiptStore.saveReceiptPath(context, productKey, path)
                receiptPath = path
            }
        }
        pendingPhotoFile = null
    }

    val pickImageLauncher = rememberLauncherForActivityResult(GetContent()) { uri ->
        uri?.let {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val destFile = ReceiptStore.createReceiptFile(context, productKey)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    withContext(Dispatchers.Main) {
                        ReceiptStore.saveReceiptPath(context, productKey, destFile.absolutePath)
                        receiptPath = destFile.absolutePath
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        if (granted) {
            val photoFile = ReceiptStore.createReceiptFile(context, productKey)
            pendingPhotoFile = photoFile
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            takePictureLauncher.launch(uri)
        }
    }

    fun launchCamera() {
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPermission) {
            val photoFile = ReceiptStore.createReceiptFile(context, productKey)
            pendingPhotoFile = photoFile
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            title = { Text(stringResource(R.string.receipt_add_title)) },
            text = {
                Column {
                    TextButton(onClick = {
                        showSourceDialog = false
                        launchCamera()
                    }) { Text(stringResource(R.string.receipt_take_photo)) }
                    TextButton(onClick = {
                        showSourceDialog = false
                        pickImageLauncher.launch("image/*")
                    }) { Text(stringResource(R.string.receipt_choose_gallery)) }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSourceDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showFullScreenImage && receiptPath != null) {
        Dialog(
            onDismissRequest = { showFullScreenImage = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { showFullScreenImage = false }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(
                        model = File(receiptPath!!),
                        contentDescription = stringResource(R.string.receipt_image_description),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { showFullScreenImage = false }) {
                            Text(stringResource(R.string.receipt_close))
                        }
                        OutlinedButton(
                            onClick = {
                                showFullScreenImage = false
                                ReceiptStore.deleteReceipt(context, productKey)
                                receiptPath = null
                            }
                        ) {
                            Text(stringResource(R.string.receipt_remove), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = item.displayName, style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "${stringResource(R.string.amount)}: ${formatAmount(item.normalizedAmount)}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Image(
                    painter = painterResource(R.drawable.ic_gold_stack),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    label = stringResource(R.string.best_sell_price),
                    value = item.resolvedBestSellPrice ?: stringResource(R.string.no_data),
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = stringResource(R.string.best_buy_price),
                    value = item.resolvedBestBuyPrice ?: stringResource(R.string.no_data),
                    modifier = Modifier.weight(1f),
                    accent = MaterialTheme.colorScheme.tertiary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "${stringResource(R.string.total_sell_value)}: ${item.displayTotalSellValue}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${stringResource(R.string.total_buy_value)}: ${item.displayTotalBuyValue}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (receiptPath != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.receipt_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                AsyncImage(
                    model = File(receiptPath!!),
                    contentDescription = stringResource(R.string.receipt_image_description),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showFullScreenImage = true },
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showSourceDialog = true }) {
                    Text(if (receiptPath != null) stringResource(R.string.receipt_change) else stringResource(R.string.receipt_add))
                }
                Button(
                    onClick = onRemoveClick,
                    enabled = !isRemoving && productKey.isNotBlank(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(stringResource(R.string.remove_from_inventory))
                }
            }
        }
    }
}

private fun toDisplayBgn(value: Double): String = String.format(Locale.US, "%.2f BGN", value)

private fun formatAmount(amount: Double): String {
    return if (amount % 1.0 == 0.0) amount.toInt().toString() else String.format(Locale.US, "%.2f", amount)
}
