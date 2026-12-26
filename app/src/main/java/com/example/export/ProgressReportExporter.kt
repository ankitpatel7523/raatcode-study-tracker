package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.DateUtils
import com.example.data.QuizHistoryItem
import com.example.data.StreakStats
import com.example.data.StudyTopic
import java.io.File
import java.io.FileOutputStream

/**
 * Generates CSV and styled PDF progress reports in cacheDir/reports/ and shares
 * them via FileProvider with zero broad storage permissions.
 */
object ProgressReportExporter {

    private fun reportsDir(context: Context): File =
        File(context.cacheDir, "reports").apply { mkdirs() }

    private fun csvEscape(value: String): String {
        val cleaned = value.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"" + cleaned.replace("\"", "\"\"") + "\""
        } else {
            cleaned
        }
    }

    fun exportAndShareCsv(
        context: Context,
        stats: StreakStats,
        topics: List<StudyTopic>,
        quizHistory: List<QuizHistoryItem>
    ): Result<Unit> = runCatching {
        val file = File(reportsDir(context), "raatcode_progress.csv")
        val sb = StringBuilder()
        sb.appendLine("Section,Metric,Value,Extra")
        sb.appendLine("Summary,Current Streak,${stats.currentStreak} days,Best ${stats.longestStreak} days")
        sb.appendLine("Summary,Total Study Time,${DateUtils.formatMinutesCompact(stats.totalMinutes)},${stats.totalSessions} sessions")
        sb.appendLine("Summary,Goal Days Completed,${stats.daysCompletedCount},Today ${stats.todayStudiedMinutes}/${stats.todayTargetMinutes} min")
        val totalQuiz = quizHistory.size
        val passedQuiz = quizHistory.count { it.answeredCorrectly }
        val accuracy = if (totalQuiz > 0) (passedQuiz * 100) / totalQuiz else 0
        sb.appendLine("Summary,Quiz Accuracy,$accuracy%,$passedQuiz/$totalQuiz correct")
        sb.appendLine()
        sb.appendLine("Weekly Log,Date,Minutes Studied,Target Minutes")
        stats.weeklyPoints.forEach { pt ->
            sb.appendLine("Weekly Log,${pt.dateKey},${pt.minutesStudied},${pt.targetMinutes}")
        }
        sb.appendLine()
        sb.appendLine("Topics,Category,Title,Status")
        topics.forEach { topic ->
            val status = when {
                topic.completed && topic.quizPassed -> "Completed (Quiz Passed)"
                topic.completed -> "Completed"
                else -> "Pending"
            }
            sb.appendLine(
                "Topic,${csvEscape(topic.categoryName)},${csvEscape(topic.title)},${csvEscape(status)}"
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv", "Share RaatCode CSV Report")
    }

    fun exportAndSharePdf(
        context: Context,
        stats: StreakStats,
        topics: List<StudyTopic>,
        quizHistory: List<QuizHistoryItem>
    ): Result<Unit> = runCatching {
        val file = File(reportsDir(context), "raatcode_progress.pdf")
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdf.startPage(pageInfo)
        val c: Canvas = page.canvas

        // Midnight background
        c.drawColor(Color.parseColor("#0A0F1F"))

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00E5A3")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B9C4DA")
            textSize = 12f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFB020")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#131B33")
        }

        // Header
        c.drawText("RaatCode Progress Report", 36f, 54f, headerPaint)
        c.drawText("Generated on ${DateUtils.formatDisplayDate(DateUtils.todayKey())} • Night Slot 10 PM – 12 AM", 36f, 76f, bodyPaint)

        // Summary KPI Card
        c.drawRoundRect(RectF(36f, 96f, 559f, 198f), 16f, 16f, cardPaint)
        val pythonDone = topics.count { it.categoryId == "python" && it.completed }
        val pythonTotal = topics.count { it.categoryId == "python" }.coerceAtLeast(60)
        val passedQuiz = quizHistory.count { it.answeredCorrectly }
        val accuracy = if (quizHistory.isNotEmpty()) (passedQuiz * 100) / quizHistory.size else 0

        c.drawText("Current Streak: ${stats.currentStreak} days (Best: ${stats.longestStreak})", 54f, 128f, titlePaint)
        c.drawText("Total Study Time: ${DateUtils.formatMinutesCompact(stats.totalMinutes)} (${stats.totalSessions} sessions)", 54f, 152f, bodyPaint)
        c.drawText("Python 60-Day Progress: $pythonDone / $pythonTotal topics", 54f, 174f, accentPaint)
        c.drawText("Quiz Accuracy: $accuracy% ($passedQuiz / ${quizHistory.size})", 330f, 174f, bodyPaint)

        // Weekly Bars Section
        c.drawText("Last 7 Days Study Minutes", 36f, 232f, titlePaint)
        val chartRect = RectF(36f, 246f, 559f, 386f)
        c.drawRoundRect(chartRect, 16f, 16f, cardPaint)

        val maxMin = maxOf(240, stats.weeklyPoints.maxOfOrNull { maxOf(it.minutesStudied, it.targetMinutes) } ?: 240)
        val barAreaLeft = 62f
        val barAreaWidth = 470f
        val barBottom = 350f
        val barMaxHeight = 82f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val slotW = barAreaWidth / stats.weeklyPoints.size.coerceAtLeast(1)

        stats.weeklyPoints.forEachIndexed { i, pt ->
            val h = ((pt.minutesStudied.toFloat() / maxMin) * barMaxHeight).coerceAtLeast(4f)
            val left = barAreaLeft + i * slotW + slotW * 0.2f
            val right = left + slotW * 0.6f
            barPaint.color = when {
                pt.minutesStudied >= pt.targetMinutes && pt.minutesStudied > 0 -> Color.parseColor("#00E5A3")
                pt.penaltyActive -> Color.parseColor("#FFB020")
                pt.minutesStudied > 0 -> Color.parseColor("#4EA8FF")
                else -> Color.parseColor("#2A3555")
            }
            c.drawRoundRect(RectF(left, barBottom - h, right, barBottom), 6f, 6f, barPaint)
            c.drawText(pt.dayLabel, left + 4f, 370f, bodyPaint)
        }

        // Category Breakdown
        c.drawText("Curriculum Breakdown", 36f, 422f, titlePaint)
        var y = 446f
        val grouped = topics.groupBy { it.categoryName }
        grouped.entries.take(8).forEach { (catName, list) ->
            val done = list.count { it.completed }
            c.drawText("• $catName: $done / ${list.size} completed", 46f, y, bodyPaint)
            y += 22f
        }

        // Recent Badges
        val badgeYStart = maxOf(y + 20f, 640f)
        c.drawText("Streak Badges", 36f, badgeYStart, titlePaint)
        var by = badgeYStart + 24f
        stats.badges.forEach { badge ->
            val mark = if (badge.unlocked) "[UNLOCKED]" else "[LOCKED]"
            val paint = if (badge.unlocked) accentPaint else bodyPaint
            c.drawText("$mark  ${badge.days} Din — ${badge.title}", 46f, by, paint)
            by += 22f
        }

        pdf.finishPage(page)
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
        shareFile(context, file, "application/pdf", "Share RaatCode PDF Report")
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
