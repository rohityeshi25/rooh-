package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

val DEFAULT_CATEGORIES: List<String> = listOf(
  "à¤°à¥‡à¤¤à¥€ (Reti)",
  "à¤–à¤¡à¤¼à¥€ (Khadi)",
  "à¤ˆà¤‚à¤Ÿ / à¤µà¥€à¤Ÿ (Vit)",
  "à¤®à¥à¤°à¥à¤® (Murum)",
  "à¤¸à¥€à¤®à¥‡à¤‚à¤Ÿ (Cement)",
  "à¤²à¥‹à¤¹à¤¾ / à¤¸à¤²à¤¿à¤¯à¤¾ (Lokhand)",
  "à¤ªà¥à¤²à¤‚à¤¬à¤° (Plumber)",
  "à¤‡à¤²à¥‡à¤•à¥à¤Ÿà¥à¤°à¥€à¤¶à¤¿à¤¯à¤¨ (Electrician)",
  "à¤‡à¤‚à¤œà¥€à¤¨à¤¿à¤¯à¤° (Engineer)",
  "à¤®à¤¿à¤¸à¥à¤¤à¥à¤°à¥€ / à¤²à¥‡à¤¬à¤° (Mistri)",
  "à¤ªà¥‡à¤‚à¤Ÿà¤° (Painter)",
  "à¤«à¤°à¥à¤¨à¥€à¤šà¤° (Furniture)",
  "JCB / à¤®à¤¶à¥€à¤¨à¤°à¥€",
  "à¤ªà¤—à¤¾à¤° / à¤–à¤°à¥à¤š",
)

val QUICK_PICK_CATEGORIES: List<Pair<String, String>> = listOf(
  "à¤°à¥‡à¤¤à¥€ (Reti)" to "à¤°à¥‡à¤¤à¥€ (Reti)",
  "à¤–à¤¡à¤¼à¥€ (Khadi)" to "à¤–à¤¡à¤¼à¥€ (Khadi)",
  "à¤¸à¥€à¤®à¥‡à¤‚à¤Ÿ (Cement)" to "à¤¸à¥€à¤®à¥‡à¤‚à¤Ÿ (Cement)",
  "à¤®à¤¿à¤¸à¥à¤¤à¥à¤°à¥€ / à¤²à¥‡à¤¬à¤° (Mistri)" to "à¤®à¤¿à¤¸à¥à¤¤à¥à¤°à¥€ / à¤²à¥‡à¤¬à¤°",
)

val SITE_ICON_TYPES: List<Pair<String, String>> = listOf(
  "apartment" to "Building",
  "home_work" to "House / Plot",
  "construction" to "Commercial",
  "foundation" to "Foundation",
)

@Keep
@IgnoreExtraProperties
data class Site(
  @DocumentId val id: String = "",
  val name: String = "",
  val shortCode: String = "",
  val iconType: String = "apartment",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HisabEntry(
  @DocumentId val id: String = "",
  val siteId: String = "",
  val siteName: String = "",
  val category: String = "",
  val party: String = "",
  val detail: String = "",
  val entryType: String = "BILL",
  val billAmount: Long = 0L,
  val paidAmount: Long = 0L,
  val entryTimeMillis: Long = 0L,
  val receiptImageBase64: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val baakiAmount: Long
    get() = maxOf(0L, billAmount - paidAmount)
}

data class SiteSummary(
  val site: Site,
  val totalBill: Long,
  val totalPaid: Long,
  val baaki: Long,
  val entryCount: Int,
  val subtitle: String,
)

data class PartyBalance(
  val party: String,
  val siteId: String,
  val siteName: String,
  val category: String,
  val detailSummary: String,
  val totalBill: Long,
  val totalPaid: Long,
  val baaki: Long,
)

data class CategorySummary(
  val categoryName: String,
  val totalBill: Long,
  val totalPaid: Long,
  val baaki: Long,
  val paidPercent: Int,
  val lastParty: String,
)

data class PassbookEvent(
  val id: String,
  val sourceEntryId: String,
  val dateGroup: String,
  val isPayment: Boolean,
  val material: String,
  val party: String,
  val siteId: String,
  val siteName: String,
  val detail: String,
  val amount: Long,
  val baakiAfter: Long,
  val timeLabel: String,
  val sortMillis: Long,
  val receiptImageBase64: String = "",
)

fun formatInr(amount: Long): String {
  val negative = amount < 0L
  val digits = abs(amount).toString()
  val formatted =
    if (digits.length <= 3) {
      digits
    } else {
      val lastThree = digits.takeLast(3)
      val rest = digits.dropLast(3)
      val sb = StringBuilder()
      var count = 0
      for (i in rest.length - 1 downTo 0) {
        sb.append(rest[i])
        count++
        if (count == 2 && i != 0) {
          sb.append(',')
          count = 0
        }
      }
      sb.reverse().append(',').append(lastThree).toString()
    }
  return if (negative) "-â‚¹$formatted" else "â‚¹$formatted"
}

fun shortCategoryName(fullCategory: String): String {
  val start = fullCategory.indexOf('(')
  val end = fullCategory.indexOf(')')
  return if (start >= 0 && end > start + 1) {
    fullCategory.substring(start + 1, end).trim()
  } else {
    fullCategory
  }
}

fun formatDateGroup(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
  val targetCal = Calendar.getInstance().apply { timeInMillis = millis }
  val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }

  val isSameDay =
    targetCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
      targetCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
  if (isSameDay) return "Aaj (Today)"

  val yesterdayCal = Calendar.getInstance().apply {
    timeInMillis = nowMillis
    add(Calendar.DAY_OF_YEAR, -1)
  }
  val isYesterday =
    targetCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
      targetCal.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR)
  if (isYesterday) return "Kal (Yesterday)"

  return SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(millis))
}

fun formatTimeLabel(millis: Long): String {
  return SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date(millis))
}

