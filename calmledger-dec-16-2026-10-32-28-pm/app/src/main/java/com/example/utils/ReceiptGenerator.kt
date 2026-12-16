package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

data class ReceiptPayload(
  val itemName: String,
  val itemTypeLabel: String,
  val paymentAmountMinor: Long,
  val totalPaidMinor: Long,
  val originalTargetMinor: Long,
  val remainingBalanceMinor: Long,
  val paymentDateEpochMillis: Long,
  val contactPhone: String,
  val paymentMethod: String? = null,
)

object ReceiptGenerator {

  fun buildReceiptMessage(payload: ReceiptPayload): String {
    val formattedDate = DateTimeUtils.formatShortDate(payload.paymentDateEpochMillis)
    val paymentAmountStr = CurrencyFormatter.formatLkr(payload.paymentAmountMinor.coerceAtLeast(0L))
    val totalPaidStr = CurrencyFormatter.formatLkr(payload.totalPaidMinor.coerceAtLeast(0L))
    val targetStr = CurrencyFormatter.formatLkr(payload.originalTargetMinor.coerceAtLeast(0L))
    val remainingStr = CurrencyFormatter.formatLkr(payload.remainingBalanceMinor.coerceAtLeast(0L))

    return buildString {
      appendLine("CalmLedger Payment Receipt")
      appendLine("------------------------")
      appendLine("${payload.itemTypeLabel}: ${payload.itemName}")
      appendLine("Payment Amount: $paymentAmountStr")
      if (!payload.paymentMethod.isNullOrBlank()) {
        appendLine("Method: ${payload.paymentMethod}")
      }
      appendLine("Total Paid: $totalPaidStr")
      appendLine("Original Target: $targetStr")
      appendLine("Remaining Balance: $remainingStr")
      appendLine("Payment Date: $formattedDate")
      append("Sent via CalmLedger")
    }
  }

  /**
   * Normalizes Sri Lankan or international phone numbers for WhatsApp `wa.me` links.
   * e.g. `0771234567` -> `94771234567`, `+94 77 123 4567` -> `94771234567`.
   */
  fun normalizePhoneForWhatsApp(rawPhone: String): String {
    val trimmed = rawPhone.trim()
    if (trimmed.isEmpty()) return ""
    val digits = trimmed.filter { it.isDigit() }
    if (digits.isEmpty()) return ""
    return when {
      trimmed.startsWith("+") -> digits
      digits.startsWith("0") && digits.length == 10 -> "94${digits.drop(1)}"
      else -> digits
    }
  }

  fun buildWhatsAppIntent(phone: String, message: String): Intent {
    val normalized = normalizePhoneForWhatsApp(phone)
    val encoded = URLEncoder.encode(message, "UTF-8")
    return if (normalized.isNotEmpty()) {
      Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$normalized?text=$encoded"))
    } else {
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
        setPackage("com.whatsapp")
      }
    }
  }

  fun buildSmsIntent(phone: String, message: String): Intent {
    val cleanPhone = phone.trim().filter { it.isDigit() || it == '+' }
    val uri = if (cleanPhone.isNotEmpty()) Uri.parse("smsto:$cleanPhone") else Uri.parse("smsto:")
    return Intent(Intent.ACTION_SENDTO, uri).apply {
      putExtra("sms_body", message)
    }
  }

  fun buildShareSheetIntent(message: String, subject: String = "CalmLedger Receipt"): Intent {
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, message)
      }
    return Intent.createChooser(sendIntent, "Share Payment Receipt")
  }

  fun launchWhatsAppWithFallback(context: Context, phone: String, message: String): Boolean {
    val primary = buildWhatsAppIntent(phone, message)
    return runCatching {
        context.startActivity(primary)
        true
      }
      .getOrElse {
        runCatching {
            context.startActivity(buildShareSheetIntent(message))
            true
          }
          .getOrDefault(false)
      }
  }

  fun launchSmsWithFallback(context: Context, phone: String, message: String): Boolean {
    val smsIntent = buildSmsIntent(phone, message)
    return runCatching {
        context.startActivity(smsIntent)
        true
      }
      .getOrElse {
        runCatching {
            context.startActivity(buildShareSheetIntent(message))
            true
          }
          .getOrDefault(false)
      }
  }

  fun launchShareSheet(context: Context, message: String): Boolean =
    runCatching {
        context.startActivity(buildShareSheetIntent(message))
        true
      }
      .getOrDefault(false)
}
