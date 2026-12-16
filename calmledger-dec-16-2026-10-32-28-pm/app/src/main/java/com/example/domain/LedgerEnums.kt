package com.example.domain

enum class SyncStatus {
  LOCAL_ONLY,
  PENDING_UPLOAD,
  SYNCED,
  CONFLICT,
}

enum class CategoryKind {
  INCOME,
  EXPENSE,
  BILL,
  SAVINGS,
}

enum class BillFrequency(val label: String) {
  ONE_TIME("One-Time"),
  WEEKLY("Weekly"),
  MONTHLY("Monthly"),
  QUARTERLY("Quarterly"),
  YEARLY("Yearly"),
  CUSTOM("Custom"),
}

enum class BillCycleStatus {
  UPCOMING,
  DUE_SOON,
  PAID,
  OVERDUE,
  SKIPPED,
}

enum class DebtDirection {
  OWED_BY_ME,
  OWED_TO_ME,
}

enum class DebtCategory(val label: String) {
  PERSONAL_LOAN("Personal Loan"),
  BORROWED_FROM_PERSON("Money Borrowed"),
  BUSINESS_LOAN("Business Loan"),
  OTHER_DEBT("Other Debt"),
}

enum class DebtStatus {
  ACTIVE,
  SETTLED,
  ARCHIVED,
}

enum class ObligationDisplayStatus(val label: String) {
  COMPLETED("Completed"),
  OVERDUE("Overdue"),
  DUE_TODAY("Due Today"),
  PARTIALLY_PAID("Partially Paid"),
  UPCOMING("Upcoming"),
}

enum class ObligationFilter(val label: String) {
  ALL("All"),
  PAID("Paid"),
  UNPAID("Unpaid"),
  PARTIALLY_PAID("Partially Paid"),
  OVERDUE("Overdue"),
  UPCOMING("Upcoming"),
}

enum class ObligationSort(val label: String) {
  DUE_DATE("Due Date"),
  HIGHEST_REMAINING("Highest Remaining"),
  LOWEST_REMAINING("Lowest Remaining"),
  RECENTLY_ADDED("Recently Added"),
}

enum class NotificationType {
  BILL_REMINDER,
  BILL_OVERDUE,
  DEBT_REMINDER,
  SYSTEM,
}

enum class NotificationStatus {
  SCHEDULED,
  DELIVERED,
  DISMISSED,
  CANCELLED,
}

enum class PaymentMethod(val label: String) {
  CASH("Cash"),
  BANK_TRANSFER("Bank Transfer"),
  CARD("Card"),
  OTHER("Other");

  companion object {
    fun fromStorageString(raw: String): PaymentMethod =
      entries.firstOrNull {
        it.label.equals(raw.trim(), ignoreCase = true) ||
          it.name.equals(raw.trim(), ignoreCase = true)
      } ?: OTHER
  }
}

enum class PaymentTargetType(val label: String) {
  BILL("Bill"),
  DEBT("Debt"),
}

enum class TransactionFilter(val label: String) {
  ALL("All"),
  BILLS("Bills"),
  DEBTS("Debts"),
  CASH("Cash"),
  BANK_TRANSFER("Bank Transfer"),
  CARD("Card"),
  OTHER("Other"),
}
