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

const val CUSTOM_CATEGORY_OPTION = "अन्य / कस्टम (Other)"

val DEFAULT_CATEGORIES: List<String> = listOf(
  // Core Materials
  "रेती (Reti)",
  "खड़ी (Khadi)",
  "सीमेंट (Cement)",
  "लोहा / सरिया (Steel)",
  "ईंट / वीट (Bricks)",
  "मुरुम (Murum)",
  "RMC (Ready-Mix Concrete)",
  "वॉटरप्रूफिंग / केमिकल (Waterproofing)",
  // Staff & Contractors
  "ठेकेदार (Thekedar)",
  "मिस्त्री / लेबर (Mistri)",
  "जूनियर इंजीनियर (Jr. Engineer)",
  "साइट सुपरवाइज़र (Site Supervisor)",
  "इंजीनियर / आर्किटेक्ट (Engineer)",
  "वॉचमैन / गार्ड (Watchman)",
  // Finishing & Trades
  "प्लंबर (Plumber)",
  "इलेक्ट्रीशियन (Electrician)",
  "पेंटर (Painter)",
  "टाइल्स / मार्बल (Tiles & Marble)",
  "फैब्रिकेशन / वेल्डिंग (Fabrication)",
  "सेंटरिंग / शटरिंग (Centering)",
  "प्लास्टर / POP (Plaster)",
  "फर्नीचर / कारपेंटर (Carpenter)",
  // Site Expenses & Machinery
  "JCB / मशीनरी / क्रेन (Machinery)",
  "पेट्रोल / डीज़ल (Fuel)",
  "ट्रांसपोर्ट / भाड़ा (Transport)",
  "बोरिंग / पानी टैंकर (Water)",
  "पगार / साइट खर्च (Pagar / Kharch)",
)

val QUICK_PICK_CATEGORIES: List<Pair<String, String>> = listOf(
  "रेती (Reti)" to "रेती (Reti)",
  "खड़ी (Khadi)" to "खड़ी (Khadi)",
  "सीमेंट (Cement)" to "सीमेंट (Cement)",
  "मिस्त्री / लेबर (Mistri)" to "मिस्त्री / लेबर",
  "ठेकेदार (Thekedar)" to "ठेकेदार",
  "पगार / साइट खर्च (Pagar / Kharch)" to "पगार / खर्च",
)

val PAYMENT_MODES: List<Pair<String, String>> = listOf(
  "CASH" to "Cash",
  "UPI" to "UPI",
  "BANK" to "Bank",
  "CHEQUE" to "Cheque",
)

val SITE_ICON_TYPES: List<Pair<String, String>> = listOf(
  "apartment" to "Building",
  "home_work" to "House / Plot",
  "construction" to "Commercial",
  "foundation" to "Foundation",
)

fun normalizePaymentMode(mode: String?): String {
  val clean = mode?.trim()?.uppercase(Locale.ENGLISH).orEmpty()
  return if (clean in setOf("CASH", "UPI", "BANK", "CHEQUE")) clean else "CASH"
}

fun formatPaymentMode(mode: String?): String =
  when (normalizePaymentMode(mode)) {
    "UPI" -> "UPI"
    "BANK" -> "Bank"
    "CHEQUE" -> "Cheque"
    else -> "Cash"
  }

fun shortPaymentModePdf(mode: String?): String =
  when (normalizePaymentMode(mode)) {
    "UPI" -> "UPI"
    "BANK" -> "BANK"
    "CHEQUE" -> "CHQ"
    else -> "CASH"
  }

@Keep
@IgnoreExtraProperties
data class Site(
  @DocumentId val id: String = "",
  val name: String = "",
  val shortCode: String = "",
  val iconType: String = "apartment",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
  val isDeleted: Boolean = false,
  val deletedAt: Long? = null,
  val deletedBy: String? = null,
)

@Keep
@IgnoreExtraProperties
data class SubSite(
  @DocumentId val id: String = "",
  val parentSiteId: String = "",
  val name: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  val isDeleted: Boolean = false,
  val deletedAt: Long? = null,
  val deletedBy: String? = null,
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
  val paymentMode: String = "CASH",
  val hasReceipt: Boolean = false,
  val entryTimeMillis: Long = 0L,
  val subSiteId: String? = null,
  val subSiteName: String? = null,
  val receiptImageBase64: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
  val isDeleted: Boolean = false,
  val deletedAt: Long? = null,
  val deletedBy: String? = null,
) {
  val baakiAmount: Long
    get() = maxOf(0L, billAmount - paidAmount)

  val hasAnyReceipt: Boolean
    get() = hasReceipt || receiptImageBase64.isNotBlank()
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
  val entryType: String,
  val isPayment: Boolean,
  val material: String,
  val party: String,
  val siteId: String,
  val siteName: String,
  val detail: String,
  val billAmount: Long,
  val paidAmount: Long,
  val amount: Long,
  val baakiAfter: Long,
  val paymentMode: String = "CASH",
  val timeLabel: String,
  val sortMillis: Long,
  val hasReceipt: Boolean = false,
  val receiptImageBase64: String = "",
  val subSiteName: String? = null,
) {
  val hasAnyReceipt: Boolean
    get() = hasReceipt || receiptImageBase64.isNotBlank()
}

fun formatFullDateTime(millis: Long): String {
  return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(millis))
}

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
  return if (negative) "-\u20B9$formatted" else "\u20B9$formatted"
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