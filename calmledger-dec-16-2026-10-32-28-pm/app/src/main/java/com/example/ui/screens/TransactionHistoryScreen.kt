package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.repository.PaymentTransactionItem
import com.example.domain.TransactionFilter
import com.example.ui.components.CalmEmptyFoundationCard
import com.example.ui.components.CalmLedgerErrorState
import com.example.ui.components.CalmLedgerLoadingState
import com.example.ui.components.DeletePaymentConfirmationDialog
import com.example.ui.components.EditPaymentBottomSheet
import com.example.ui.components.ReceiptShareBottomSheet
import com.example.ui.theme.LedgerNumericSmallStyle
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import com.example.viewmodel.TransactionsViewModel
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryScreen(
  viewModel: TransactionsViewModel,
  onNavigateBack: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val editState by viewModel.editSheetState.collectAsStateWithLifecycle()
  val pendingDelete by viewModel.pendingDeleteTransaction.collectAsStateWithLifecycle()
  val receiptState by viewModel.receiptSheetState.collectAsStateWithLifecycle()

  when (val state = uiState) {
    UiState.Loading -> CalmLedgerLoadingState(modifier = modifier)
    is UiState.Error -> CalmLedgerErrorState(message = state.message, modifier = modifier)
    is UiState.Success -> {
      val data = state.data

      if (editState.isVisible) {
        EditPaymentBottomSheet(
          state = editState,
          onDismiss = viewModel::dismissEditSheet,
          onAmountChanged = viewModel::onEditAmountChanged,
          onMethodSelected = viewModel::onEditMethodSelected,
          onDateSelected = viewModel::onEditDateSelected,
          onNoteChanged = viewModel::onEditNoteChanged,
          onSubmit = viewModel::submitEditTransaction,
        )
      }

      pendingDelete?.let { tx ->
        DeletePaymentConfirmationDialog(
          amountMinor = tx.amountMinor,
          onConfirmDelete = viewModel::confirmDeleteTransaction,
          onDismiss = viewModel::dismissDeleteDialog,
        )
      }

      if (receiptState.isVisible) {
        ReceiptShareBottomSheet(
          state = receiptState,
          onPhoneChanged = viewModel::onReceiptPhoneChanged,
          onMessageChanged = viewModel::onReceiptMessageChanged,
          onDismiss = viewModel::dismissReceiptSheet,
        )
      }

      Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
          TopAppBar(
            title = { Text(text = stringResource(R.string.transactions_title)) },
            navigationIcon = {
              IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("transactions_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                  contentDescription = "Back",
                )
              }
            },
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
              ),
          )
        },
      ) { innerPadding ->
        LazyColumn(
          modifier =
            Modifier.fillMaxSize().padding(innerPadding).testTag("transaction_history_screen"),
          contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          item {
            OutlinedTextField(
              value = data.searchQuery,
              onValueChange = viewModel::onSearchQueryChanged,
              placeholder = {
                Text(
                  text = stringResource(R.string.transactions_search_placeholder),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              leadingIcon = { Icon(imageVector = Icons.Outlined.Search, contentDescription = null) },
              trailingIcon = {
                if (data.searchQuery.isNotEmpty()) {
                  IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = "Clear search")
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(22.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.surface,
                  unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
              modifier =
                Modifier.fillMaxWidth().widthIn(max = 680.dp).testTag("transactions_search_input"),
            )
          }

          item {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .widthIn(max = 680.dp)
                  .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              TransactionFilter.entries.forEach { filter ->
                FilterChip(
                  selected = data.selectedFilter == filter,
                  onClick = { viewModel.onFilterSelected(filter) },
                  label = { Text(filter.label) },
                  shape = RoundedCornerShape(20.dp),
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                      selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                  modifier =
                    Modifier.heightIn(min = 48.dp).testTag("tx_filter_${filter.name.lowercase()}"),
                )
              }
            }
          }

          item {
            Surface(
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${data.items.size} matching transaction(s)",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = CurrencyFormatter.formatLkr(data.totalAmountMinor),
                  style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.testTag("transactions_total_amount"),
                )
              }
            }
          }

          if (data.items.isEmpty()) {
            item {
              CalmEmptyFoundationCard(
                icon = Icons.Outlined.History,
                title = stringResource(R.string.transactions_empty_title),
                description = stringResource(R.string.transactions_empty_body),
                modifier = Modifier.widthIn(max = 680.dp).testTag("transactions_empty_card"),
              )
            }
          } else {
            items(data.items, key = { it.paymentId }) { item ->
              TransactionCard(
                item = item,
                onEdit = { viewModel.openEditTransaction(item) },
                onDelete = { viewModel.requestDeleteTransaction(item) },
                onNotify = { viewModel.openReceiptForTransaction(item) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TransactionCard(
  item: PaymentTransactionItem,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onNotify: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.testTag("tx_card_${item.paymentId}"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = item.targetTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = item.targetType.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
              Text(
                text = item.paymentMethod.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }
        Text(
          text = CurrencyFormatter.formatLkr(item.amountMinor),
          style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = DateTimeUtils.formatShortDate(item.paidAtEpochMillis),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (item.note.isNotBlank()) {
            Text(
              text = item.note,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onNotify,
            modifier = Modifier.testTag("tx_notify_${item.paymentId}"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.Send,
              contentDescription = "Share receipt for ${item.targetTitle}",
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onEdit,
            modifier = Modifier.testTag("tx_edit_${item.paymentId}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Edit,
              contentDescription = "Edit transaction",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("tx_delete_${item.paymentId}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = "Delete transaction",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}
