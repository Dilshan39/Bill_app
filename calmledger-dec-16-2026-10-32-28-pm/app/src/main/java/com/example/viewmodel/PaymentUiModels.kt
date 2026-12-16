package com.example.viewmodel

import com.example.data.entities.PaymentEntity
import com.example.data.repository.PaymentCelebrationSummary
import com.example.domain.CelebrationSticker
import com.example.domain.PaymentMethod
import com.example.domain.PaymentTargetType
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import com.example.utils.ReceiptGenerator
import com.example.utils.ReceiptPayload
import java.util.UUID

object PaymentValidationLimits {
  /** Single payment safety limit: Rs. 100,000,000 (100M LKR). */
  const val MAX_SINGLE_PAYMENT_MINOR = 10_000_000_000L
}

data class RecordPaymentSheetState(
  val isVisible: Boolean = false,
  val targetType: PaymentTargetType = PaymentTargetType.BILL,
  val targetId: String = "",
  val targetName: String = "",
  val targetMinor: Long = 0L,
  val paidSoFarMinor: Long = 0L,
  val remainingMinor: Long = 0L,
  val dailyTargetMinor: Long = 0L,
  val amountText: String = "",
  val paymentMethod: PaymentMethod = PaymentMethod.CASH,
  val paidAtEpochMillis: Long = DateTimeUtils.nowEpochMillis(),
  val note: String = "",
  val amountError: String? = null,
  val submitError: String? = null,
  val isSubmitting: Boolean = false,
  val pendingOverpaymentConfirmMinor: Long? = null,
  val activeRequestKey: String = UUID.randomUUID().toString(),
)

data class PaymentEditSheetState(
  val isVisible: Boolean = false,
  val paymentId: String = "",
  val targetName: String = "",
  val amountText: String = "",
  val paymentMethod: PaymentMethod = PaymentMethod.CASH,
  val paidAtEpochMillis: Long = DateTimeUtils.nowEpochMillis(),
  val note: String = "",
  val amountError: String? = null,
  val submitError: String? = null,
  val isSaving: Boolean = false,
)

data class PaymentCelebrationUiState(
  val summary: PaymentCelebrationSummary,
  val sticker: CelebrationSticker,
  val encouragingMessage: String,
)

data class ReceiptShareSheetState(
  val isVisible: Boolean = false,
  val targetName: String = "",
  val itemTypeLabel: String = "",
  val contactPhone: String = "",
  val messageText: String = "",
  val paymentAmountMinor: Long = 0L,
  val totalPaidMinor: Long = 0L,
  val originalTargetMinor: Long = 0L,
  val remainingBalanceMinor: Long = 0L,
  val paymentDateEpochMillis: Long = DateTimeUtils.nowEpochMillis(),
) {
  companion object {
    fun fromBill(item: BillCardUiModel, latestPayment: PaymentEntity? = null): ReceiptShareSheetState {
      val payAmount = latestPayment?.amountMinor ?: item.metrics.paidMinor
      val payDate = latestPayment?.paidAtEpochMillis ?: DateTimeUtils.nowEpochMillis()
      val payMethod = latestPayment?.paymentMethod
      val payload =
        ReceiptPayload(
          itemName = item.title,
          itemTypeLabel = "Monthly Bill",
          paymentAmountMinor = payAmount,
          totalPaidMinor = item.metrics.paidMinor,
          originalTargetMinor = item.metrics.targetMinor,
          remainingBalanceMinor = item.metrics.remainingMinor,
          paymentDateEpochMillis = payDate,
          contactPhone = item.contactPhone,
          paymentMethod = payMethod,
        )
      return ReceiptShareSheetState(
        isVisible = true,
        targetName = item.title,
        itemTypeLabel = "Monthly Bill",
        contactPhone = item.contactPhone,
        messageText = ReceiptGenerator.buildReceiptMessage(payload),
        paymentAmountMinor = payAmount,
        totalPaidMinor = item.metrics.paidMinor,
        originalTargetMinor = item.metrics.targetMinor,
        remainingBalanceMinor = item.metrics.remainingMinor,
        paymentDateEpochMillis = payDate,
      )
    }

    fun fromDebt(item: DebtCardUiModel, latestPayment: PaymentEntity? = null): ReceiptShareSheetState {
      val payAmount = latestPayment?.amountMinor ?: item.metrics.paidMinor
      val payDate = latestPayment?.paidAtEpochMillis ?: DateTimeUtils.nowEpochMillis()
      val payMethod = latestPayment?.paymentMethod
      val payload =
        ReceiptPayload(
          itemName = item.lenderName,
          itemTypeLabel = item.debtCategory.label,
          paymentAmountMinor = payAmount,
          totalPaidMinor = item.metrics.paidMinor,
          originalTargetMinor = item.metrics.targetMinor,
          remainingBalanceMinor = item.metrics.remainingMinor,
          paymentDateEpochMillis = payDate,
          contactPhone = item.contactNumber,
          paymentMethod = payMethod,
        )
      return ReceiptShareSheetState(
        isVisible = true,
        targetName = item.lenderName,
        itemTypeLabel = item.debtCategory.label,
        contactPhone = item.contactNumber,
        messageText = ReceiptGenerator.buildReceiptMessage(payload),
        paymentAmountMinor = payAmount,
        totalPaidMinor = item.metrics.paidMinor,
        originalTargetMinor = item.metrics.targetMinor,
        remainingBalanceMinor = item.metrics.remainingMinor,
        paymentDateEpochMillis = payDate,
      )
    }
  }
}

object QuickAmountHelper {
  fun addAmountToInput(currentText: String, addMinor: Long): String {
    val safeAdd = addMinor.coerceAtLeast(0L)
    val currentMinor = CurrencyFormatter.parseLkrInputToMinor(currentText) ?: 0L
    val totalMinor = (currentMinor + safeAdd).coerceAtMost(PaymentValidationLimits.MAX_SINGLE_PAYMENT_MINOR)
    return CurrencyFormatter.minorUnitsToEditableString(totalMinor)
  }

  fun setExactAmount(amountMinor: Long): String =
    CurrencyFormatter.minorUnitsToEditableString(amountMinor.coerceAtLeast(0L))
}
