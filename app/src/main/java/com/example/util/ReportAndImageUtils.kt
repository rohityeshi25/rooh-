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
import com.example.data.HisabEntry
import com.example.data.formatInr
import com.example.data.shortCategoryName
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
      while ((opts.outWidth / sample) > 1400 || (opts.outHeight / sample) > 1400) {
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
  val utcCalStart =
    Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = startUtcMillis }
  val localStart =
    Calendar.getInstance().apply {
      set(Calendar.YEAR, utcCalStart.get(Calendar.YEAR))
      set(Calendar.MONTH, utcCalStart.get(Calendar.MONTH))
      set(Calendar.DAY_OF_MONTH, utcCalStart.get(Calendar.DAY_OF_MONTH))
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis

  val resolvedEndUtc = endUtcMillis ?: startUtcMillis
  val utcCalEnd =
    Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = resolvedEndUtc }
  val localEnd =
    Calendar.getInstance().apply {
      set(Calendar.YEAR, utcCalEnd.get(Calendar.YEAR))
      set(Calendar.MONTH, utcCalEnd.get(Calendar.MONTH))
      set(Calendar.DAY_OF_MONTH, utcCalEnd.get(Calendar.DAY_OF_MONTH))
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 59)
      set(Calendar.SECOND, 59)
      set(Calendar.MILLISECOND, 999)
    }.timeInMillis

  return if (localEnd >= localStart) localStart to localEnd else localEnd to localStart
}

private data class PdfRow(
  val sortMillis: Long,
  val partyAndSite: String,
  val detail: String,
  val categoryShort: String,
  val modeShort: String,
  val billAmt: Long,
  val paidAmt: Long,
  val baakiAfter: Long,
  val typeLabel: String,
)

suspend fun generateAndShareHisabPdf(
  context: Context,
  siteTitle: String,
  periodLabel: String,
  entries: List<HisabEntry>,
  preparedBy: String = "Rohit Yeshi",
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
        val margin = 28f

        // Direct math from raw entries (100% accurate, independent of UI filter chips)
        val totalBill = entries.sumOf { it.billAmount }
        val totalPaid = entries.sumOf { it.paidAmount }
        val totalBaaki = maxOf(0L, totalBill - totalPaid)
        val paidPct =
          if (totalBill > 0L) ((totalPaid.toDouble() / totalBill.toDouble()) * 100.0).toInt().coerceIn(0, 100)
          else 100

        // Build chronological passbook rows with running baaki
        val sortedEntries = entries.sortedBy { it.entryTimeMillis }
        val runningBaaki = mutableMapOf<Pair<String, String>, Long>()
        val rows = mutableListOf<PdfRow>()

        sortedEntries.forEach { entry ->
          val key = entry.siteId to entry.category
          val prev = runningBaaki[key] ?: 0L
          val partySite = "${entry.party} (${entry.siteName})"
          val catShort = shortCategoryName(entry.category)

          if (entry.entryType == "BILL") {
            val afterBill = prev + entry.billAmount
            runningBaaki[key] = afterBill
            rows.add(
              PdfRow(
                sortMillis = entry.entryTimeMillis,
                partyAndSite = partySite,
                detail = entry.detail.ifBlank { "Naya Bill" },
                categoryShort = catShort,
                modeShort = "-",
                billAmt = entry.billAmount,
                paidAmt = 0L,
                baakiAfter = afterBill,
                typeLabel = "BILL",
              )
            )
            if (entry.paidAmount > 0L) {
              val afterPay = maxOf(0L, afterBill - entry.paidAmount)
              runningBaaki[key] = afterPay
              val isFull = entry.paidAmount >= entry.billAmount || afterPay == 0L
              val payPrefix = if (isFull) "Full paid" else "Part paid"
              val payDetail =
                if (entry.detail.isNotBlank()) "$payPrefix (${entry.detail})" else payPrefix
              rows.add(
                PdfRow(
                  sortMillis = entry.entryTimeMillis + 1L,
                  partyAndSite = partySite,
                  detail = payDetail,
                  categoryShort = catShort,
                  modeShort = shortPaymentModePdf(entry.paymentMode),
                  billAmt = 0L,
                  paidAmt = entry.paidAmount,
                  baakiAfter = afterPay,
                  typeLabel = "PAID",
                )
              )
            }
          } else {
            val afterPay = maxOf(0L, prev - entry.paidAmount)
            runningBaaki[key] = afterPay
            rows.add(
              PdfRow(
                sortMillis = entry.entryTimeMillis,
                partyAndSite = partySite,
                detail = entry.detail.ifBlank { if (afterPay == 0L) "Full payment" else "Baaki payment" },
                categoryShort = catShort,
                modeShort = shortPaymentModePdf(entry.paymentMode),
                billAmt = 0L,
                paidAmt = entry.paidAmount,
                baakiAfter = afterPay,
                typeLabel = "PAID",
              )
            )
          }
        }

        val navyPaint = Paint().apply { color = Color.parseColor("#0F2537"); style = Paint.Style.FILL }
        val goldPaint = Paint().apply { color = Color.parseColor("#D4A017"); style = Paint.Style.FILL }
        val emeraldPaint = Paint().apply { color = Color.parseColor("#0D9468"); style = Paint.Style.FILL }
        val rustPaint = Paint().apply { color = Color.parseColor("#C2410C"); style = Paint.Style.FILL }
        val lightBgPaint = Paint().apply { color = Color.parseColor("#EFF4F9"); style = Paint.Style.FILL }
        val rowAltPaint = Paint().apply { color = Color.parseColor("#F8FAFC"); style = Paint.Style.FILL }
        val borderPaint =
          Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
          }

        val titlePaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          }
        val boldDarkPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          }
        val regularDarkPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 8f
          }
        val mutedPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 7.4f
          }
        val paidGreenPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D9468")
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          }
        val whiteLabelPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
          }
        val whiteBigPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          }
        val brandPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          }

        val dateFmt = SimpleDateFormat("dd-MMM-yy", Locale.ENGLISH)
        val genTime = SimpleDateFormat("dd-MMM-yyyy hh:mm a", Locale.ENGLISH).format(Date())

        val colX = floatArrayOf(margin, 80f, 216f, 296f, 332f, 398f, 464f, 530f, pageWidth - margin)
        val headers = listOf("Date", "Party & Detail", "Work / Item", "Mode", "Bill Amt", "Paid Amt", "Baaki", "Type")

        fun fitText(text: String, maxWidth: Float, paint: Paint): String {
          if (paint.measureText(text) <= maxWidth) return text
          var end = text.length
          while (end > 1 && paint.measureText(text.substring(0, end) + "...") > maxWidth) {
            end--
          }
          return text.substring(0, end) + "..."
        }

        fun drawGridBorders(c: Canvas, topY: Float, bottomY: Float) {
          c.drawRect(margin, topY, pageWidth - margin, bottomY, borderPaint)
          for (i in 1 until colX.size - 1) {
            c.drawLine(colX[i], topY, colX[i], bottomY, borderPaint)
          }
        }

        fun drawTableHeader(c: Canvas, topY: Float): Float {
          val bottomY = topY + 22f
          c.drawRect(margin, topY, pageWidth - margin, bottomY, lightBgPaint)
          drawGridBorders(c, topY, bottomY)
          headers.forEachIndexed { i, h ->
            c.drawText(h, colX[i] + 3.5f, topY + 14f, boldDarkPaint)
          }
          return bottomY
        }

        fun drawPageFooter(c: Canvas, pageNum: Int) {
          val footerY = pageHeight - 24f
          c.drawLine(margin, footerY - 14f, margin + 140f, footerY - 14f, borderPaint)
          c.drawText("Prepared By: $preparedBy", margin, footerY, boldDarkPaint)
          c.drawText("Page $pageNum", pageWidth / 2f - 14f, footerY, mutedPaint)
          c.drawLine(pageWidth - margin - 135f, footerY - 14f, pageWidth - margin, footerY - 14f, borderPaint)
          c.drawText("Authorized Sign / Seal", pageWidth - margin - 130f, footerY, boldDarkPaint)
        }

        var pageNumber = 1
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas

        // Header banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 54f, navyPaint)
        canvas.drawRect(0f, 54f, pageWidth.toFloat(), 57f, goldPaint)
        canvas.drawText("SiteKhata", margin, 26f, brandPaint)
        canvas.drawText("Verified Construction Ledger & Audit Statement", margin, 42f, whiteLabelPaint)

        var y = 78f
        canvas.drawText("SITE HISAB-KITAB STATEMENT", margin, y, titlePaint)
        y += 12f

        val metaRect = RectF(margin, y, pageWidth - margin, y + 38f)
        canvas.drawRoundRect(metaRect, 6f, 6f, lightBgPaint)
        canvas.drawRoundRect(metaRect, 6f, 6f, borderPaint)
        canvas.drawText(fitText("Site: $siteTitle", 275f, boldDarkPaint), margin + 9f, y + 14f, boldDarkPaint)
        canvas.drawText(fitText("Period: $periodLabel", 275f, regularDarkPaint), margin + 9f, y + 29f, regularDarkPaint)
        canvas.drawText("Generated: $genTime", 322f, y + 14f, regularDarkPaint)
        canvas.drawText("Prepared By: $preparedBy", 322f, y + 29f, regularDarkPaint)
        y += 48f

        val gap = 10f
        val cardW = (pageWidth - margin * 2 - gap * 2) / 3f
        val cardH = 50f
        val cards =
          listOf(
            Triple("Total Bill Amount", formatInr(totalBill), navyPaint),
            Triple("Total Paid (Diya)", formatInr(totalPaid), emeraldPaint),
            Triple("Total Balance Due", formatInr(totalBaaki), rustPaint),
          )
        cards.forEachIndexed { idx, (label, value, paint) ->
          val left = margin + idx * (cardW + gap)
          val rect = RectF(left, y, left + cardW, y + cardH)
          canvas.drawRoundRect(rect, 8f, 8f, paint)
          canvas.drawText(label, left + 10f, y + 17f, whiteLabelPaint)
          canvas.drawText(value, left + 10f, y + 38f, whiteBigPaint)
        }
        y += cardH + 14f

        y = drawTableHeader(canvas, y)

        rows.forEachIndexed { idx, row ->
          val rowH = 28f
          if (y + rowH > pageHeight - 62f) {
            drawPageFooter(canvas, pageNumber)
            pdfDocument.finishPage(page)
            pageNumber++
            page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = drawTableHeader(canvas, 28f)
          }

          if (idx % 2 == 1) {
            canvas.drawRect(margin, y, pageWidth - margin, y + rowH, rowAltPaint)
          }
          drawGridBorders(canvas, y, y + rowH)

          val dateStr = dateFmt.format(Date(row.sortMillis))
          val partyLine = fitText(row.partyAndSite, (colX[2] - colX[1]) - 7f, boldDarkPaint)
          val detailLine = fitText(row.detail, (colX[2] - colX[1]) - 7f, mutedPaint)
          val catStr = fitText(row.categoryShort, (colX[3] - colX[2]) - 7f, regularDarkPaint)
          val billStr = if (row.billAmt > 0L) formatInr(row.billAmt) else "-"
          val paidStr = if (row.paidAmt > 0L) formatInr(row.paidAmt) else "-"
          val baakiStr = formatInr(row.baakiAfter)

          canvas.drawText(dateStr, colX[0] + 3.5f, y + 16f, regularDarkPaint)
          canvas.drawText(partyLine, colX[1] + 3.5f, y + 12f, boldDarkPaint)
          canvas.drawText(detailLine, colX[1] + 3.5f, y + 23f, mutedPaint)
          canvas.drawText(catStr, colX[2] + 3.5f, y + 16f, regularDarkPaint)
          canvas.drawText(row.modeShort, colX[3] + 3.5f, y + 16f, mutedPaint)
          canvas.drawText(fitText(billStr, (colX[5] - colX[4]) - 6f, regularDarkPaint), colX[4] + 3.5f, y + 16f, regularDarkPaint)
          canvas.drawText(
            fitText(paidStr, (colX[6] - colX[5]) - 6f, paidGreenPaint),
            colX[5] + 3.5f,
            y + 16f,
            if (row.paidAmt > 0L) paidGreenPaint else regularDarkPaint,
          )
          canvas.drawText(fitText(baakiStr, (colX[7] - colX[6]) - 6f, boldDarkPaint), colX[6] + 3.5f, y + 16f, boldDarkPaint)
          canvas.drawText(
            row.typeLabel,
            colX[7] + 3.5f,
            y + 16f,
            if (row.typeLabel == "PAID") paidGreenPaint else boldDarkPaint,
          )

          y += rowH
        }

        // Totals Row
        if (y + 26f > pageHeight - 62f) {
          drawPageFooter(canvas, pageNumber)
          pdfDocument.finishPage(page)
          pageNumber++
          page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
          canvas = page.canvas
          y = 28f
        }
        canvas.drawRect(margin, y, pageWidth - margin, y + 24f, lightBgPaint)
        drawGridBorders(canvas, y, y + 24f)
        canvas.drawText("TOTAL SUMMARY", colX[0] + 3.5f, y + 15f, boldDarkPaint)
        canvas.drawText(fitText(formatInr(totalBill), (colX[5] - colX[4]) - 6f, boldDarkPaint), colX[4] + 3.5f, y + 15f, boldDarkPaint)
        canvas.drawText(fitText(formatInr(totalPaid), (colX[6] - colX[5]) - 6f, paidGreenPaint), colX[5] + 3.5f, y + 15f, paidGreenPaint)
        canvas.drawText(fitText(formatInr(totalBaaki), (colX[7] - colX[6]) - 6f, boldDarkPaint), colX[6] + 3.5f, y + 15f, boldDarkPaint)
        canvas.drawText("$paidPct%", colX[7] + 3.5f, y + 15f, boldDarkPaint)
        y += 34f

        // Multi-line Category Summary (Never truncated)
        val categoryItems =
          sortedEntries
            .groupBy { shortCategoryName(it.category) }
            .map { (cat, list) ->
              val b = list.sumOf { it.billAmount }
              val p = list.sumOf { it.paidAmount }
              val bk = maxOf(0L, b - p)
              "$cat: Bill ${formatInr(b)} | Paid ${formatInr(p)} | Baaki ${formatInr(bk)}"
            }

        val maxBoxTextWidth = (pageWidth - margin * 2) - 18f
        val wrappedLines = mutableListOf<String>()
        var currentLine = ""
        categoryItems.forEach { item ->
          val candidate = if (currentLine.isEmpty()) item else "$currentLine   \u2022   $item"
          if (mutedPaint.measureText(candidate) <= maxBoxTextWidth) {
            currentLine = candidate
          } else {
            if (currentLine.isNotEmpty()) wrappedLines.add(currentLine)
            currentLine = item
          }
        }
        if (currentLine.isNotEmpty()) wrappedLines.add(currentLine)

        val boxHeight = 22f + wrappedLines.size * 12f
        if (y + boxHeight > pageHeight - 58f) {
          drawPageFooter(canvas, pageNumber)
          pdfDocument.finishPage(page)
          pageNumber++
          page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
          canvas = page.canvas
          y = 28f
        }

        if (wrappedLines.isNotEmpty()) {
          val catRect = RectF(margin, y, pageWidth - margin, y + boxHeight)
          canvas.drawRoundRect(catRect, 6f, 6f, lightBgPaint)
          canvas.drawRoundRect(catRect, 6f, 6f, borderPaint)
          canvas.drawText("Category-Wise Summary (${categoryItems.size} categories):", margin + 8f, y + 14f, boldDarkPaint)
          var lineY = y + 27f
          wrappedLines.forEach { line ->
            canvas.drawText(line, margin + 8f, lineY, mutedPaint)
            lineY += 12f
          }
        }

        drawPageFooter(canvas, pageNumber)
        pdfDocument.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeName = siteTitle.replace(Regex("[^A-Za-z0-9]"), "_").take(20)
        val pdfFile = File(reportsDir, "SiteKhata_${safeName}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(pdfFile).use { pdfDocument.writeTo(it) }
        Result.success(pdfFile)
      } catch (t: Throwable) {
        Result.failure(t)
      } finally {
        try {
          pdfDocument.close()
        } catch (_: Throwable) {
        }
      }
    }

  val pdfFile = pdfFileResult.getOrElse { return Result.failure(it) }
  return withContext(Dispatchers.Main) {
    try {
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
      val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "application/pdf"
          putExtra(Intent.EXTRA_STREAM, uri)
          putExtra(Intent.EXTRA_SUBJECT, "SiteKhata Report - $siteTitle ($periodLabel)")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      val chooser = Intent.createChooser(shareIntent, "Share or Save SiteKhata PDF")
      chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(chooser)
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}