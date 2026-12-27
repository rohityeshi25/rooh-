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
import kotlin.math.roundToLong

const val DEFAULT_FIRM_NAME = "Rahul Mahale"
const val CUSTOM_CATEGORY_OPTION = "अन्य / कस्टम (Other)"

val YOJANA_LEVELS: List<String> = listOf("ZP स्तर", "ग्रा. पं. स्तर", "पं. स. स्तर")
val WORK_MODES: List<String> = listOf("मटेरियल सहित काम दिले", "आपण स्वतः")

val DEFAULT_CATEGORIES: List<String> = listOf(
  "रेती (Reti)",
  "खड़ी (Khadi)",
  "सीमेंट (Cement)",
  "लोहा / सरिया (Steel)",
  "ईंट / वीट (Bricks)",
  "मुरुम (Murum)",
  "RMC (Ready-Mix Concrete)",
  "वॉटरप्रूफिंग / केमिकल (Waterproofing)",
  "ठेकेदार (Thekedar)",
  "मिस्त्री / लेबर (Mistri)",
  "हमाली (Hamali)",
  "SQM",
  "जूनियर इंजीनियर (Jr. Engineer)",
  "साइट सुपरवाइज़र (Site Supervisor)",
  "इंजीनियर / आर्किटेक्ट (Engineer)",
  "वॉचमैन / गार्ड (Watchman)",
  "प्लंबर (Plumber)",
  "इलेक्ट्रीशियन (Electrician)",
  "पेंटर (Painter)",
  "टाइल्स / मार्बल (Tiles & Marble)",
  "फैब्रिकेशन / वेल्डिंग (Fabrication)",
  "सेंटरिंग / शटरिंग (Centering)",
  "प्लास्टर / POP (Plaster)",
  "फर्नीचर / कारपेंटर (Carpenter)",
  "JCB / मशीनरी / क्रेन (Machinery)",
  "पेट्रोल / डीज़ल (Fuel)",
  "ट्रांसपोर्ट / भाड़ा (Transport)",
  "बोरिंग / पानी टैंकर (Water)",
  "पगार / साइट खर्च (Pagar / Kharch)",
)

val QUICK_PICK_CATEGORIES: List<Pair<String, String>> = listOf(
  "रेती (Reti)" to "रेती",
  "खड़ी (Khadi)" to "खड़ी",
  "सीमेंट (Cement)" to "सीमेंट",
  "लोहा / सरिया (Steel)" to "लोहा",
  "मिस्त्री / लेबर (Mistri)" to "मिस्त्री",
  "हमाली (Hamali)" to "हमाली",
  "SQM" to "SQM",
  "ठेकेदार (Thekedar)" to "ठेकेदार",
)

data class UnitConfig(
  val def: String,
  val ph: String,
  val opts: List<String>,
)

val CATEGORY_UNIT_MAP: Map<String, UnitConfig> = mapOf(
  "रेती (Reti)" to UnitConfig("Trip", "e.g. 4", listOf("Trip", "Brass", "Tractor", "Hyva", "Bag")),
  "खड़ी (Khadi)" to UnitConfig("Trip", "e.g. 3", listOf("Trip", "Brass", "Tractor", "Hyva", "Ton")),
  "सीमेंट (Cement)" to UnitConfig("Bag", "e.g. 50", listOf("Bag", "Ton", "Kg")),
  "लोहा / सरिया (Steel)" to UnitConfig("Ton", "e.g. 2", listOf("Ton", "Kg", "Quintal", "Bundle", "Piece")),
  "ईंट / वीट (Bricks)" to UnitConfig("Nag", "e.g. 5000", listOf("Nag", "Trip", "Tractor", "Hazar")),
  "मुरुम (Murum)" to UnitConfig("Trip", "e.g. 5", listOf("Trip", "Brass", "Tractor", "Hyva")),
  "RMC (Ready-Mix Concrete)" to UnitConfig("Brass", "e.g. 4", listOf("Brass", "Cubic Meter", "Trip")),
  "वॉटरप्रूफिंग / केमिकल (Waterproofing)" to UnitConfig("Litre", "e.g. 20", listOf("Litre", "Kg", "Bucket", "Bag")),
  "ठेकेदार (Thekedar)" to UnitConfig("Sq.ft", "e.g. 500", listOf("Sq.ft", "SQM", "Din", "Bill", "Kam")),
  "मिस्त्री / लेबर (Mistri)" to UnitConfig("Din", "e.g. 5", listOf("Din", "Hajiri", "Sq.ft")),
  "हमाली (Hamali)" to UnitConfig("Trip", "e.g. 1", listOf("Trip", "Bag", "Gadi", "Nag", "Ton", "Din", "Kam")),
  "SQM" to UnitConfig("SQM", "e.g. 100", listOf("SQM", "Sq.ft", "Ft", "Nag")),
  "जूनियर इंजीनियर (Jr. Engineer)" to UnitConfig("Visit", "e.g. 1", listOf("Visit", "Din", "Mahina")),
  "साइट सुपरवाइज़र (Site Supervisor)" to UnitConfig("Din", "e.g. 15", listOf("Din", "Mahina")),
  "इंजीनियर / आर्किटेक्ट (Engineer)" to UnitConfig("Visit", "e.g. 1", listOf("Visit", "Map", "Mahina")),
  "वॉचमैन / गार्ड (Watchman)" to UnitConfig("Din", "e.g. 30", listOf("Din", "Mahina")),
  "प्लंबर (Plumber)" to UnitConfig("Point", "e.g. 10", listOf("Point", "Din", "Piece", "Ft")),
  "इलेक्ट्रीशियन (Electrician)" to UnitConfig("Point", "e.g. 12", listOf("Point", "Din", "Piece", "Bundle")),
  "पेंटर (Painter)" to UnitConfig("Litre", "e.g. 20", listOf("Litre", "Bucket", "Sq.ft", "Din")),
  "टाइल्स / मार्बल (Tiles & Marble)" to UnitConfig("Box", "e.g. 25", listOf("Box", "Sq.ft", "SQM", "Nag")),
  "फैब्रिकेशन / वेल्डिंग (Fabrication)" to UnitConfig("Kg", "e.g. 120", listOf("Kg", "Sq.ft", "Piece", "Ft")),
  "सेंटरिंग / शटरिंग (Centering)" to UnitConfig("Sq.ft", "e.g. 800", listOf("Sq.ft", "SQM", "Plate", "Din")),
  "प्लास्टर / POP (Plaster)" to UnitConfig("Sq.ft", "e.g. 600", listOf("Sq.ft", "SQM", "Bag", "Din")),
  "फर्नीचर / कारपेंटर (Carpenter)" to UnitConfig("Sq.ft", "e.g. 200", listOf("Sq.ft", "Piece", "Din")),
  "JCB / मशीनरी / क्रेन (Machinery)" to UnitConfig("Hours", "e.g. 4", listOf("Hours", "Din", "Trip")),
  "पेट्रोल / डीज़ल (Fuel)" to UnitConfig("Litre", "e.g. 10", listOf("Litre")),
  "ट्रांसपोर्ट / भाड़ा (Transport)" to UnitConfig("Trip", "e.g. 2", listOf("Trip", "Fera", "Km")),
  "बोरिंग / पानी टैंकर (Water)" to UnitConfig("Tanker", "e.g. 3", listOf("Tanker", "Trip", "Ft")),
  "पगार / साइट खर्च (Pagar / Kharch)" to UnitConfig("Din", "e.g. 1", listOf("Din", "Mahina", "Item")),
)

val ALL_UNITS: List<String> = listOf(
  "Bag", "Trip", "Brass", "Ton", "Kg", "Quintal", "Nag", "Hazar",
  "Tractor", "Hyva", "Gadi", "Litre", "Bucket", "Box", "Sq.ft", "SQM", "Ft",
  "Cubic Meter", "Piece", "Bundle", "Plate", "Din", "Hajiri",
  "Hours", "Tanker", "Point", "Visit", "Map", "Mahina", "Fera", "Km", "Bill", "Kam", "Item",
)

fun getUnitConfig(category: String): UnitConfig =
  CATEGORY_UNIT_MAP[category] ?: UnitConfig("", "e.g. 10", emptyList())

fun normalizeUnitName(raw: String): String {
  val clean = raw.trim()
  if (clean.isEmpty()) return ""
  val lower = clean.lowercase(Locale.ENGLISH).removeSuffix("s")
  val aliases = mapOf(
    "bag" to "Bag", "trip" to "Trip", "bras" to "Brass", "brass" to "Brass",
    "ton" to "Ton", "tan" to "Ton", "tonne" to "Ton", "kg" to "Kg", "nag" to "Nag",
    "box" to "Box", "litr" to "Litre", "litre" to "Litre", "liter" to "Litre", "ltr" to "Litre",
    "hour" to "Hours", "hr" to "Hours", "din" to "Din", "tanker" to "Tanker",
    "sqft" to "Sq.ft", "sq.ft" to "Sq.ft", "sqm" to "SQM", "ft" to "Ft", "gadi" to "Gadi",
  )
  aliases[lower]?.let { return it }
  return ALL_UNITS.firstOrNull { it.equals(clean, ignoreCase = true) } ?: clean
}

data class ParsedQtyUnit(
  val qty: String,
  val unit: String,
  val note: String,
)

private val LEGACY_QTY_REGEX = Regex("""^(\d+(?:\.\d+)?)\s*([a-zA-Z.]+)?(?:\s*[·\-–]\s*(.*)|\s+(.*))?$""")

fun parseEntryQtyUnit(entry: HisabEntry?): ParsedQtyUnit {
  if (entry == null) return ParsedQtyUnit("", "", "")
  val defUnit = getUnitConfig(entry.category).def
  if (entry.quantity != null && entry.quantity > 0.0) {
    val qtyStr = if (entry.quantity % 1.0 == 0.0) entry.quantity.toLong().toString() else entry.quantity.toString()
    return ParsedQtyUnit(qtyStr, entry.unit.ifBlank { defUnit }, entry.note)
  }
  val detail = entry.detail.trim()
  if (detail.isEmpty()) return ParsedQtyUnit("", defUnit, "")
  val m = LEGACY_QTY_REGEX.matchEntire(detail)
  if (m != null) {
    val qty = m.groupValues[1]
    val maybeUnit = m.groupValues[2]
    val rest = m.groupValues[3].ifBlank { m.groupValues[4] }.trim()
    if (maybeUnit.isBlank()) return ParsedQtyUnit(qty, defUnit, rest)
    val norm = normalizeUnitName(maybeUnit)
    if (ALL_UNITS.any { it.equals(norm, ignoreCase = true) }) {
      return ParsedQtyUnit(qty, norm, rest)
    }
    return ParsedQtyUnit(qty, defUnit, "$maybeUnit${if (rest.isNotBlank()) " $rest" else ""}".trim())
  }
  return ParsedQtyUnit("", defUnit, detail)
}

fun formatQtyNum(n: Double): String {
  val rounded = (n * 100.0).roundToLong() / 100.0
  return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else String.format(Locale.ENGLISH, "%.2f", rounded).trimEnd('0').trimEnd('.')
}

fun calcTollAmount(ekun: Long, pct: Double): Long =
  if (ekun > 0L && pct > 0.0) ((ekun.toDouble() * pct) / 100.0).roundToLong() else 0L

fun formatBaakiDisplay(baaki: Long?): String =
  when {
    baaki == null -> "-"
    baaki < 0L -> "Over ${formatInr(-baaki)}"
    else -> formatInr(baaki)
  }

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
  val ekunAmount: Long = 0L,
  val estimatedCost: String = "",
  val gaavSite: String = "",
  val yojanaLevel: String = "",
  val yojanaName: String = "",
  val workName: String = "",
  val workDetail: String = "",
  val tollPercent: Double = 0.0,
  val mistriName: String = "",
  val workMode: String = "",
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
  val ekunAmount: Long = 0L,
  val estimatedCost: String = "",
  val gaavSite: String = "",
  val yojanaLevel: String = "",
  val yojanaName: String = "",
  val workName: String = "",
  val workDetail: String = "",
  val tollPercent: Double = 0.0,
  val mistriName: String = "",
  val workMode: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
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
  val quantity: Double? = null,
  val unit: String = "",
  val note: String = "",
  val entryType: String = "PAYMENT",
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
  val totalEkun: Long,
  val totalPaid: Long,
  val baaki: Long?,
  val entryCount: Int,
  val subSiteCount: Int,
  val subtitle: String,
)

data class PartyBalance(
  val party: String,
  val sitesLabel: String,
  val entryCount: Int,
  val cashPaid: Long,
  val onlinePaid: Long,
  val totalPaid: Long,
)

data class CategorySummary(
  val categoryName: String,
  val totalPaid: Long,
  val entryCount: Int,
  val cashPaid: Long,
  val onlinePaid: Long,
  val qtyText: String,
  val sharePercent: Int,
)

fun formatFullDateTime(millis: Long): String {
  return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(millis))
}

fun formatShortDate(millis: Long): String {
  return SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(millis))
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