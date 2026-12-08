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
import com.example.data.PassbookEvent
import com.example.data.formatInr
import com.example.data.shortCategoryName
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun compressUriToBase64(context: Context, uri: Uri): String? {
  return try {
    val inputStream = context.contentResolver.openInputStream(uri) ?: return null
    val original = BitmapFactory.decodeStream(inputStream)
    inputStream.close()
    if (original == null) return null

    val maxDim = 900
    val scale =
      if (original.width > maxDim || original.height > maxDim) {
        maxDim.toFloat() / maxOf(original.width, original.height).toFloat()
      } else {
        1f
      }
    val targetW = (original.width * scale).toInt().coerceAtLeast(1)
    val targetH = (original.height * scale).toInt().coerceAtLeast(1)
    val resized =
      if (scale < 1f) Bitmap.createScaledBitmap(original, targetW, targetH, true) else original

    val out = ByteArrayOutputStream()
    resized.compress(Bitmap.CompressFormat.JPEG, 65, out)
    val bytes = out.toByteArray()
    if (bytes.size > 550_000) return null
    Base64.encodeToString(bytes, Base64.NO_WRAP)
  } catch (e: Exception) {
    null
  }
}

fun decodeBase64ToBitmap(base64: String?): Bitmap? {
  if (base64.isNullOrBlank()) return null
  return try {
    val bytes = Base64.decode(base64, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
  } catch (e: Exception) {
    null
  }
}

fun generateAndShareHisabPdf(
  context: Context,
  siteTitle: String,
  periodLabel: String,
  events: List<PassbookEvent>,
  preparedBy: String = "Rohit Yeshi",
) {
  val pdfDocument = PdfDocument()
  val pageWidth = 595
  val pageHeight = 842
  val margin = 28f

  val totalBill = events.filter { !it.isPayment }.sumOf { it.amount }
  val totalPaid = events.filter { it.isPayment }.sumOf { it.amount }
  val totalBaaki = maxOf(0L, totalBill - totalPaid)
  val paidPct =
    if (totalBill > 0L) ((totalPaid.toDouble() / totalBill.toDouble()) * 100).toInt().coerceIn(0, 100)
    else 100

  val navyPaint = Paint().apply { color = Color.parseColor("#1B365D"); style = Paint.Style.FILL }
  val goldPaint = Paint().apply { color = Color.parseColor("#D4A017"); style = Paint.Style.FILL }
  val blueCardPaint = Paint().apply { color = Color.parseColor("#1E4E8C"); style = Paint.Style.FILL }
  val greenCardPaint = Paint().apply { color = Color.parseColor("#2E7D32"); style = Paint.Style.FILL }
  val redCardPaint = Paint().apply { color = Color.parseColor("#D84315"); style = Paint.Style.FILL }
  val lightBgPaint = Paint().apply { color = Color.parseColor("#F1F5F9"); style = Paint.Style.FILL }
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
      textSize = 16f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
  val subTitlePaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 9.5f
    }
  val boldDarkPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 9f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
  val regularDarkPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E293B")
      textSize = 8.5f
    }
  val whiteLabelPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 8.5f
    }
  val whiteBigPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 15f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

  val dateFmt = SimpleDateFormat("dd-MMM-yyyy", Locale.ENGLISH)
  val genTime = SimpleDateFormat("dd-MMM-yyyy hh:mm a", Locale.ENGLISH).format(Date())

  var pageNumber = 1
  var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
  var canvas: Canvas = page.canvas

  canvas.drawRect(0f, 0f, pageWidth.toFloat(), 56f, navyPaint)
  canvas.drawRect(0f, 56f, pageWidth.toFloat(), 59f, goldPaint)
  val brandPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 17f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
  canvas.drawText("SiteKhata", margin, 27f, brandPaint)
  canvas.drawText("Digital Construction & Site Ledger", margin, 43f, whiteLabelPaint)

  var y = 82f
  canvas.drawText("SITE HISAB-KITAB REPORT", margin, y, titlePaint)
  y += 14f

  val metaRect = RectF(margin, y, pageWidth - margin, y + 40f)
  canvas.drawRoundRect(metaRect, 6f, 6f, lightBgPaint)
  canvas.drawRoundRect(metaRect, 6f, 6f, borderPaint)
  canvas.drawText("Site: $siteTitle", margin + 10f, y + 15f, boldDarkPaint)
  canvas.drawText("Period: $periodLabel", margin + 10f, y + 30f, regularDarkPaint)
  canvas.drawText("Generated: $genTime", 325f, y + 15f, regularDarkPaint)
  canvas.drawText("Prepared By: $preparedBy", 325f, y + 30f, regularDarkPaint)
  y += 52f

  val gap = 10f
  val cardW = (pageWidth - margin * 2 - gap * 2) / 3f
  val cardH = 54f
  val cards =
    listOf(
      Triple("Total Bill Amount", formatInr(totalBill), blueCardPaint),
      Triple("Total Paid (Diya)", formatInr(totalPaid), greenCardPaint),
      Triple("Total Balance Due", formatInr(totalBaaki), redCardPaint),
    )
  cards.forEachIndexed { idx, (label, value, paint) ->
    val left = margin + idx * (cardW + gap)
    val rect = RectF(left, y, left + cardW, y + cardH)
    canvas.drawRoundRect(rect, 8f, 8f, paint)
    canvas.drawText(label, left + 10f, y + 18f, whiteLabelPaint)
    canvas.drawText(value, left + 10f, y + 40f, whiteBigPaint)
  }
  y += cardH + 16f

  val colX = floatArrayOf(margin, 94f, 214f, 304f, 368f, 432f, 498f, pageWidth - margin)
  val headers = listOf("Date", "Party / Details", "Work / Item", "Bill Amt", "Paid Amt", "Baaki", "Type")

  fun drawTableHeader(c: Canvas, topY: Float): Float {
    val hRect = RectF(margin, topY, pageWidth - margin, topY + 24f)
    c.drawRect(hRect, lightBgPaint)
    c.drawRect(hRect, borderPaint)
    headers.forEachIndexed { i, h ->
      c.drawText(h, colX[i] + 4f, topY + 15f, boldDarkPaint)
    }
    return topY + 24f
  }

  y = drawTableHeader(canvas, y)
  val sortedChronological = events.sortedBy { it.sortMillis }

  sortedChronological.forEachIndexed { idx, ev ->
    if (y > pageHeight - 95f) {
      pdfDocument.finishPage(page)
      pageNumber++
      page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
      canvas = page.canvas
      y = drawTableHeader(canvas, 32f)
    }

    val rowH = 26f
    val rowRect = RectF(margin, y, pageWidth - margin, y + rowH)
    if (idx % 2 == 1) canvas.drawRect(rowRect, rowAltPaint)
    canvas.drawRect(rowRect, borderPaint)

    val dateStr = dateFmt.format(Date(ev.sortMillis))
    val partyText = "${ev.party} (${ev.siteName})".take(22)
    val catText = shortCategoryName(ev.material).take(16)
    val billStr = if (!ev.isPayment) formatInr(ev.amount) else "-"
    val paidStr = if (ev.isPayment) formatInr(ev.amount) else "-"
    val baakiStr = formatInr(ev.baakiAfter)
    val typeStr = if (ev.isPayment) "PAID" else "BILL"

    canvas.drawText(dateStr, colX[0] + 4f, y + 16f, regularDarkPaint)
    canvas.drawText(partyText, colX[1] + 4f, y + 16f, boldDarkPaint)
    canvas.drawText(catText, colX[2] + 4f, y + 16f, regularDarkPaint)
    canvas.drawText(billStr, colX[3] + 4f, y + 16f, regularDarkPaint)
    canvas.drawText(paidStr, colX[4] + 4f, y + 16f, regularDarkPaint)
    canvas.drawText(baakiStr, colX[5] + 4f, y + 16f, boldDarkPaint)
    canvas.drawText(typeStr, colX[6] + 4f, y + 16f, boldDarkPaint)

    y += rowH
  }

  if (y > pageHeight - 95f) {
    pdfDocument.finishPage(page)
    pageNumber++
    page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
    canvas = page.canvas
    y = 32f
  }
  val totRect = RectF(margin, y, pageWidth - margin, y + 26f)
  canvas.drawRect(totRect, lightBgPaint)
  canvas.drawRect(totRect, borderPaint)
  canvas.drawText("TOTAL SUMMARY", colX[0] + 4f, y + 16f, boldDarkPaint)
  canvas.drawText(formatInr(totalBill), colX[3] + 4f, y + 16f, boldDarkPaint)
  canvas.drawText(formatInr(totalPaid), colX[4] + 4f, y + 16f, boldDarkPaint)
  canvas.drawText(formatInr(totalBaaki), colX[5] + 4f, y + 16f, boldDarkPaint)
  canvas.drawText("$paidPct% Paid", colX[6] + 4f, y + 16f, boldDarkPaint)
  y += 38f

  val catBreakdown =
    sortedChronological
      .groupBy { shortCategoryName(it.material) }
      .map { (cat, list) ->
        val b = list.filter { !it.isPayment }.sumOf { it.amount }
        val p = list.filter { it.isPayment }.sumOf { it.amount }
        "$cat: Bill ${formatInr(b)} / Paid ${formatInr(p)}"
      }
      .take(6)
      .joinToString("  |  ")

  if (catBreakdown.isNotEmpty() && y < pageHeight - 75f) {
    val catRect = RectF(margin, y, pageWidth - margin, y + 34f)
    canvas.drawRoundRect(catRect, 6f, 6f, lightBgPaint)
    canvas.drawRoundRect(catRect, 6f, 6f, borderPaint)
    canvas.drawText("Category Summary:", margin + 8f, y + 13f, boldDarkPaint)
    canvas.drawText(catBreakdown.take(98), margin + 8f, y + 26f, subTitlePaint)
  }

  val footerY = pageHeight - 28f
  canvas.drawLine(margin, footerY - 14f, margin + 130f, footerY - 14f, borderPaint)
  canvas.drawText("Prepared By: $preparedBy", margin, footerY, boldDarkPaint)
  canvas.drawLine(pageWidth - margin - 130f, footerY - 14f, pageWidth - margin, footerY - 14f, borderPaint)
  canvas.drawText("Authorized Sign / Seal", pageWidth - margin - 125f, footerY, boldDarkPaint)

  pdfDocument.finishPage(page)

  val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
  val safeName = siteTitle.replace(Regex("[^A-Za-z0-9]"), "_").take(20)
  val pdfFile = File(reportsDir, "SiteKhata_${safeName}_${System.currentTimeMillis()}.pdf")
  FileOutputStream(pdfFile).use { pdfDocument.writeTo(it) }
  pdfDocument.close()

  val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
  val shareIntent =
    Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, "SiteKhata Report - $siteTitle ($periodLabel)")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  context.startActivity(Intent.createChooser(shareIntent, "Share or Save SiteKhata PDF"))
}
