package com.baonko.app.ui.home

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.baonko.app.model.AppColorPalette
import com.baonko.app.model.BaonEntry
import com.baonko.app.model.calculateBalance
import com.baonko.app.model.formatBaonAmount
import com.baonko.app.model.isPhpCurrency
import com.baonko.app.model.normalizeAmount
import com.baonko.app.model.sampleBaonEntries
import com.baonko.app.ui.components.BaonMoneyGraphic
import com.baonko.app.ui.components.EntryDialog
import com.baonko.app.ui.theme.BaonKoTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Stateful Home Screen backed by Room via HomeViewModel.
 * All added baon and purchases are saved offline on the device.
 */
@Composable
fun HomeScreen(
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.provideFactory(LocalContext.current)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var dialogModeIsAddition by rememberSaveable { mutableStateOf<Boolean?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var activeSnackbarJob by remember { mutableStateOf<Job?>(null) }
    val pendingDeleteIds = remember { mutableSetOf<Long>() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshTodayDate()
    }

    if (!uiState.isLoaded) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                HomeTopAppBar(onSettingsClick = onSettingsClick)
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
        return
    }

    HomeScreenContent(
        userName = uiState.userName,
        currencyLabel = uiState.currencyLabel,
        dailyBalance = uiState.dailyBalance,
        entries = uiState.todayEntries,
        snackbarHostState = snackbarHostState,
        onSettingsClick = onSettingsClick,
        onAddBaonClick = { dialogModeIsAddition = true },
        onDeductPurchaseClick = { dialogModeIsAddition = false },
        modifier = modifier,
        currencySymbol = uiState.currencySymbol,
        carriedOverAmount = uiState.carriedOverAmount,
        onDeleteEntry = { entry ->
            if (pendingDeleteIds.add(entry.id)) {
                viewModel.deleteEntry(entry.id)
                activeSnackbarJob?.cancel()
                snackbarHostState.currentSnackbarData?.dismiss()
                activeSnackbarJob = coroutineScope.launch {
                    try {
                        val result = snackbarHostState.showSnackbar(
                            message = "Entry deleted",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.restoreEntry(entry)
                        }
                    } finally {
                        pendingDeleteIds.remove(entry.id)
                    }
                }
            }
        }
    )

    dialogModeIsAddition?.let { isAddition ->
        EntryDialog(
            isAddition = isAddition,
            currencyLabel = uiState.currencyLabel,
            onDismiss = { dialogModeIsAddition = null },
            onSave = { amount, note ->
                viewModel.addEntry(
                    amount = amount,
                    note = note,
                    isAddition = isAddition
                )
                dialogModeIsAddition = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenContent(
    userName: String,
    currencyLabel: String,
    dailyBalance: Double,
    entries: List<BaonEntry>,
    snackbarHostState: SnackbarHostState,
    onSettingsClick: () -> Unit,
    onAddBaonClick: () -> Unit,
    onDeductPurchaseClick: () -> Unit,
    modifier: Modifier = Modifier,
    currencySymbol: String = "₱",
    carriedOverAmount: Double = 0.0,
    onDeleteEntry: (BaonEntry) -> Unit = {}
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            HomeTopAppBar(onSettingsClick = onSettingsClick)
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Greeting & Daily Balance Hero Card
            item {
                BaonBalanceCard(
                    userName = userName,
                    balance = dailyBalance,
                    carriedOverAmount = carriedOverAmount,
                    currencyLabel = currencyLabel,
                    currencySymbol = currencySymbol
                )
            }

            // 2. Add Baon & Deduct Purchase Buttons
            item {
                ActionButtonsRow(
                    onAddBaonClick = onAddBaonClick,
                    onDeductPurchaseClick = onDeductPurchaseClick
                )
            }

            // 3. History Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's History",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${entries.size} ${if (entries.size == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // 4. History List or Empty State
            if (entries.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Text(
                            text = "No baon entries yet.\nTap + Add Baon to start tracking today!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            } else {
                items(items = entries, key = { it.id }) { entry ->
                    HistoryEntryRow(
                        entry = entry,
                        currencyLabel = currencyLabel,
                        onDeleteClick = { onDeleteEntry(entry) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BaonBalanceCard(
    userName: String,
    balance: Double,
    carriedOverAmount: Double,
    currencyLabel: String,
    currencySymbol: String
) {
    val normalizedBalance = normalizeAmount(balance)
    val normalizedCarryOver = normalizeAmount(carriedOverAmount)
    val balanceColor = if (normalizedBalance >= 0.0) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Hello $userName,",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Your Baon for today is:",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))

            BaonMoneyGraphic(
                balance = normalizedBalance,
                currencySymbol = currencySymbol,
                usePhpAssets = isPhpCurrency(currencyLabel)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "${formatBaonAmount(normalizedBalance)} $currencyLabel",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = balanceColor,
                textAlign = TextAlign.Center
            )

            if (normalizedCarryOver != 0.0) {
                val sign = if (normalizedCarryOver > 0.0) "+" else ""
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Includes $sign${formatBaonAmount(normalizedCarryOver)} $currencyLabel carried over",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ActionButtonsRow(
    onAddBaonClick: () -> Unit,
    onDeductPurchaseClick: () -> Unit
) {
    val density = LocalDensity.current
    val containerWidthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
    val useStackedButtons = containerWidthDp < 360.dp || density.fontScale >= 1.4f

    if (useStackedButtons) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onAddBaonClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add Baon",
                    fontWeight = FontWeight.SemiBold
                )
            }

            FilledTonalButton(
                onClick = onDeductPurchaseClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Text(
                    text = "−",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Deduct",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onAddBaonClick,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add Baon",
                    fontWeight = FontWeight.SemiBold
                )
            }

            FilledTonalButton(
                onClick = onDeductPurchaseClick,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Text(
                    text = "−",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Deduct",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun HistoryEntryRow(
    entry: BaonEntry,
    currencyLabel: String,
    onDeleteClick: () -> Unit
) {
    val badgeBgColor = if (entry.isAddition) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val badgeContentColor = if (entry.isAddition) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    val amountColor = if (entry.isAddition) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }
    val sign = if (entry.isAddition) "+" else "-"

    val density = LocalDensity.current
    val containerWidthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
    val useStackedLayout = containerWidthDp < 360.dp || density.fontScale >= 1.4f
    val badgeFontSize = with(density) { 18.dp.toSp() }
    val formattedAmount = "$sign${formatBaonAmount(entry.amount)} $currencyLabel"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(badgeBgColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (entry.isAddition) "+" else "−",
                    fontSize = badgeFontSize,
                    lineHeight = badgeFontSize,
                    fontWeight = FontWeight.Bold,
                    color = badgeContentColor
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            if (useStackedLayout) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formattedAmount,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = amountColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.timeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.timeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = (containerWidthDp * 0.42f).coerceAtLeast(120.dp))
                )
            }

            IconButton(
                onClick = onDeleteClick
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete ${entry.note}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopAppBar(
    onSettingsClick: () -> Unit
) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                text = "BaonKo",
                fontWeight = FontWeight.Bold
            )
        },
        actions = {
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings"
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.primary,
            actionIconContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Preview(
    name = "Light Mode",
    showBackground = true,
    showSystemUi = true
)
@Composable
fun HomeScreenPreview() {
    BaonKoTheme(darkTheme = false) {
        HomeScreenContent(
            userName = "Juan",
            currencyLabel = "Pesos",
            dailyBalance = calculateBalance(sampleBaonEntries),
            entries = sampleBaonEntries,
            snackbarHostState = remember { SnackbarHostState() },
            onSettingsClick = {},
            onAddBaonClick = {},
            onDeductPurchaseClick = {}
        )
    }
}

@Preview(
    name = "Dark Mode",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun HomeScreenDarkPreview() {
    BaonKoTheme(darkTheme = true) {
        HomeScreenContent(
            userName = "Juan",
            currencyLabel = "Pesos",
            dailyBalance = calculateBalance(sampleBaonEntries),
            entries = sampleBaonEntries,
            snackbarHostState = remember { SnackbarHostState() },
            onSettingsClick = {},
            onAddBaonClick = {},
            onDeductPurchaseClick = {}
        )
    }
}

@Preview(
    name = "Empty Baon Light",
    showBackground = true,
    showSystemUi = true
)
@Composable
fun HomeScreenEmptyPreview() {
    BaonKoTheme(darkTheme = false) {
        HomeScreenContent(
            userName = "Juan",
            currencyLabel = "Pesos",
            dailyBalance = 0.0,
            entries = emptyList(),
            snackbarHostState = remember { SnackbarHostState() },
            onSettingsClick = {},
            onAddBaonClick = {},
            onDeductPurchaseClick = {}
        )
    }
}

@Preview(
    name = "Empty Baon Dark",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun HomeScreenEmptyDarkPreview() {
    BaonKoTheme(darkTheme = true) {
        HomeScreenContent(
            userName = "Juan",
            currencyLabel = "Pesos",
            dailyBalance = 0.0,
            entries = emptyList(),
            snackbarHostState = remember { SnackbarHostState() },
            onSettingsClick = {},
            onAddBaonClick = {},
            onDeductPurchaseClick = {}
        )
    }
}

@Preview(
    name = "Palettes Light",
    showBackground = true,
    heightDp = 1200
)
@Composable
fun HomePalettesLightPreview() {
    PaletteContrastGallery(darkTheme = false)
}

@Preview(
    name = "Palettes Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    heightDp = 1200
)
@Composable
fun HomePalettesDarkPreview() {
    PaletteContrastGallery(darkTheme = true)
}

@Composable
private fun PaletteContrastGallery(darkTheme: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppColorPalette.entries.forEach { palette ->
            BaonKoTheme(
                darkTheme = darkTheme,
                colorPalette = palette,
                animationsEnabled = false
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = palette.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "420 Pesos",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        HistoryEntryRow(
                            entry = sampleBaonEntries.last(),
                            currencyLabel = "Pesos",
                            onDeleteClick = {}
                        )
                        HistoryEntryRow(
                            entry = sampleBaonEntries.first(),
                            currencyLabel = "Pesos",
                            onDeleteClick = {}
                        )
                    }
                }
            }
        }
    }
}

@Preview(
    name = "Compact 200%",
    showBackground = true,
    widthDp = 320,
    fontScale = 2.0f
)
@Composable
fun HomeScreenCompactPreview() {
    BaonKoTheme(darkTheme = false) {
        HomeScreenContent(
            userName = "Juan",
            currencyLabel = "Pesos",
            dailyBalance = calculateBalance(sampleBaonEntries),
            entries = sampleBaonEntries,
            snackbarHostState = remember { SnackbarHostState() },
            onSettingsClick = {},
            onAddBaonClick = {},
            onDeductPurchaseClick = {}
        )
    }
}
