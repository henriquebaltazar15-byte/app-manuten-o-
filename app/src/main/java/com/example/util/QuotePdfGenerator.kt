package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.CompanyProfile
import com.example.model.MaterialResponsibility
import com.example.model.Quote
import java.io.File
import java.io.FileOutputStream

object QuotePdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun generateQuotePdf(
        context: Context,
        quote: Quote,
        company: CompanyProfile
    ): File {
        val dir = File(context.filesDir, "pdfs").apply { mkdirs() }
        val safeNumber = quote.quoteNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outputFile = File(dir, "Orcamento_${safeNumber}.pdf")

        val pdf = PdfDocument()
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#16181D") }
        val orangePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F97316") }
        val lightSurfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F7F8FA") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E5EB")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitleWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 9.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16181D")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B303A")
            textSize = 9.5f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16181D")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 8.5f
        }

        fun newPage() {
            pdf.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            page = pdf.startPage(pageInfo)
            canvas = page.canvas
        }

        // Top Header Banner
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, darkPaint)
        canvas.drawRect(0f, 92f, PAGE_WIDTH.toFloat(), 96f, orangePaint)

        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_company_logo)
        if (logoBitmap != null) {
            val destRect = RectF(MARGIN, 18f, MARGIN + 58f, 76f)
            canvas.drawRoundRect(destRect, 8f, 8f, Paint().apply { color = Color.WHITE })
            canvas.drawBitmap(
                logoBitmap,
                Rect(0, 0, logoBitmap.width, logoBitmap.height),
                RectF(MARGIN + 3f, 21f, MARGIN + 55f, 73f),
                null
            )
            logoBitmap.recycle()
        }

        val headerTextX = MARGIN + 70f
        canvas.drawText(company.companyName.ifBlank { "Reforma Pro" }, headerTextX, 38f, titlePaint)
        val contactLine = listOfNotNull(
            company.phone.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
            company.whatsapp.takeIf { it.isNotBlank() }?.let { "WhatsApp: $it" }
        ).joinToString("  •  ").ifBlank { "Serviços e Reformas Residenciais" }
        canvas.drawText(contactLine, headerTextX, 54f, subtitleWhitePaint)
        val extraCompany = listOfNotNull(
            company.documentNumber.takeIf { it.isNotBlank() },
            company.email.takeIf { it.isNotBlank() }
        ).joinToString("  •  ")
        if (extraCompany.isNotBlank()) {
            canvas.drawText(extraCompany, headerTextX, 68f, subtitleWhitePaint)
        }

        // Quote badge on right
        val badgeW = 148f
        val badgeX = PAGE_WIDTH - MARGIN - badgeW
        canvas.drawRoundRect(RectF(badgeX, 18f, PAGE_WIDTH - MARGIN, 76f), 8f, 8f, orangePaint)
        canvas.drawText("ORÇAMENTO", badgeX + 12f, 36f, Paint(titlePaint).apply { textSize = 10f })
        canvas.drawText(quote.quoteNumber.ifBlank { "ORC-0001" }, badgeX + 12f, 54f, Paint(titlePaint).apply { textSize = 14f })
        canvas.drawText("Emissão: ${formatDate(quote.issueDateMillis)}", badgeX + 12f, 68f, Paint(titlePaint).apply { textSize = 8.5f })

        var y = 114f

        // Client & Work Info Box
        val clientBoxH = 78f
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + clientBoxH), 8f, 8f, lightSurfacePaint)
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + clientBoxH), 8f, 8f, borderPaint)
        canvas.drawText("DADOS DO CLIENTE E DA OBRA", MARGIN + 12f, y + 18f, sectionPaint)
        canvas.drawText("Cliente: ${quote.clientName.ifBlank { "Não informado" }}", MARGIN + 12f, y + 34f, boldBodyPaint)
        val clientContact = listOfNotNull(
            quote.clientPhone.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
            quote.clientWhatsapp.takeIf { it.isNotBlank() }?.let { "WhatsApp: $it" }
        ).joinToString("  •  ")
        if (clientContact.isNotBlank()) {
            canvas.drawText(clientContact, MARGIN + 12f, y + 48f, bodyPaint)
        }
        canvas.drawText(
            "Endereço: ${quote.serviceAddress.ifBlank { "A definir" }.take(78)}",
            MARGIN + 12f,
            y + 62f,
            bodyPaint
        )
        canvas.drawText(
            "Validade: ${formatDate(quote.validUntilMillis)}",
            PAGE_WIDTH - MARGIN - 125f,
            y + 34f,
            boldBodyPaint
        )
        y += clientBoxH + 16f

        // Title & Description
        canvas.drawText(quote.title, MARGIN, y, Paint(sectionPaint).apply { textSize = 13f })
        y += 16f
        val matResp = MaterialResponsibility.fromName(quote.materialResponsibility).label
        canvas.drawText("Materiais: $matResp", MARGIN, y, mutedPaint)
        y += 14f
        if (quote.generalDescription.isNotBlank()) {
            y = drawWrappedText(canvas, quote.generalDescription, MARGIN, y, PAGE_WIDTH - 2 * MARGIN, bodyPaint, 13f)
            y += 10f
        }

        // Items Table Header
        fun drawTableHeader(startY: Float): Float {
            canvas.drawRect(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 22f, darkPaint)
            val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("ETAPA / SERVIÇO", MARGIN + 8f, startY + 14f, thPaint)
            canvas.drawText("QTD", 322f, startY + 14f, thPaint)
            canvas.drawText("M. OBRA", 376f, startY + 14f, thPaint)
            canvas.drawText("MAT.", 438f, startY + 14f, thPaint)
            canvas.drawText("TOTAL", 500f, startY + 14f, thPaint)
            return startY + 24f
        }

        y = drawTableHeader(y)

        var currentStage = ""
        quote.items.forEachIndexed { idx, item ->
            if (y > PAGE_HEIGHT - 140f) {
                newPage()
                y = 44f
                y = drawTableHeader(y)
            }

            if (item.stageName.isNotBlank() && item.stageName != currentStage) {
                currentStage = item.stageName
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 18f, Paint().apply { color = Color.parseColor("#FFEDD5") })
                canvas.drawText(
                    currentStage.uppercase().take(70),
                    MARGIN + 8f,
                    y + 12.5f,
                    Paint(boldBodyPaint).apply { color = Color.parseColor("#EA580C"); textSize = 8.5f }
                )
                y += 20f
            }

            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f, lightSurfacePaint)
            }
            canvas.drawText(item.serviceName.take(40), MARGIN + 8f, y + 12f, boldBodyPaint)
            if (item.description.isNotBlank()) {
                canvas.drawText(item.description.take(46), MARGIN + 8f, y + 22f, mutedPaint)
            }
            val unitShort = com.example.model.MeasureUnit.fromLabel(item.unit).shortLabel
            canvas.drawText("${formatNumberBr(item.quantity)} $unitShort", 322f, y + 14f, bodyPaint)
            canvas.drawText(formatCurrency(item.laborUnitPrice), 376f, y + 14f, bodyPaint)
            val matVal = if (quote.materialResponsibility == MaterialResponsibility.CLIENTE.name) 0.0 else item.materialUnitPrice
            canvas.drawText(formatCurrency(matVal), 438f, y + 14f, bodyPaint)
            val rowTotal = item.quantity * (item.laborUnitPrice + matVal)
            canvas.drawText(formatCurrency(rowTotal), 500f, y + 14f, boldBodyPaint)
            canvas.drawLine(MARGIN, y + 26f, PAGE_WIDTH - MARGIN, y + 26f, borderPaint)
            y += 27f
        }

        if (y > PAGE_HEIGHT - 220f) {
            newPage()
            y = 44f
        }

        y += 12f
        // Financial Totals Box
        val totalsX = 330f
        val totalsBoxH = 104f
        canvas.drawRoundRect(RectF(totalsX, y, PAGE_WIDTH - MARGIN, y + totalsBoxH), 8f, 8f, lightSurfacePaint)
        canvas.drawRoundRect(RectF(totalsX, y, PAGE_WIDTH - MARGIN, y + totalsBoxH), 8f, 8f, borderPaint)

        var ty = y + 18f
        canvas.drawText("Total Mão de Obra:", totalsX + 12f, ty, bodyPaint)
        canvas.drawText(formatCurrency(quote.laborTotal), PAGE_WIDTH - MARGIN - 80f, ty, boldBodyPaint)
        ty += 15f
        canvas.drawText("Total Materiais:", totalsX + 12f, ty, bodyPaint)
        canvas.drawText(formatCurrency(quote.materialTotal), PAGE_WIDTH - MARGIN - 80f, ty, boldBodyPaint)
        ty += 15f
        canvas.drawText("Desconto / Acréscimos:", totalsX + 12f, ty, bodyPaint)
        val delta = quote.additions - quote.discount
        val deltaLabel = if (delta >= 0) "+${formatCurrency(delta)}" else formatCurrency(delta)
        canvas.drawText(deltaLabel, PAGE_WIDTH - MARGIN - 80f, ty, bodyPaint)
        ty += 18f
        canvas.drawRect(totalsX + 6f, ty - 10f, PAGE_WIDTH - MARGIN - 6f, ty + 20f, orangePaint)
        canvas.drawText("VALOR FINAL:", totalsX + 14f, ty + 9f, Paint(titlePaint).apply { textSize = 10.5f })
        canvas.drawText(formatCurrency(quote.totalAmount), PAGE_WIDTH - MARGIN - 88f, ty + 9f, Paint(titlePaint).apply { textSize = 11f })

        // Left side Terms & Payment
        var ly = y + 12f
        if (quote.estimatedDeadline.isNotBlank()) {
            canvas.drawText("Prazo estimado: ${quote.estimatedDeadline}", MARGIN, ly, boldBodyPaint)
            ly += 15f
        }
        if (quote.paymentMethod.isNotBlank()) {
            canvas.drawText("Pagamento: ${quote.paymentMethod}", MARGIN, ly, bodyPaint)
            ly += 15f
        }
        if (quote.warranty.isNotBlank()) {
            canvas.drawText("Garantia: ${quote.warranty}", MARGIN, ly, bodyPaint)
            ly += 15f
        }

        y = maxOf(y + totalsBoxH + 16f, ly + 10f)

        if (quote.notes.isNotBlank()) {
            canvas.drawText("OBSERVAÇÕES", MARGIN, y, sectionPaint)
            y += 14f
            y = drawWrappedText(canvas, quote.notes, MARGIN, y, PAGE_WIDTH - 2 * MARGIN, bodyPaint, 13f)
            y += 12f
        }

        val approvalTerms = company.defaultTerms.ifBlank {
            "Orçamento válido até a data indicada. Aprovação autoriza o início dos serviços conforme condições descritas."
        }
        canvas.drawText("TERMOS DE APROVAÇÃO", MARGIN, y, sectionPaint)
        y += 13f
        y = drawWrappedText(canvas, approvalTerms, MARGIN, y, PAGE_WIDTH - 2 * MARGIN, mutedPaint, 12f)
        y += 34f

        if (y > PAGE_HEIGHT - 60f) {
            newPage()
            y = 80f
        }

        // Signature lines
        canvas.drawLine(MARGIN, y, MARGIN + 220f, y, darkPaint)
        canvas.drawText("Assinatura do Cliente", MARGIN, y + 14f, mutedPaint)

        canvas.drawLine(PAGE_WIDTH - MARGIN - 190f, y, PAGE_WIDTH - MARGIN, y, darkPaint)
        canvas.drawText("Data de Aprovação: ____/____/______", PAGE_WIDTH - MARGIN - 190f, y + 14f, mutedPaint)

        pdf.finishPage(page)
        FileOutputStream(outputFile).use { out -> pdf.writeTo(out) }
        pdf.close()
        return outputFile
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float
    ): Float {
        var y = startY
        text.split("\n").forEach { paragraph ->
            val words = paragraph.split(" ")
            var line = ""
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    line = candidate
                } else {
                    canvas.drawText(line, x, y, paint)
                    y += lineHeight
                    line = word
                }
            }
            if (line.isNotEmpty()) {
                canvas.drawText(line, x, y, paint)
                y += lineHeight
            }
        }
        return y
    }

    fun renderPdfPages(file: File): List<Bitmap> {
        if (!file.exists()) return emptyList()
        val bitmaps = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val bmp = Bitmap.createBitmap(
                            page.width * 2,
                            page.height * 2,
                            Bitmap.Config.ARGB_8888
                        )
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        return bitmaps
    }

    fun savePdfToDownloads(context: Context, pdfFile: File): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, pdfFile.name)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ReformaPro")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    pdfFile.inputStream().use { input -> input.copyTo(out) }
                }
                uri
            } else {
                getPdfUri(context, pdfFile)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun getPdfUri(context: Context, pdfFile: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)

    fun sharePdf(context: Context, pdfFile: File, title: String) {
        val uri = getPdfUri(context, pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartilhar orçamento em PDF"))
    }

    fun sendPdfViaWhatsApp(context: Context, pdfFile: File, phoneRaw: String, message: String) {
        val uri = getPdfUri(context, pdfFile)
        val digits = phoneRaw.filter { it.isDigit() }
        val jid = if (digits.isNotBlank()) {
            val withCountry = if (digits.length in 10..11) "55$digits" else digits
            "$withCountry@s.whatsapp.net"
        } else null

        val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in waPackages) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                setPackage(pkg)
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, message)
                if (jid != null) putExtra("jid", jid)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                return
            }
        }
        sharePdf(context, pdfFile, message)
    }
}
