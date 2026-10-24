package com.axiom.studio.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.axiom.studio.financial.AmortizationScheduleRow
import com.axiom.studio.history.HistoryRecord
import com.axiom.studio.stats.RegressionResult
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    fun generateAmortizationPdf(context: Context, schedule: List<AmortizationScheduleRow>, loanAmount: Double, rate: Double, years: Int): File? {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size in points
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint()
        paint.color = Color.BLACK
        paint.textSize = 18f
        paint.isFakeBoldText = true

        canvas.drawText("AXIOM STUDIO - Loan Amortization Schedule", 30f, 40f, paint)

        paint.textSize = 12f
        paint.isFakeBoldText = false
        canvas.drawText("Loan Amount: $%.2f | Annual Rate: %.2f%% | Term: %d Years".format(loanAmount, rate, years), 30f, 65f, paint)

        paint.isFakeBoldText = true
        canvas.drawText("Month", 30f, 100f, paint)
        canvas.drawText("Payment", 110f, 100f, paint)
        canvas.drawText("Principal", 210f, 100f, paint)
        canvas.drawText("Interest", 310f, 100f, paint)
        canvas.drawText("Remaining Balance", 430f, 100f, paint)

        canvas.drawLine(30f, 105f, 565f, 105f, paint)

        paint.isFakeBoldText = false
        var y = 125f
        val maxItems = schedule.take(35) // Preview top items on single page PDF
        for (item in maxItems) {
            canvas.drawText("${item.month}", 30f, y, paint)
            canvas.drawText("$%.2f".format(item.payment), 110f, y, paint)
            canvas.drawText("$%.2f".format(item.principalPaid), 210f, y, paint)
            canvas.drawText("$%.2f".format(item.interestPaid), 310f, y, paint)
            canvas.drawText("$%.2f".format(item.remainingBalance), 430f, y, paint)
            y += 18f
        }

        if (schedule.size > 35) {
            canvas.drawText("... and ${schedule.size - 35} more payment periods (Full schedule available in CSV)", 30f, y + 10f, paint)
        }

        document.finishPage(page)

        return savePdfToFile(context, document, "Amortization_Report.pdf")
    }

    fun generateAmortizationCsv(context: Context, schedule: List<AmortizationScheduleRow>): File {
        val csvBuilder = StringBuilder()
        csvBuilder.append("Month,Payment,Principal,Interest,Balance\n")
        for (p in schedule) {
            csvBuilder.append("${p.month},%.2f,%.2f,%.2f,%.2f\n".format(p.payment, p.principalPaid, p.interestPaid, p.remainingBalance))
        }
        return saveTextToFile(context, csvBuilder.toString(), "Amortization_Schedule.csv")
    }

    fun generateCashFlowPdf(context: Context, npv: Double, irr: Double, initialOutflow: Double, discountRate: Double, inflows: List<Double>): File? {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint()
        paint.color = Color.BLACK
        paint.textSize = 18f
        paint.isFakeBoldText = true

        canvas.drawText("AXIOM STUDIO - Financial Cash Flow Report", 30f, 40f, paint)

        paint.textSize = 12f
        paint.isFakeBoldText = false
        canvas.drawText("Initial Investment Outflow: $%.2f | Discount Rate: %.2f%%".format(initialOutflow, discountRate), 30f, 65f, paint)

        paint.isFakeBoldText = true
        paint.textSize = 14f
        canvas.drawText("Net Present Value (NPV): $%.2f".format(npv), 30f, 100f, paint)
        canvas.drawText("Internal Rate of Return (IRR): %.2f%%".format(irr), 30f, 125f, paint)

        paint.textSize = 12f
        canvas.drawText("Year", 30f, 160f, paint)
        canvas.drawText("Cash Flow ($)", 130f, 160f, paint)
        canvas.drawText("Discounted Cash Flow ($)", 280f, 160f, paint)
        canvas.drawLine(30f, 165f, 565f, 165f, paint)

        paint.isFakeBoldText = false
        var y = 185f
        canvas.drawText("Year 0", 30f, y, paint)
        canvas.drawText("-$%.2f".format(initialOutflow), 130f, y, paint)
        canvas.drawText("-$%.2f".format(initialOutflow), 280f, y, paint)
        y += 20f

        for ((index, inflow) in inflows.withIndex()) {
            val yr = index + 1
            val discounted = inflow / Math.pow(1.0 + discountRate / 100.0, yr.toDouble())
            canvas.drawText("Year $yr", 30f, y, paint)
            canvas.drawText("$%.2f".format(inflow), 130f, y, paint)
            canvas.drawText("$%.2f".format(discounted), 280f, y, paint)
            y += 20f
        }

        document.finishPage(page)
        return savePdfToFile(context, document, "CashFlow_Report.pdf")
    }

    fun generateCashFlowCsv(context: Context, npv: Double, irr: Double, initialOutflow: Double, discountRate: Double, inflows: List<Double>): File {
        val csv = StringBuilder()
        csv.append("Year,CashFlow,DiscountedCashFlow\n")
        csv.append("0,-%.2f,-%.2f\n".format(initialOutflow, initialOutflow))
        for ((index, inflow) in inflows.withIndex()) {
            val yr = index + 1
            val discounted = inflow / Math.pow(1.0 + discountRate / 100.0, yr.toDouble())
            csv.append("$yr,%.2f,%.2f\n".format(inflow, discounted))
        }
        csv.append("\nSummary,NPV,IRR\n")
        csv.append(",%.2f,%.2f%%\n".format(npv, irr))
        return saveTextToFile(context, csv.toString(), "CashFlow_Report.csv")
    }

    fun generateRegressionCsv(context: Context, regressionResult: RegressionResult, xData: List<Double>, yData: List<Double>): File {
        val csv = StringBuilder()
        csv.append("X,Y,Equation,R_Squared\n")
        for (i in xData.indices) {
            val x = xData[i]
            val y = yData.getOrNull(i) ?: 0.0
            if (i == 0) {
                csv.append("%.4f,%.4f,\"%s\",%.4f\n".format(x, y, regressionResult.formulaDisplay, regressionResult.rSquared))
            } else {
                csv.append("%.4f,%.4f,,\n".format(x, y))
            }
        }
        return saveTextToFile(context, csv.toString(), "Regression_Data.csv")
    }

    fun generateHistoryCsv(context: Context, historyItems: List<HistoryRecord>): File {
        val csv = StringBuilder()
        csv.append("Timestamp,Category,Expression,Result\n")
        for (item in historyItems) {
            val cleanExpr = item.expression.replace("\"", "\"\"")
            val cleanRes = item.result.replace("\"", "\"\"")
            csv.append("${item.timestamp},${item.category},\"$cleanExpr\",\"$cleanRes\"\n")
        }
        return saveTextToFile(context, csv.toString(), "Axiom_Calculation_History.csv")
    }

    private fun savePdfToFile(context: Context, document: PdfDocument, filename: String): File? {
        return try {
            val file = File(context.cacheDir, filename)
            val outputStream = FileOutputStream(file)
            document.writeTo(outputStream)
            document.close()
            outputStream.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun saveTextToFile(context: Context, content: String, filename: String): File {
        val file = File(context.cacheDir, filename)
        file.writeText(content)
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String = "*/*") {
        try {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Export Report via Axiom Studio"))
        } catch (e: Exception) {
            Toast.makeText(context, "Export saved to: ${file.absolutePath}", Toast.LENGTH_LONG).show()
        }
    }
}
