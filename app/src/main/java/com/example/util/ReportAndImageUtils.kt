package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.DEFAULT_FIRM_NAME
import com.example.data.HisabEntry
import com.example.data.Site
import com.example.data.SubSite
import com.example.data.WORK_MODES
import com.example.data.YOJANA_LEVELS
import com.example.data.calcTollAmount
import com.example.data.formatBaakiDisplay
import com.example.data.formatInr
import com.example.data.formatQtyNum
import com.example.data.formatPaymentMode
import com.example.data.formatShortDate
import com.example.data.normalizePaymentMode
import com.example.data.parseEntryQtyUnit
import com.example.data.shortPaymentModePdf
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun compressUriToBase64(context: Context, uri: Uri): String? =
  withContext(Dispatchers.IO) {
    try {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      }
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

      var sampleSize = 1
      val maxInitial = 1600
      while ((bounds.outWidth / sampleSize) > maxInitial || (bounds.outHeight / sampleSize) > maxInitial) {
        sampleSize *= 2
      }

      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded =
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

      val maxBase64Chars = 520_000
      val dimensionSteps = listOf(1280, 960, 720)
      val qualitySteps = listOf(80, 68, 55, 42, 30)

      var result: String? = null
      try {
        for (targetMax in dimensionSteps) {
          val scale =
            if (decoded.width > targetMax || decoded.height > targetMax) {
              targetMax.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
            } else {
              1f
            }
          val scaled =
            if (scale < 1f) {
              Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true,
              )
            } else {
              decoded
            }

          try {
            for (q in qualitySteps) {
              val out = ByteArrayOutputStream()
              scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
              val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
              if (encoded.length <= maxBase64Chars) {
                result = encoded
                break
              }
            }
          } finally {
            if (scaled !== decoded) scaled.recycle()
          }
          if (result != null) break
        }
      } finally {
        decoded.recycle()
      }
      result
    } catch (_: Throwable) {
      null
    }
  }

suspend fun decodeBase64ToBitmap(base64: String?): Bitmap? =
  withContext(Dispatchers.IO) {
    if (base64.isNullOrBlank()) return@withContext null
    try {
      val bytes = Base64.decode(base64, Base64.DEFAULT)
      val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
      var sample = 1
      while ((opts.outWidth / sample) > 2048 || (opts.outHeight / sample) > 2048) {
        sample *= 2
      }
      BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply { inSampleSize = sample },
      )
    } catch (_: Throwable) {
      null
    }
  }

fun utcPickerMillisToLocalDayRange(startUtcMillis: Long, endUtcMillis: Long?): Pair<Long, Long> {
  val utcCalStart = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = startUtcMillis }
  val localStart = Calendar.getInstance().apply {
    set(utcCalStart.get(Calendar.YEAR), utcCalStart.get(Calendar.MONTH), utcCalStart.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis

  val resolvedEndUtc = endUtcMillis ?: startUtcMillis
  val utcCalEnd = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = resolvedEndUtc }
  val localEnd = Calendar.getInstance().apply {
    set(utcCalEnd.get(Calendar.YEAR), utcCalEnd.get(Calendar.MONTH), utcCalEnd.get(Calendar.DAY_OF_MONTH), 23, 59, 59)
    set(Calendar.MILLISECOND, 999)
  }.timeInMillis

  return if (localEnd >= localStart) localStart to localEnd else localEnd to localStart
}

fun shareWhatsAppPaymentSlip(
  context: Context,
  entry: HisabEntry,
  firmName: String,
  subSite: SubSite?,
  allActiveEntries: List<HisabEntry>,
) {
  val ekun = subSite?.ekunAmount ?: 0L
  val baakiLine =
    if (subSite != null && ekun > 0L) {
      val subPaid = allActiveEntries.filter { it.subSiteId == subSite.id }.sumOf { it.paidAmount }
      val bk = ekun - subPaid
      "\nSub-Site Total: ${formatInr(ekun)} | Baaki: ${formatBaakiDisplay(bk)}"
    } else {
      ""
    }
  val sitePart = entry.siteName + (entry.subSiteName?.let { " ($it)" } ?: "")
  val lines = buildList {
    add("*Payment Slip — ${firmName.ifBlank { DEFAULT_FIRM_NAME }}*")
    add("Date: ${formatShortDate(entry.entryTimeMillis)}")
    add("Site: $sitePart")
    add("Kaam: ${entry.category}")
    add("Party: ${entry.party}")
    if (entry.detail.isNotBlank()) add("Detail: ${entry.detail}")
    add("Kitna Diya: *${formatInr(entry.paidAmount)}* (${formatPaymentMode(entry.paymentMode)})$baakiLine")
  }.joinToString("\n")

  val waIntent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_TEXT, lines)
    setPackage("com.whatsapp")
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  try {
    context.startActivity(waIntent)
  } catch (_: Exception) {
    val fallback = Intent.createChooser(
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, lines)
      },
      "Share Payment Slip",
    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    context.startActivity(fallback)
  }
}

suspend fun exportAndShareCsv(
  context: Context,
  entries: List<HisabEntry>,
  fileTag: String,
): Result<Unit> {
  if (entries.isEmpty()) {
    return Result.failure(IllegalStateException("Export karne ke liye koi entry nahi hai."))
  }
  val csvFileResult =
    withContext(Dispatchers.IO) {
      try {
        val sorted = entries.sortedBy { it.entryTimeMillis }
        fun q(v: String) = "\"${v.replace("\"", "\"\"")}\""
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(
          listOf("Date", "Site", "Sub-Site", "Category", "Party", "Quantity", "Unit", "Detail", "Payment Mode", "Kitna Diya (INR)")
            .joinToString(",") { q(it) }
        )
        sorted.forEach { e ->
          val parsed = parseEntryQtyUnit(e)
          sb.appendLine(
            listOf(
              formatShortDate(e.entryTimeMillis),
              e.siteName,
              e.subSiteName ?: "Main / General",
              e.category,
              e.party,
              parsed.qty,
              if (parsed.qty.isNotBlank()) parsed.unit else "",
              e.detail,
              normalizePaymentMode(e.paymentMode),
              e.paidAmount.toString(),
            ).joinToString(",") { q(it) }
          )
        }
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeTag = fileTag.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24).ifEmpty { "All" }
        val file = File(reportsDir, "SiteKhata_${safeTag}_${System.currentTimeMillis()}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        Result.success(file)
      } catch (t: Throwable) {
        Result.failure(t)
      }
    }

  val file = csvFileResult.getOrElse { return Result.failure(it) }
  return withContext(Dispatchers.Main) {
    try {
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "SiteKhata Excel CSV - $fileTag")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(intent, "Share or Save Excel (CSV)").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      })
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}

data class PdfProjectMeta(
  val gaavSite: String = "",
  val estimatedCost: String = "",
  val ekunAmount: Long = 0L,
  val yojanaLevel: String = "",
  val yojanaName: String = "",
  val workName: String = "",
  val workDetail: String = "",
  val tollPercent: Double = 0.0,
  val mistriName: String = "",
  val workMode: String = "",
)

data class PdfExportConfig(
  val headline: String,
  val filterSubtitle: String,
  val meta: PdfProjectMeta,
  val showMarathiBox: Boolean = true,
  val showSummaryCards: Boolean = true,
  val showCashOnline: Boolean = true,
  val showSubSiteCol: Boolean = true,
  val showModeCol: Boolean = true,
  val showRunningBaaki: Boolean = true,
  val siteObj: Site? = null,
  val subSitesForSite: List<SubSite> = emptyList(),
  val selectedSubSite: SubSite? = null,
  val isPartyFiltered: Boolean = false,
  val isCategoryFiltered: Boolean = false,
)

suspend fun generateAndShareHisabPdf(
  context: Context,
  config: PdfExportConfig,
  entries: List<HisabEntry>,
  preparedBy: String = DEFAULT_FIRM_NAME,
): Result<Unit> {
  if (entries.isEmpty()) {
    return Result.failure(IllegalStateException("Chuni gayi date/site mein koi entry nahi mili."))
  }

  val pdfFileResult =
    withContext(Dispatchers.IO) {
      val pdfDocument = PdfDocument()
      try {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 26f
        val contentWidth = pageWidth - margin * 2

        val sorted = entries.sortedBy { it.entryTimeMillis }
        val meta = config.meta
        val totalEkun =
          when {
            meta.ekunAmount > 0L -> meta.ekunAmount
            config.isPartyFiltered || config.isCategoryFiltered -> 0L
            config.selectedSubSite != null -> config.selectedSubSite.ekunAmount
            config.siteObj != null -> {
              val sum = config.subSitesForSite.sumOf { it.ekunAmount }
              if (sum > 0L) sum else config.siteObj.ekunAmount
            }
            else -> 0L
          }
        val totalPaid = sorted.sumOf { it.paidAmount }
        val totalBaaki: Long? = if (totalEkun > 0L) totalEkun - totalPaid else null
        val cashPaid = sorted.filter { normalizePaymentMode(it.paymentMode) == "CASH" }.sumOf { it.paidAmount }
        val onlinePaid = totalPaid - cashPaid
        val showRunning = config.showRunningBaaki && totalEkun > 0L && !config.isPartyFiltered && !config.isCategoryFiltered

        val navyPaint = Paint().apply { color = Color.parseColor("#0F2537"); style = Paint.Style.FILL }
        val lightBgPaint = Paint().apply { color = Color.parseColor("#F8FAFC"); style = Paint.Style.FILL }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#E2E8F0"); style = Paint.Style.FILL }
        val rowAltPaint = Paint().apply { color = Color.parseColor("#F8FAFC"); style = Paint.Style.FILL }
        val whiteFill = Paint().apply { color = Color.WHITE; style = Paint.Style.FILL }
        val navyStroke = Paint().apply { color = Color.parseColor("#0F2537"); style = Paint.Style.STROKE; strokeWidth = 1.6f }
        val borderPaint = Paint().apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 0.8f }

        val bannerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE; textSize = 16.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bannerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); textSize = 8.5f }
        val bannerRightBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE; textSize = 10.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.RIGHT
        }
        val bannerRightSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#CBD5E1"); textSize = 8f; textAlign = Paint.Align.RIGHT
        }

        val boldDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#0F172A"); textSize = 8.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldNavyLg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#0F2537"); textSize = 12.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldNavyWork = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#0F2537"); textSize = 11.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isUnderlineText = true; textAlign = Paint.Align.CENTER
        }
        val centerDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#0F172A"); textSize = 8.5f; textAlign = Paint.Align.CENTER
        }
        val rightBoldNavy = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#0F2537"); textSize = 9.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.RIGHT
        }
        val rightBigNavy = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#0F2537"); textSize = 13.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.RIGHT
        }
        val regularDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B"); textSize = 8.2f }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#475569"); textSize = 7.6f }
        val redAmtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#B91C1C"); textSize = 12.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val warnAmtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#C2410C"); textSize = 12.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val activeTagText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE; textSize = 8.2f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val dateFmt = SimpleDateFormat("dd MMM yy", Locale.ENGLISH)
        val genTime = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date())

        fun fitText(text: String, maxW: Float, paint: Paint): String {
          if (maxW <= 10f || paint.measureText(text) <= maxW) return text
          var end = text.length
          while (end > 1 && paint.measureText(text.substring(0, end) + "..") > maxW) end--
          return text.substring(0, end) + ".."
        }

        // Dynamic table columns
        class ColSpec(val title: String, val width: Float)
        val fixedCols = mutableListOf<ColSpec>()
        fixedCols.add(ColSpec("#", 22f))
        fixedCols.add(ColSpec("Date", 54f))
        if (config.showSubSiteCol) fixedCols.add(ColSpec(if (config.siteObj != null) "Sub-Site" else "Site / Sub", 68f))
        val catW = 86f
        val modeW = if (config.showModeCol) 38f else 0f
        val paidW = 64f
        val baakiW = if (showRunning) 64f else 0f
        val partyW = (contentWidth - fixedCols.sumOf { it.width.toDouble() }.toFloat() - catW - modeW - paidW - baakiW).coerceAtLeast(110f)

        val cols = mutableListOf<ColSpec>().apply {
          addAll(fixedCols)
          add(ColSpec("Party & Detail", partyW))
          add(ColSpec("Work / Category", catW))
          if (config.showModeCol) add(ColSpec("Mode", modeW))
          add(ColSpec("Kitna Diya", paidW))
          if (showRunning) add(ColSpec("Baaki", baakiW))
        }
        val colX = FloatArray(cols.size + 1)
        var cx = margin
        cols.forEachIndexed { idx, col ->
          colX[idx] = cx
          cx += col.width
        }
        colX[cols.size] = pageWidth - margin

        fun drawGridBorders(c: Canvas, topY: Float, bottomY: Float) {
          c.drawRect(margin, topY, pageWidth - margin, bottomY, borderPaint)
          for (i in 1 until colX.size - 1) c.drawLine(colX[i], topY, colX[i], bottomY, borderPaint)
        }

        fun drawTableHeader(c: Canvas, topY: Float): Float {
          val bottomY = topY + 21f
          c.drawRect(margin, topY, pageWidth - margin, bottomY, headerBgPaint)
          drawGridBorders(c, topY, bottomY)
          cols.forEachIndexed { i, col ->
            c.drawText(col.title, colX[i] + 3.5f, topY + 13.5f, boldDark)
          }
          return bottomY
        }

        fun drawPageFooter(c: Canvas, pageNum: Int) {
          val footerY = pageHeight - 22f
          c.drawLine(margin, footerY - 12f, margin + 150f, footerY - 12f, borderPaint)
          c.drawText("Prepared By: ${preparedBy.ifBlank { DEFAULT_FIRM_NAME }}", margin, footerY, boldDark)
          c.drawText("Page $pageNum", pageWidth / 2f - 14f, footerY, mutedPaint)
          c.drawLine(pageWidth - margin - 135f, footerY - 12f, pageWidth - margin, footerY - 12f, borderPaint)
          c.drawText("Authorized Sign / Seal", pageWidth - margin - 130f, footerY, boldDark)
        }

        var pageNumber = 1
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        // 1. TOP NAVY BANNER (Site/Sub-Site Headline — NO "SiteKhata")
        val bannerRect = RectF(margin, 24f, pageWidth - margin, 74f)
        canvas.drawRoundRect(bannerRect, 8f, 8f, navyPaint)
        canvas.drawText(fitText(config.headline, contentWidth - 155f, bannerTitlePaint), margin + 12f, 47f, bannerTitlePaint)
        canvas.drawText(fitText(config.filterSubtitle, contentWidth - 155f, bannerSubPaint), margin + 12f, 62f, bannerSubPaint)
        canvas.drawText(preparedBy.ifBlank { DEFAULT_FIRM_NAME }, pageWidth - margin - 12f, 45f, bannerRightBold)
        canvas.drawText(genTime, pageWidth - margin - 12f, 60f, bannerRightSub)

        var y = 84f

        // 2. EXACT 2-PART MARATHI PROJECT BOX (ESTIMATED COST TOP-RIGHT + EKUN AMOUNT BESIDE MISTRI)
        if (config.showMarathiBox) {
          val topH = 74f
          val botH = 38f
          val boxRect = RectF(margin, y, pageWidth - margin, y + topH + botH)
          canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + topH), 6f, 6f, lightBgPaint)
          canvas.drawRect(margin, y + topH, pageWidth - margin, y + topH + botH, whiteFill)
          canvas.drawRoundRect(boxRect, 6f, 6f, navyStroke)
          canvas.drawLine(margin, y + topH, pageWidth - margin, y + topH, navyStroke)

          val gaavText = meta.gaavSite.ifBlank {
            config.selectedSubSite?.name ?: config.siteObj?.name ?: "________"
          }
          val workText = meta.workName.ifBlank { "कामाचे नाव : ________" }
          val ekunText = if (totalEkun > 0L) formatInr(totalEkun) else "________"
          val estRaw = meta.estimatedCost.trim()
          val estText = when {
            estRaw.isEmpty() -> "________"
            estRaw.toLongOrNull() != null -> formatInr(estRaw.toLong())
            else -> estRaw
          }
          val tollAmt = calcTollAmount(totalEkun, meta.tollPercent)
          val tollStr = if (meta.tollPercent > 0.0) {
            "${formatQtyNum(meta.tollPercent)}%${if (tollAmt > 0L) " (${formatInr(tollAmt)})" else ""}"
          } else "________"

          // Top Left: Gaav, Rajyashasan Yojana, ZP / GP / PS levels
          canvas.drawText(fitText("गाव - Site = $gaavText", 185f, boldDark), margin + 10f, y + 15f, boldDark)
          canvas.drawText(fitText("राज्यशासन - योजना - ${meta.yojanaName}", 185f, boldDark), margin + 10f, y + 29f, boldDark)
          var lvlY = y + 43f
          YOJANA_LEVELS.forEach { lvl ->
            val sel = meta.yojanaLevel == lvl
            val prefix = if (sel) "[✓] " else "[ ] "
            canvas.drawText("$prefix$lvl", margin + 16f, lvlY, if (sel) boldDark else mutedPaint)
            lvlY += 11.5f
          }

          // Top Center: Underlined Work Name, Takkewari, Toll
          val centerX = margin + contentWidth * 0.52f
          canvas.drawText(fitText(workText, 175f, boldNavyWork), centerX, y + 24f, boldNavyWork)
          canvas.drawText(fitText("काम - टक्केवारी = ${meta.workDetail.ifBlank { "________" }}", 175f, centerDark), centerX, y + 42f, centerDark)
          canvas.drawText("Toll = $tollStr", centerX, y + 57f, centerDark)

          // Top Right: ESTIMATED COST :-
          canvas.drawText("ESTIMATED COST :-", pageWidth - margin - 10f, y + 22f, rightBoldNavy)
          canvas.drawText(fitText(estText, 130f, rightBigNavy), pageWidth - margin - 10f, y + 42f, rightBigNavy)

          // Bottom Left: Mistri / Thekedar + Ekun Amount RIGHT BESIDE IT
          val botMidY = y + topH + 23f
          val mistriText = "मिस्त्री / ठेकेदार नाव = ${meta.mistriName.ifBlank { "__________" }}"
          val totalInline = "एकूण अमाऊंट = $ekunText"
          val mistriW = boldDark.measureText(mistriText).coerceAtMost(175f)
          canvas.drawText(fitText(mistriText, 175f, boldDark), margin + 10f, botMidY, boldDark)
          canvas.drawText(fitText(totalInline, 145f, boldDark), margin + 10f + mistriW + 12f, botMidY, boldDark)

          // Bottom Right: Kaam - Thekadari Dili + Material Sahit | Aapan Swataha
          val rightEdge = pageWidth - margin - 10f
          canvas.drawText("काम - ठेकादारी दिली", rightEdge, y + topH + 14f, rightBoldNavy)

          val m1 = meta.workMode == WORK_MODES[0]
          val m2 = meta.workMode == WORK_MODES[1]
          val opt2Str = if (m2) "✓ आपण स्वतः" else "आपण स्वतः"
          val opt1Str = if (m1) "✓ मटेरियल सहित" else "मटेरियल सहित"
          val opt2W = (if (m2) activeTagText else mutedPaint).measureText(opt2Str) + 10f
          val opt1W = (if (m1) activeTagText else mutedPaint).measureText(opt1Str) + 10f
          val sepW = 12f
          val pillTop = y + topH + 19f
          val pillBot = y + topH + 33f

          val opt2Left = rightEdge - opt2W
          if (m2) canvas.drawRoundRect(RectF(opt2Left, pillTop, rightEdge, pillBot), 3f, 3f, navyPaint)
          canvas.drawText(opt2Str, opt2Left + 5f, pillBot - 3.5f, if (m2) activeTagText else mutedPaint)

          val sepX = opt2Left - sepW + 3f
          canvas.drawText("|", sepX, pillBot - 3.5f, boldDark)

          val opt1Right = opt2Left - sepW
          val opt1Left = opt1Right - opt1W
          if (m1) canvas.drawRoundRect(RectF(opt1Left, pillTop, opt1Right, pillBot), 3f, 3f, navyPaint)
          canvas.drawText(opt1Str, opt1Left + 5f, pillBot - 3.5f, if (m1) activeTagText else mutedPaint)

          y += topH + botH + 10f
        }

        // 3. ENTRIES TABLE
        y = drawTableHeader(canvas, y)
        var runningRem = totalEkun
        sorted.forEachIndexed { idx, entry ->
          val rowH = 26f
          if (y + rowH > pageHeight - 54f) {
            drawPageFooter(canvas, pageNumber)
            pdfDocument.finishPage(page)
            pageNumber++
            page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = drawTableHeader(canvas, 26f)
          }

          if (idx % 2 == 1) canvas.drawRect(margin, y, pageWidth - margin, y + rowH, rowAltPaint)
          drawGridBorders(canvas, y, y + rowH)
          if (showRunning) runningRem -= entry.paidAmount

          var cIdx = 0
          canvas.drawText("${idx + 1}", colX[cIdx++] + 3.5f, y + 15.5f, regularDark)
          canvas.drawText(dateFmt.format(Date(entry.entryTimeMillis)), colX[cIdx++] + 3.5f, y + 15.5f, regularDark)

          if (config.showSubSiteCol) {
            val subText =
              if (config.siteObj != null) entry.subSiteName ?: "Main / General"
              else entry.siteName + (entry.subSiteName?.let { " / $it" } ?: "")
            canvas.drawText(fitText(subText, cols[cIdx].width - 6f, regularDark), colX[cIdx] + 3.5f, y + 15.5f, regularDark)
            cIdx++
          }

          // Party & Detail
          val partyColW = cols[cIdx].width - 6f
          canvas.drawText(fitText(entry.party, partyColW, boldDark), colX[cIdx] + 3.5f, y + 11.5f, boldDark)
          if (entry.detail.isNotBlank()) {
            canvas.drawText(fitText(entry.detail, partyColW, mutedPaint), colX[cIdx] + 3.5f, y + 21.5f, mutedPaint)
          }
          cIdx++

          // Category
          canvas.drawText(fitText(entry.category, cols[cIdx].width - 6f, regularDark), colX[cIdx] + 3.5f, y + 15.5f, regularDark)
          cIdx++

          if (config.showModeCol) {
            canvas.drawText(shortPaymentModePdf(entry.paymentMode), colX[cIdx] + 3.5f, y + 15.5f, mutedPaint)
            cIdx++
          }

          // Kitna Diya
          canvas.drawText(fitText(formatInr(entry.paidAmount), cols[cIdx].width - 6f, boldDark), colX[cIdx] + 3.5f, y + 15.5f, boldDark)
          cIdx++

          if (showRunning) {
            canvas.drawText(fitText(formatBaakiDisplay(runningRem), cols[cIdx].width - 6f, boldDark), colX[cIdx] + 3.5f, y + 15.5f, boldDark)
          }

          y += rowH
        }

        // 4. SUMMARY CARDS BELOW THE ENTRIES TABLE (NO EXTRA BOTTOM TABLE TOTAL ROW)
        if (config.showSummaryCards) {
          val cardH = 48f
          if (y + cardH + 20f > pageHeight - 48f) {
            drawPageFooter(canvas, pageNumber)
            pdfDocument.finishPage(page)
            pageNumber++
            page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = 26f
          } else {
            y += 12f
          }

          val gap = 10f
          val cardW = (contentWidth - gap * 2) / 3f

          // Card 1: Total Ekun
          val r1 = RectF(margin, y, margin + cardW, y + cardH)
          canvas.drawRoundRect(r1, 6f, 6f, whiteFill)
          canvas.drawRoundRect(r1, 6f, 6f, borderPaint)
          canvas.drawText("TOTAL EKUN AMOUNT", r1.left + 8f, y + 14f, mutedPaint)
          canvas.drawText(if (totalEkun > 0L) formatInr(totalEkun) else "-", r1.left + 8f, y + 34f, boldNavyLg)

          // Card 2: Total Diya + Cash/Online
          val r2 = RectF(margin + cardW + gap, y, margin + cardW * 2 + gap, y + cardH)
          canvas.drawRoundRect(r2, 6f, 6f, whiteFill)
          canvas.drawRoundRect(r2, 6f, 6f, borderPaint)
          canvas.drawText("TOTAL DIYA (PAID) · ${sorted.size} Entries", r2.left + 8f, y + 14f, mutedPaint)
          canvas.drawText(formatInr(totalPaid), r2.left + 8f, y + 32f, redAmtPaint)
          if (config.showCashOnline) {
            canvas.drawText(fitText("Cash: ${formatInr(cashPaid)} | Online: ${formatInr(onlinePaid)}", cardW - 14f, mutedPaint), r2.left + 8f, y + 43f, mutedPaint)
          }

          // Card 3: Kitna Baaki
          val r3 = RectF(margin + (cardW + gap) * 2, y, pageWidth - margin, y + cardH)
          canvas.drawRoundRect(r3, 6f, 6f, whiteFill)
          canvas.drawRoundRect(r3, 6f, 6f, borderPaint)
          canvas.drawText("KITNA BAAKI (PENDING)", r3.left + 8f, y + 14f, mutedPaint)
          canvas.drawText(formatBaakiDisplay(totalBaaki), r3.left + 8f, y + 34f, warnAmtPaint)
        } else if (config.showCashOnline) {
          val stripH = 24f
          if (y + stripH + 14f > pageHeight - 48f) {
            drawPageFooter(canvas, pageNumber)
            pdfDocument.finishPage(page)
            pageNumber++
            page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = 26f
          } else {
            y += 10f
          }
          val rs = RectF(margin, y, pageWidth - margin, y + stripH)
          canvas.drawRoundRect(rs, 6f, 6f, lightBgPaint)
          canvas.drawRoundRect(rs, 6f, 6f, borderPaint)
          canvas.drawText("Entries: ${sorted.size}   |   Total Diya: ${formatInr(totalPaid)} (Cash: ${formatInr(cashPaid)} | Online: ${formatInr(onlinePaid)})", rs.left + 10f, y + 15f, boldDark)
        }

        drawPageFooter(canvas, pageNumber)
        pdfDocument.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeName = config.headline.replace(Regex("[^A-Za-z0-9]"), "_").take(24).ifEmpty { "Statement" }
        val pdfFile = File(reportsDir, "Hisab_${safeName}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(pdfFile).use { pdfDocument.writeTo(it) }
        Result.success(pdfFile)
      } catch (t: Throwable) {
        Result.failure(t)
      } finally {
        try { pdfDocument.close() } catch (_: Throwable) {}
      }
    }

  val pdfFile = pdfFileResult.getOrElse { return Result.failure(it) }
  return withContext(Dispatchers.Main) {
    try {
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "${config.headline} - $preparedBy")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(shareIntent, "Share or Save PDF Report").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      })
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}