package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.CategoryCatalog
import com.example.data.CategoryItem
import com.example.data.ExpenseEntity
import com.example.data.IncomeEntity
import com.example.data.MonthlyBudgetEntity
import com.example.ui.theme.AppLanguage
import com.example.ui.viewmodel.CategorySummary
import com.example.ui.viewmodel.DailySpendingPoint
import com.example.ui.viewmodel.ItemPurchaseSummary
import com.example.ui.viewmodel.PlaceSummary
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

data class MonthlyPdfReportInput(
  val yearMonth: String,
  val profileName: String,
  val generatedDateIso: String,
  val language: AppLanguage,
  val monthlyTotal: Double,
  val monthlyNeededTotal: Double,
  val monthlyUnneededTotal: Double,
  val monthlyBudget: MonthlyBudgetEntity?,
  val dailyAvg: Double,
  val totalEntries: Int,
  val categories: List<CategoryItem>,
  val categorySummaries: List<CategorySummary>,
  val dailyPoints: List<DailySpendingPoint>,
  val topItems: List<ItemPurchaseSummary>,
  val topPlaces: List<PlaceSummary>,
  val expenses: List<ExpenseEntity>,
  val includeFullExpenseList: Boolean,
  val monthlyIncomeTotal: Double = 0.0,
  val monthlySavings: Double = monthlyIncomeTotal - monthlyTotal,
  val incomes: List<IncomeEntity> = emptyList(),
  val incomeCategories: List<CategoryItem> = emptyList(),
  val periodLabel: String = "",
  val carryOverAmount: Double = 0.0,
  val fileKeyOverride: String? = null,
  val includeReceiptPhotos: Boolean = false,
  val periodSavingsGoalDeposited: Double = 0.0,
  val includeAmarTakaSummary: Boolean = false,
  val walletBalances: List<WalletBalanceSummary> = emptyList(),
  val totalWalletBalance: Double = 0.0,
  val savingsGoalSummaries: List<SavingsGoalSummary> = emptyList(),
  val debtOverview: DebtOverviewSummary? = null,
  val creditSpentTotal: Double = 0.0,
  val cashSpentTotal: Double = 0.0,
  val shopSummaries: List<ShopSummary> = emptyList(),
  val totalShopOwed: Double = 0.0,
)

data class YearlyPdfReportInput(
  val generatedDateIso: String,
  val profileName: String,
  val language: AppLanguage,
  val summary: YearlyReportSummary,
)

data class GeneratedPdfResult(
  val file: File,
  val fileName: String,
  val yearMonth: String,
  val pageCount: Int,
  val entryCount: Int,
)

object MonthlyPdfGenerator {

  private const val PAGE_WIDTH = 595
  private const val PAGE_HEIGHT = 842
  private const val MARGIN_H = 34f
  private const val MARGIN_TOP = 34f
  private const val FOOTER_HEIGHT = 36f
  private const val MAX_Y = PAGE_HEIGHT - FOOTER_HEIGHT - 12f
  private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_H * 2f)

  // Palette constants matching the warm paper & forest green identity
  private const val COLOR_GREEN = 0xFF0F5C4A.toInt()
  private const val COLOR_LIGHT_GREEN = 0xFFE3F1EC.toInt()
  private const val COLOR_BG_WARM = 0xFFF6F4EE.toInt()
  private const val COLOR_INK = 0xFF14211C.toInt()
  private const val COLOR_MUTED = 0xFF5B6660.toInt()
  private const val COLOR_DIVIDER = 0xFFE2DDD1.toInt()
  private const val COLOR_RED = 0xFFC83E31.toInt()
  private const val COLOR_NEEDED = 0xFF15803D.toInt()

  internal class PageRenderPlan {
    val drawCommands = mutableListOf<(Canvas) -> Unit>()
    var cursorY: Float = MARGIN_TOP
  }

  fun generate(context: Context, input: MonthlyPdfReportInput): GeneratedPdfResult {
    val pages = buildPagePlans(context, input)
    val totalPages = pages.size.coerceAtLeast(1)
    val lang = input.language
    val doc = PdfDocument()
    try {
      pages.forEachIndexed { idx, plan ->
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, idx + 1).create()
        val page = doc.startPage(pageInfo)
        renderPlanToCanvas(
          context = context,
          canvas = page.canvas,
          plan = plan,
          pageNumber = idx + 1,
          totalPages = totalPages,
          language = lang,
        )
        doc.finishPage(page)
      }

      val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
      val safeKey =
        input.fileKeyOverride
          ?.replace(Regex("[^A-Za-z0-9_-]"), "_")
          ?.takeIf { it.isNotBlank() } ?: input.yearMonth
      val fileName = "KhorochKhata_${safeKey}.pdf"
      val outFile = File(reportsDir, fileName)
      FileOutputStream(outFile).use { fos ->
        doc.writeTo(fos)
        fos.flush()
      }
      return GeneratedPdfResult(
        file = outFile,
        fileName = fileName,
        yearMonth = input.yearMonth,
        pageCount = totalPages,
        entryCount = input.totalEntries,
      )
    } finally {
      doc.close()
    }
  }

  internal fun renderPlanToCanvas(
    context: Context,
    canvas: Canvas,
    plan: PageRenderPlan,
    pageNumber: Int,
    totalPages: Int,
    language: AppLanguage,
  ) {
    val baseTypeface =
      runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        ?: Typeface.DEFAULT
    val normalTypeface = Typeface.create(baseTypeface, Typeface.NORMAL)
    val footerPaint = createTextPaint(normalTypeface, 9f, COLOR_MUTED)

    canvas.drawColor(Color.WHITE)
    plan.drawCommands.forEach { cmd -> cmd(canvas) }

    val footerDivPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_DIVIDER
        strokeWidth = 0.7f
      }
    val footerTop = PAGE_HEIGHT - FOOTER_HEIGHT
    canvas.drawLine(MARGIN_H, footerTop, PAGE_WIDTH - MARGIN_H, footerTop, footerDivPaint)

    val curNum = BengaliFormatters.formatInt(pageNumber, language)
    val totNum = BengaliFormatters.formatInt(totalPages, language)
    val pageFooterText =
      if (language == AppLanguage.ENGLISH) "Page $curNum / $totNum" else "পৃষ্ঠা $curNum / $totNum"
    val brandFooterText =
      if (language == AppLanguage.ENGLISH) "KhorochKhata" else "খরচখাতা"
    val leftFooter = buildStaticLayout(brandFooterText, footerPaint, 200)
    val rightFooter =
      buildStaticLayout(pageFooterText, footerPaint, 200, Layout.Alignment.ALIGN_OPPOSITE)
    drawLayout(canvas, leftFooter, MARGIN_H, footerTop + 10f)
    drawLayout(canvas, rightFooter, PAGE_WIDTH - MARGIN_H - rightFooter.width, footerTop + 10f)
  }

  internal fun buildPagePlans(context: Context, input: MonthlyPdfReportInput): List<PageRenderPlan> {
    val baseTypeface =
      runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        ?: Typeface.DEFAULT
    val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)
    val normalTypeface = Typeface.create(baseTypeface, Typeface.NORMAL)

    val lang = input.language
    val monthLabel =
      input.periodLabel.ifBlank { BengaliFormatters.formatBengaliMonthYear(input.yearMonth, lang) }
    val generatedDateLabel = BengaliFormatters.formatBengaliDate(input.generatedDateIso, lang)
    val titlePaint = createTextPaint(boldTypeface, 18f, Color.WHITE)
    val subtitlePaint = createTextPaint(normalTypeface, 10.5f, 0xFFE3F1EC.toInt())
    val sectionTitlePaint = createTextPaint(boldTypeface, 12.5f, COLOR_GREEN)
    val bodyPaint = createTextPaint(normalTypeface, 10f, COLOR_INK)
    val bodyBoldPaint = createTextPaint(boldTypeface, 10f, COLOR_INK)
    val mutedPaint = createTextPaint(normalTypeface, 9f, COLOR_MUTED)

    val pages = mutableListOf<PageRenderPlan>()
    var currentPage = PageRenderPlan()
    pages.add(currentPage)

    fun startNewPage(): PageRenderPlan {
      val next = PageRenderPlan()
      pages.add(next)
      currentPage = next
      return next
    }

    fun ensureSpace(neededHeight: Float) {
      if (currentPage.cursorY + neededHeight > MAX_Y) {
        startNewPage()
      }
    }

    fun addSpace(h: Float) {
      currentPage.cursorY += h
    }

    fun addDivider() {
      ensureSpace(10f)
      val y = currentPage.cursorY + 3f
      currentPage.drawCommands.add { canvas ->
        val p =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DIVIDER
            strokeWidth = 0.8f
          }
        canvas.drawLine(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y, p)
      }
      currentPage.cursorY += 8f
    }

    fun addSectionHeader(text: String) {
      ensureSpace(26f)
      val layout = buildStaticLayout(text, sectionTitlePaint, CONTENT_WIDTH.toInt())
      val y = currentPage.cursorY
      currentPage.drawCommands.add { canvas -> drawLayout(canvas, layout, MARGIN_H, y) }
      currentPage.cursorY += layout.height + 6f
    }

    // 1. Header Banner
    run {
      val headerTitle =
        if (lang == AppLanguage.ENGLISH) "KhorochKhata - Monthly Expense Report"
        else "খরচখাতা - মাসিক খরচের রিপোর্ট"
      val userLine =
        buildString {
          append(monthLabel)
          if (input.profileName.isNotBlank()) {
            append("  •  ")
            append(input.profileName.trim())
          }
          append("  •  ")
          append(generatedDateLabel)
        }
      val tLayout = buildStaticLayout(headerTitle, titlePaint, (CONTENT_WIDTH - 24f).toInt())
      val sLayout = buildStaticLayout(userLine, subtitlePaint, (CONTENT_WIDTH - 24f).toInt())
      val bannerHeight = tLayout.height + sLayout.height + 26f
      val y = currentPage.cursorY
      currentPage.drawCommands.add { canvas ->
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GREEN }
        val rect = RectF(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + bannerHeight)
        canvas.drawRoundRect(rect, 12f, 12f, bgPaint)
        drawLayout(canvas, tLayout, MARGIN_H + 14f, y + 11f)
        drawLayout(canvas, sLayout, MARGIN_H + 14f, y + 15f + tLayout.height)
      }
      currentPage.cursorY += bannerHeight + 14f
    }

    // 2. Summary Block
    run {
      val summaryTitle =
        if (lang == AppLanguage.ENGLISH) "Monthly Summary" else "মাসের সারসংক্ষেপ"
      addSectionHeader(summaryTitle)

      val totalStr = BengaliFormatters.formatTaka(input.monthlyTotal, language = lang)
      val avgStr = BengaliFormatters.formatTaka(input.dailyAvg, language = lang)
      val entriesStr = BengaliFormatters.formatInt(input.totalEntries, lang)
      val neededStr = BengaliFormatters.formatTaka(input.monthlyNeededTotal, language = lang)
      val unneededStr = BengaliFormatters.formatTaka(input.monthlyUnneededTotal, language = lang)
      val budgetStr =
        if (input.monthlyBudget != null && input.monthlyBudget.limitAmount > 0.0) {
          val rem = input.monthlyBudget.limitAmount - input.monthlyTotal
          val bAmt = BengaliFormatters.formatTaka(input.monthlyBudget.limitAmount, language = lang)
          val remLabel =
            if (rem >= 0) {
              val r = BengaliFormatters.formatTaka(rem, language = lang)
              if (lang == AppLanguage.ENGLISH) "Remaining: $r" else "বাকি: $r"
            } else {
              val o = BengaliFormatters.formatTaka(-rem, language = lang)
              if (lang == AppLanguage.ENGLISH) "Over: $o" else "অতিরিক্ত: $o"
            }
          "$bAmt ($remLabel)"
        } else {
          if (lang == AppLanguage.ENGLISH) "Not set" else "নির্ধারিত নয়"
        }

      val incomeStr = BengaliFormatters.formatTaka(input.monthlyIncomeTotal, language = lang)
      val savingsStr = BengaliFormatters.formatTaka(input.monthlySavings, language = lang)
      val savingsPctStr =
        if (input.monthlyIncomeTotal > 0.0) {
          val ratio = (input.monthlySavings / input.monthlyIncomeTotal).toFloat()
          BengaliFormatters.formatPercentBengali(ratio, lang)
        } else {
          BengaliFormatters.formatPercentBengali(0f, lang)
        }
      val pairs =
        buildList {
          if (lang == AppLanguage.ENGLISH) {
            add("Income" to incomeStr)
            add("Total Spent" to totalStr)
            add("Savings" to "$savingsStr ($savingsPctStr)")
            if (input.periodSavingsGoalDeposited > 0.0) {
              add(
                "Saved to Goals" to
                  BengaliFormatters.formatTaka(input.periodSavingsGoalDeposited, language = lang)
              )
            }
            add("Period Budget" to budgetStr)
            if (input.carryOverAmount > 0.0) {
              add("Carry-over" to BengaliFormatters.formatTaka(input.carryOverAmount, language = lang))
            }
            add("Daily Average" to avgStr)
            add("Total Entries" to entriesStr)
            add("Needed / Not Needed" to "$neededStr / $unneededStr")
            if (input.creditSpentTotal > 0.0) {
              add(
                "Credit / Cash" to
                  "${BengaliFormatters.formatTaka(input.creditSpentTotal, language = lang)} / ${BengaliFormatters.formatTaka(input.cashSpentTotal, language = lang)}"
              )
            }
          } else {
            add("মাসিক আয়" to incomeStr)
            add("মোট খরচ" to totalStr)
            add("সঞ্চয়" to "$savingsStr ($savingsPctStr)")
            if (input.periodSavingsGoalDeposited > 0.0) {
              add(
                "সঞ্চয় লক্ষ্যে জমা" to
                  BengaliFormatters.formatTaka(input.periodSavingsGoalDeposited, language = lang)
              )
            }
            add("মাসিক বাজেট" to budgetStr)
            if (input.carryOverAmount > 0.0) {
              add("আগের মাসের জের" to BengaliFormatters.formatTaka(input.carryOverAmount, language = lang))
            }
            add("দৈনিক গড়" to avgStr)
            add("মোট এন্ট্রি" to "${entriesStr}টি")
            add("প্রয়োজনীয় / অপ্রয়োজনীয়" to "$neededStr / $unneededStr")
            if (input.creditSpentTotal > 0.0) {
              add(
                "বাকিতে / নগদে" to
                  "${BengaliFormatters.formatTaka(input.creditSpentTotal, language = lang)} / ${BengaliFormatters.formatTaka(input.cashSpentTotal, language = lang)}"
              )
            }
          }
        }

      val rowHeight = 20f
      val boxHeight = pairs.size * rowHeight + 16f
      ensureSpace(boxHeight + 6f)
      val boxTop = currentPage.cursorY
      currentPage.drawCommands.add { canvas ->
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_WARM }
        canvas.drawRoundRect(
          RectF(MARGIN_H, boxTop, PAGE_WIDTH - MARGIN_H, boxTop + boxHeight),
          10f,
          10f,
          cardPaint,
        )
        pairs.forEachIndexed { idx, (k, v) ->
          val rowY = boxTop + 10f + idx * rowHeight
          val kLayout = buildStaticLayout(k, mutedPaint, 220)
          val vLayout =
            buildStaticLayout(
              v,
              bodyBoldPaint,
              (CONTENT_WIDTH - 244f).toInt(),
              Layout.Alignment.ALIGN_OPPOSITE,
            )
          drawLayout(canvas, kLayout, MARGIN_H + 12f, rowY)
          drawLayout(canvas, vLayout, PAGE_WIDTH - MARGIN_H - 12f - vLayout.width, rowY)
        }
      }
      currentPage.cursorY += boxHeight + 14f
    }

    // 3. Category Breakdown: Table + Pie Chart
    run {
      val catSectionTitle =
        if (lang == AppLanguage.ENGLISH) "Spending by Category" else "ক্যাটাগরি অনুযায়ী খরচ"
      addSectionHeader(catSectionTitle)

      if (input.categorySummaries.isEmpty()) {
        val noData =
          if (lang == AppLanguage.ENGLISH) "No expenses recorded in this month."
          else "এই মাসে কোনো খরচ যোগ করা হয়নি।"
        val l = buildStaticLayout(noData, mutedPaint, CONTENT_WIDTH.toInt())
        ensureSpace(l.height + 10f)
        val y = currentPage.cursorY
        currentPage.drawCommands.add { canvas -> drawLayout(canvas, l, MARGIN_H, y) }
        currentPage.cursorY += l.height + 12f
      } else {
        val pieDiameter = 128f
        val topRows = input.categorySummaries
        val rowH = 18f
        val chartMinHeight = pieDiameter + 16f
        val tableHeight = topRows.size * rowH + 22f
        val sectionBlockH = maxOf(chartMinHeight, minOf(tableHeight, 220f))

        // Draw pie chart side-by-side with top categories on the first block, remaining rows paginate cleanly
        ensureSpace(chartMinHeight + 24f)
        val blockStartY = currentPage.cursorY
        val tableLeft = MARGIN_H + pieDiameter + 20f
        val tableWidth = (PAGE_WIDTH - MARGIN_H - tableLeft).toInt().coerceAtLeast(180)
        val firstBatchCount = ((chartMinHeight - 16f) / rowH).toInt().coerceAtLeast(1)
        val firstBatch = topRows.take(firstBatchCount)
        val restBatch = topRows.drop(firstBatchCount)

        currentPage.drawCommands.add { canvas ->
          val cx = MARGIN_H + pieDiameter / 2f
          val cy = blockStartY + pieDiameter / 2f + 4f
          val radius = pieDiameter / 2f - 4f
          val stroke = 24f
          val arcRect =
            RectF(
              cx - radius + stroke / 2f,
              cy - radius + stroke / 2f,
              cx + radius - stroke / 2f,
              cy + radius - stroke / 2f,
            )
          var startAngle = -90f
          input.categorySummaries.forEach { summary ->
            val sweep = (summary.ratio.coerceIn(0f, 1f) * 360f).coerceAtLeast(1.5f)
            val arcPaint =
              Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                color = summary.categoryItem.colorHex.toInt()
              }
            canvas.drawArc(arcRect, startAngle, sweep, false, arcPaint)
            startAngle += summary.ratio.coerceIn(0f, 1f) * 360f
          }

          val centerLabel =
            if (lang == AppLanguage.ENGLISH) "Total" else "মোট"
          val c1 = buildStaticLayout(centerLabel, mutedPaint, 70, Layout.Alignment.ALIGN_CENTER)
          val c2 =
            buildStaticLayout(
              BengaliFormatters.formatTaka(input.monthlyTotal, language = lang),
              bodyBoldPaint,
              76,
              Layout.Alignment.ALIGN_CENTER,
            )
          drawLayout(canvas, c1, cx - c1.width / 2f, cy - c1.height + 1f)
          drawLayout(canvas, c2, cx - c2.width / 2f, cy + 1f)

          // Table header
          val colName = if (lang == AppLanguage.ENGLISH) "Category" else "ক্যাটাগরি"
          val colAmt = if (lang == AppLanguage.ENGLISH) "Amount (%)" else "পরিমাণ (%)"
          drawLayout(canvas, buildStaticLayout(colName, mutedPaint, tableWidth / 2), tableLeft, blockStartY)
          val amtHdr =
            buildStaticLayout(colAmt, mutedPaint, tableWidth / 2, Layout.Alignment.ALIGN_OPPOSITE)
          drawLayout(canvas, amtHdr, tableLeft + tableWidth - amtHdr.width, blockStartY)

          firstBatch.forEachIndexed { idx, summary ->
            val ry = blockStartY + 18f + idx * rowH
            val dotPaint =
              Paint(Paint.ANTI_ALIAS_FLAG).apply { color = summary.categoryItem.colorHex.toInt() }
            canvas.drawCircle(tableLeft + 4f, ry + 7f, 4f, dotPaint)
            val nameL =
              buildStaticLayout(
                summary.categoryItem.label(lang),
                bodyPaint,
                (tableWidth * 0.50f).toInt(),
              )
            val pct = BengaliFormatters.formatPercentBengali(summary.ratio, lang)
            val amtTxt =
              "${BengaliFormatters.formatTaka(summary.total, language = lang)} ($pct)"
            val amtL =
              buildStaticLayout(
                amtTxt,
                bodyBoldPaint,
                (tableWidth * 0.46f).toInt(),
                Layout.Alignment.ALIGN_OPPOSITE,
              )
            drawLayout(canvas, nameL, tableLeft + 13f, ry)
            drawLayout(canvas, amtL, tableLeft + tableWidth - amtL.width, ry)
          }
        }
        currentPage.cursorY += maxOf(chartMinHeight, 18f + firstBatch.size * rowH) + 8f

        // Any remaining categories render full-width across pages
        restBatch.forEach { summary ->
          ensureSpace(rowH + 2f)
          val ry = currentPage.cursorY
          currentPage.drawCommands.add { canvas ->
            val dotPaint =
              Paint(Paint.ANTI_ALIAS_FLAG).apply { color = summary.categoryItem.colorHex.toInt() }
            canvas.drawCircle(MARGIN_H + 6f, ry + 7f, 4f, dotPaint)
            val nameL =
              buildStaticLayout(
                summary.categoryItem.label(lang),
                bodyPaint,
                (CONTENT_WIDTH * 0.52f).toInt(),
              )
            val pct = BengaliFormatters.formatPercentBengali(summary.ratio, lang)
            val countStr = BengaliFormatters.formatInt(summary.count, lang)
            val amtTxt =
              "${BengaliFormatters.formatTaka(summary.total, language = lang)} ($pct • $countStr)"
            val amtL =
              buildStaticLayout(
                amtTxt,
                bodyBoldPaint,
                (CONTENT_WIDTH * 0.42f).toInt(),
                Layout.Alignment.ALIGN_OPPOSITE,
              )
            drawLayout(canvas, nameL, MARGIN_H + 16f, ry)
            drawLayout(canvas, amtL, PAGE_WIDTH - MARGIN_H - amtL.width, ry)
          }
          currentPage.cursorY += rowH
        }
        addSpace(10f)
      }
    }

    // 4. Daily Bar Chart
    run {
      val dailyTitle =
        if (lang == AppLanguage.ENGLISH) "Daily Spending Chart" else "দৈনিক খরচের চার্ট"
      val maxDaily = input.dailyPoints.maxOfOrNull { it.total } ?: 0.0
      if (maxDaily > 0.0 && input.dailyPoints.isNotEmpty()) {
        val chartHeight = 96f
        ensureSpace(chartHeight + 52f)
        addSectionHeader(dailyTitle)
        val chartTop = currentPage.cursorY
        val activeDays = input.dailyPoints.filter { it.total > 0.0 }
        val avgDaily =
          if (activeDays.isEmpty()) 0.0 else activeDays.sumOf { it.total } / activeDays.size

        currentPage.drawCommands.add { canvas ->
          val chartBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_WARM }
          canvas.drawRoundRect(
            RectF(MARGIN_H, chartTop, PAGE_WIDTH - MARGIN_H, chartTop + chartHeight + 22f),
            8f,
            8f,
            chartBg,
          )
          val innerLeft = MARGIN_H + 10f
          val innerWidth = CONTENT_WIDTH - 20f
          val barsTop = chartTop + 10f
          val barsHeight = chartHeight - 10f
          val count = input.dailyPoints.size
          val slotW = innerWidth / count.coerceAtLeast(1)
          val barW = (slotW * 0.62f).coerceAtLeast(4f)

          if (avgDaily > 0.0) {
            val avgY = barsTop + barsHeight - ((avgDaily / maxDaily).toFloat() * barsHeight)
            val dashPaint =
              Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFD98A16.toInt()
                strokeWidth = 1.2f
                pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
              }
            canvas.drawLine(innerLeft, avgY, innerLeft + innerWidth, avgY, dashPaint)
          }

          val activeBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GREEN }
          val emptyBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_DIVIDER }
          input.dailyPoints.forEachIndexed { idx, pt ->
            val left = innerLeft + idx * slotW + (slotW - barW) / 2f
            val h =
              if (pt.total > 0.0) ((pt.total / maxDaily).toFloat() * barsHeight).coerceAtLeast(3f)
              else 2f
            val top = barsTop + barsHeight - h
            canvas.drawRoundRect(
              RectF(left, top, left + barW, barsTop + barsHeight),
              2f,
              2f,
              if (pt.total > 0.0) activeBarPaint else emptyBarPaint,
            )
          }

          val lastDay = input.dailyPoints.last().dayOfMonth
          val midDay = (lastDay / 2f).roundToInt()
          val d1 = buildStaticLayout(BengaliFormatters.formatInt(1, lang), mutedPaint, 40)
          val dMid =
            buildStaticLayout(
              BengaliFormatters.formatInt(midDay, lang),
              mutedPaint,
              40,
              Layout.Alignment.ALIGN_CENTER,
            )
          val dEnd =
            buildStaticLayout(
              BengaliFormatters.formatInt(lastDay, lang),
              mutedPaint,
              40,
              Layout.Alignment.ALIGN_OPPOSITE,
            )
          val labelY = barsTop + barsHeight + 4f
          drawLayout(canvas, d1, innerLeft, labelY)
          drawLayout(canvas, dMid, innerLeft + innerWidth / 2f - dMid.width / 2f, labelY)
          drawLayout(canvas, dEnd, innerLeft + innerWidth - dEnd.width, labelY)
        }
        currentPage.cursorY += chartHeight + 34f
      }
    }

    // 5. Top 10 Expense Names
    run {
      val top10Items = input.topItems.take(10)
      if (top10Items.isNotEmpty()) {
        val title =
          if (lang == AppLanguage.ENGLISH) "Top 10 Expense Names" else "শীর্ষ ১০টি খরচের নাম"
        addSectionHeader(title)
        top10Items.forEachIndexed { idx, item ->
          ensureSpace(19f)
          val ry = currentPage.cursorY
          val rankStr = BengaliFormatters.formatInt(idx + 1, lang)
          val timesStr =
            if (lang == AppLanguage.ENGLISH) "${item.count}x"
            else "${BengaliFormatters.formatInt(item.count, lang)} বার"
          val leftText = "$rankStr. ${item.itemName} ($timesStr)"
          val rightText = BengaliFormatters.formatTaka(item.total, language = lang)
          currentPage.drawCommands.add { canvas ->
            val lLayout = buildStaticLayout(leftText, bodyPaint, (CONTENT_WIDTH * 0.68f).toInt())
            val rLayout =
              buildStaticLayout(
                rightText,
                bodyBoldPaint,
                (CONTENT_WIDTH * 0.30f).toInt(),
                Layout.Alignment.ALIGN_OPPOSITE,
              )
            drawLayout(canvas, lLayout, MARGIN_H + 4f, ry)
            drawLayout(canvas, rLayout, PAGE_WIDTH - MARGIN_H - 4f - rLayout.width, ry)
          }
          currentPage.cursorY += 18f
        }
        addSpace(10f)
      }
    }

    // 6. Top Places
    run {
      val topPlaces = input.topPlaces.take(10)
      if (topPlaces.isNotEmpty()) {
        val title =
          if (lang == AppLanguage.ENGLISH) "Top Places / Shops" else "শীর্ষ দোকান / জায়গা"
        addSectionHeader(title)
        topPlaces.forEachIndexed { idx, place ->
          ensureSpace(19f)
          val ry = currentPage.cursorY
          val rankStr = BengaliFormatters.formatInt(idx + 1, lang)
          val timesStr =
            if (lang == AppLanguage.ENGLISH) "${place.count}x"
            else "${BengaliFormatters.formatInt(place.count, lang)} বার"
          val leftText = "$rankStr. ${place.placeName} ($timesStr)"
          val rightText = BengaliFormatters.formatTaka(place.total, language = lang)
          currentPage.drawCommands.add { canvas ->
            val lLayout = buildStaticLayout(leftText, bodyPaint, (CONTENT_WIDTH * 0.68f).toInt())
            val rLayout =
              buildStaticLayout(
                rightText,
                bodyBoldPaint,
                (CONTENT_WIDTH * 0.30f).toInt(),
                Layout.Alignment.ALIGN_OPPOSITE,
              )
            drawLayout(canvas, lLayout, MARGIN_H + 4f, ry)
            drawLayout(canvas, rLayout, PAGE_WIDTH - MARGIN_H - 4f - rLayout.width, ry)
          }
          currentPage.cursorY += 18f
        }
        addSpace(10f)
      }
    }

    // 7. Full Expense List by Date (optional)
    if (input.includeFullExpenseList && input.expenses.isNotEmpty()) {
      addDivider()
      val fullTitle =
        if (lang == AppLanguage.ENGLISH) "Full Expense List" else "সকল খরচের তালিকা (তারিখ অনুযায়ী)"
      addSectionHeader(fullTitle)

      val groupedByDate =
        input.expenses
          .sortedWith(compareBy<ExpenseEntity> { it.dateIso }.thenBy { it.createdAt })
          .groupBy { it.dateIso }

      groupedByDate.forEach { (dateIso, dayList) ->
        val dayTotal = dayList.sumOf { it.amount }
        val dateText = BengaliFormatters.formatBengaliDate(dateIso, lang)
        val dayTotalText = BengaliFormatters.formatTaka(dayTotal, language = lang)

        ensureSpace(44f)
        val hy = currentPage.cursorY
        currentPage.drawCommands.add { canvas ->
          val hdrBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_LIGHT_GREEN }
          canvas.drawRoundRect(
            RectF(MARGIN_H, hy, PAGE_WIDTH - MARGIN_H, hy + 20f),
            6f,
            6f,
            hdrBg,
          )
          val dl = buildStaticLayout(dateText, bodyBoldPaint, (CONTENT_WIDTH * 0.65f).toInt())
          val tl =
            buildStaticLayout(
              dayTotalText,
              bodyBoldPaint,
              (CONTENT_WIDTH * 0.30f).toInt(),
              Layout.Alignment.ALIGN_OPPOSITE,
            )
          drawLayout(canvas, dl, MARGIN_H + 8f, hy + 3f)
          drawLayout(canvas, tl, PAGE_WIDTH - MARGIN_H - 8f - tl.width, hy + 3f)
        }
        currentPage.cursorY += 24f

        dayList.forEach { exp ->
          val cat = CategoryCatalog.resolveForExpense(exp.categoryId, exp.category, input.categories)
          val catLabel = cat.label(lang)
          val needText =
            if (lang == AppLanguage.ENGLISH) {
              if (exp.isNeeded) "Needed" else "Not Needed"
            } else {
              if (exp.isNeeded) "প্রয়োজনীয়" else "অপ্রয়োজনীয়"
            }
          val name = exp.itemName.ifBlank { exp.place.ifBlank { catLabel } }
          val subParts =
            buildList {
              add("$catLabel · $needText")
              if (exp.place.isNotBlank() && exp.place != name) add(exp.place)
              if (exp.note.isNotBlank()) add(exp.note)
            }.joinToString(" • ")

          val mainLayout =
            buildStaticLayout(name, bodyBoldPaint, (CONTENT_WIDTH * 0.68f).toInt())
          val subLayout =
            buildStaticLayout(subParts, mutedPaint, (CONTENT_WIDTH * 0.68f).toInt())
          val amtLayout =
            buildStaticLayout(
              BengaliFormatters.formatTaka(exp.amount, language = lang),
              bodyBoldPaint,
              (CONTENT_WIDTH * 0.28f).toInt(),
              Layout.Alignment.ALIGN_OPPOSITE,
            )
          val rowH = (mainLayout.height + subLayout.height + 8f).coerceAtLeast(24f)
          ensureSpace(rowH)
          val ry = currentPage.cursorY
          currentPage.drawCommands.add { canvas ->
            drawLayout(canvas, mainLayout, MARGIN_H + 6f, ry + 2f)
            drawLayout(canvas, subLayout, MARGIN_H + 6f, ry + 2f + mainLayout.height)
            drawLayout(canvas, amtLayout, PAGE_WIDTH - MARGIN_H - 6f - amtLayout.width, ry + 3f)
            val divPaint =
              Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_DIVIDER
                strokeWidth = 0.5f
              }
            canvas.drawLine(MARGIN_H + 6f, ry + rowH - 1f, PAGE_WIDTH - MARGIN_H - 6f, ry + rowH - 1f, divPaint)
          }
          currentPage.cursorY += rowH
        }
        addSpace(8f)
      }

      // Grand total box
      ensureSpace(34f)
      val gy = currentPage.cursorY + 2f
      val grandLabel =
        if (lang == AppLanguage.ENGLISH) "Grand Total ($monthLabel)"
        else "সর্বমোট খরচ ($monthLabel)"
      val grandAmt = BengaliFormatters.formatTaka(input.monthlyTotal, language = lang)
      currentPage.drawCommands.add { canvas ->
        val gBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GREEN }
        canvas.drawRoundRect(
          RectF(MARGIN_H, gy, PAGE_WIDTH - MARGIN_H, gy + 28f),
          8f,
          8f,
          gBg,
        )
        val wTitlePaint = createTextPaint(boldTypeface, 11.5f, Color.WHITE)
        val l1 = buildStaticLayout(grandLabel, wTitlePaint, (CONTENT_WIDTH * 0.62f).toInt())
        val l2 =
          buildStaticLayout(
            grandAmt,
            wTitlePaint,
            (CONTENT_WIDTH * 0.34f).toInt(),
            Layout.Alignment.ALIGN_OPPOSITE,
          )
        drawLayout(canvas, l1, MARGIN_H + 12f, gy + 7f)
        drawLayout(canvas, l2, PAGE_WIDTH - MARGIN_H - 12f - l2.width, gy + 7f)
      }
      currentPage.cursorY += 36f
    }

    if (input.includeFullExpenseList && input.incomes.isNotEmpty()) {
      addDivider()
      val incomeListTitle =
        if (lang == AppLanguage.ENGLISH) "Monthly Income List" else "মাসিক আয়ের তালিকা"
      addSectionHeader(incomeListTitle)

      input.incomes
        .sortedWith(compareBy<IncomeEntity> { it.dateIso }.thenBy { it.createdAt })
        .forEach { inc ->
          val cat =
            CategoryCatalog.resolveForIncome(
              inc.categoryId,
              inc.category,
              input.incomeCategories.ifEmpty { input.categories },
            )
          val catLabel = cat.label(lang)
          val titleText = inc.sourceName.ifBlank { catLabel }
          val subText =
            buildList {
              add(BengaliFormatters.formatBengaliShortDate(inc.dateIso, lang))
              add(catLabel)
              if (inc.note.isNotBlank()) add(inc.note)
            }.joinToString(" • ")

          val mainLayout =
            buildStaticLayout(titleText, bodyBoldPaint, (CONTENT_WIDTH * 0.68f).toInt())
          val subLayout =
            buildStaticLayout(subText, mutedPaint, (CONTENT_WIDTH * 0.68f).toInt())
          val amtLayout =
            buildStaticLayout(
              BengaliFormatters.formatTaka(inc.amount, language = lang),
              bodyBoldPaint,
              (CONTENT_WIDTH * 0.28f).toInt(),
              Layout.Alignment.ALIGN_OPPOSITE,
            )
          val rowH = (mainLayout.height + subLayout.height + 8f).coerceAtLeast(24f)
          ensureSpace(rowH)
          val ry = currentPage.cursorY
          currentPage.drawCommands.add { canvas ->
            drawLayout(canvas, mainLayout, MARGIN_H + 6f, ry + 2f)
            drawLayout(canvas, subLayout, MARGIN_H + 6f, ry + 2f + mainLayout.height)
            drawLayout(canvas, amtLayout, PAGE_WIDTH - MARGIN_H - 6f - amtLayout.width, ry + 3f)
            val divPaint =
              Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_DIVIDER
                strokeWidth = 0.5f
              }
            canvas.drawLine(
              MARGIN_H + 6f,
              ry + rowH - 1f,
              PAGE_WIDTH - MARGIN_H - 6f,
              ry + rowH - 1f,
              divPaint,
            )
          }
          currentPage.cursorY += rowH
        }
    }

    // 8. Receipt Photos Appendix (optional)
    if (input.includeReceiptPhotos) {
      val photoEntries =
        input.expenses
          .sortedWith(compareBy<ExpenseEntity> { it.dateIso }.thenBy { it.createdAt })
          .flatMap { exp ->
            exp.receiptPhotos.mapNotNull { att ->
              val file =
                ReceiptPhotoStorage.resolveExistingThumbFile(context, att)
                  ?: ReceiptPhotoStorage.resolveExistingPhotoFile(context, att)
              if (file != null && file.exists()) Triple(exp, att, file) else null
            }
          }

      if (photoEntries.isNotEmpty()) {
        addDivider()
        val receiptsTitle =
          if (lang == AppLanguage.ENGLISH) "Receipt Photos" else "রসিদের ছবি"
        addSectionHeader(receiptsTitle)

        val colGap = 12f
        val cardWidth = (CONTENT_WIDTH - colGap) / 2f
        val imgHeight = 132f
        val cardHeight = imgHeight + 40f

        photoEntries.chunked(2).forEach { pair ->
          ensureSpace(cardHeight + 10f)
          val rowTop = currentPage.cursorY
          pair.forEachIndexed { colIdx, (exp, _, imgFile) ->
            val cardLeft = MARGIN_H + colIdx * (cardWidth + colGap)
            val cardRight = cardLeft + cardWidth
            val titleText =
              exp.itemName.ifBlank {
                CategoryCatalog.resolveForExpense(exp.categoryId, exp.category, input.categories)
                  .label(lang)
              }
            val subText =
              "${BengaliFormatters.formatBengaliShortDate(exp.dateIso, lang)} · ${
                BengaliFormatters.formatTaka(exp.amount, language = lang)
              }"
            val titleLayout = buildStaticLayout(titleText, bodyBoldPaint, (cardWidth - 14f).toInt())
            val subLayout = buildStaticLayout(subText, mutedPaint, (cardWidth - 14f).toInt())

            currentPage.drawCommands.add { canvas ->
              val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_WARM }
              canvas.drawRoundRect(
                RectF(cardLeft, rowTop, cardRight, rowTop + cardHeight),
                8f,
                8f,
                cardPaint,
              )
              val imgRect =
                RectF(cardLeft + 6f, rowTop + 6f, cardRight - 6f, rowTop + 6f + imgHeight)
              val bmp = decodeScaledBitmapForPdf(imgFile, 360)
              if (bmp != null) {
                try {
                  val srcRect = centerCropSrcRect(bmp, imgRect.width(), imgRect.height())
                  canvas.drawBitmap(bmp, srcRect, imgRect, null)
                } finally {
                  bmp.recycle()
                }
              }
              drawLayout(canvas, titleLayout, cardLeft + 7f, rowTop + imgHeight + 10f)
              drawLayout(
                canvas,
                subLayout,
                cardLeft + 7f,
                rowTop + imgHeight + 10f + titleLayout.height,
              )
            }
          }
          currentPage.cursorY += cardHeight + 10f
        }
      }
    }

    // 9. Amar Taka Summary (Wallets, Savings Goals, Debts)
    if (input.includeAmarTakaSummary) {
      val activeWallets = input.walletBalances.filter { !it.wallet.isArchived }
      val activeGoals = input.savingsGoalSummaries.filter { !it.goal.isArchived }
      val debt = input.debtOverview
      val hasAnyAmarTaka =
        activeWallets.isNotEmpty() ||
          activeGoals.isNotEmpty() ||
          (debt != null && (debt.totalToReceive > 0.0 || debt.totalToPay > 0.0 || debt.personGroups.isNotEmpty()))
      if (hasAnyAmarTaka) {
        addDivider()
        addSectionHeader(
          if (lang == AppLanguage.ENGLISH) "My Money Summary (Wallets, Savings & Debts)"
          else "আমার টাকা সারসংক্ষেপ (ওয়ালেট, সঞ্চয় ও ধার-দেনা)"
        )

        if (activeWallets.isNotEmpty()) {
          val wPairs =
            buildList {
              add(
                (if (lang == AppLanguage.ENGLISH) "Total Wallet Balance" else "মোট ওয়ালেট ব্যালেন্স") to
                  BengaliFormatters.formatTaka(input.totalWalletBalance, language = lang)
              )
              activeWallets.forEach { wb ->
                add(
                  wb.wallet.name to BengaliFormatters.formatTaka(wb.balance, language = lang)
                )
              }
            }
          val rowH = 19f
          val boxH = wPairs.size * rowH + 14f
          ensureSpace(boxH + 8f)
          val boxTop = currentPage.cursorY
          currentPage.drawCommands.add { canvas ->
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_WARM }
            canvas.drawRoundRect(
              RectF(MARGIN_H, boxTop, PAGE_WIDTH - MARGIN_H, boxTop + boxH),
              8f,
              8f,
              cardPaint,
            )
            wPairs.forEachIndexed { idx, (k, v) ->
              val ry = boxTop + 9f + idx * rowH
              val kl = buildStaticLayout(k, if (idx == 0) bodyBoldPaint else mutedPaint, 240)
              val vl =
                buildStaticLayout(
                  v,
                  bodyBoldPaint,
                  (CONTENT_WIDTH - 260f).toInt(),
                  Layout.Alignment.ALIGN_OPPOSITE,
                )
              drawLayout(canvas, kl, MARGIN_H + 12f, ry)
              drawLayout(canvas, vl, PAGE_WIDTH - MARGIN_H - 12f - vl.width, ry)
            }
          }
          currentPage.cursorY += boxH + 10f
        }

        if (activeGoals.isNotEmpty()) {
          val goalHdr =
            if (lang == AppLanguage.ENGLISH) "Savings Goals" else "সঞ্চয় লক্ষ্য"
          ensureSpace(22f)
          val gy = currentPage.cursorY
          val gHdrL = buildStaticLayout(goalHdr, bodyBoldPaint, CONTENT_WIDTH.toInt())
          currentPage.drawCommands.add { canvas -> drawLayout(canvas, gHdrL, MARGIN_H + 2f, gy) }
          currentPage.cursorY += gHdrL.height + 6f

          activeGoals.forEach { gs ->
            ensureSpace(22f)
            val ry = currentPage.cursorY
            val pct = BengaliFormatters.formatPercentBengali(gs.progressRatio, lang)
            val savedStr = BengaliFormatters.formatTaka(gs.savedAmount, language = lang)
            val targetStr = BengaliFormatters.formatTaka(gs.goal.targetAmount, language = lang)
            val rightTxt = "$savedStr / $targetStr ($pct)"
            val lL = buildStaticLayout(gs.goal.name, bodyPaint, (CONTENT_WIDTH * 0.45f).toInt())
            val rL =
              buildStaticLayout(
                rightTxt,
                bodyBoldPaint,
                (CONTENT_WIDTH * 0.50f).toInt(),
                Layout.Alignment.ALIGN_OPPOSITE,
              )
            currentPage.drawCommands.add { canvas ->
              drawLayout(canvas, lL, MARGIN_H + 6f, ry)
              drawLayout(canvas, rL, PAGE_WIDTH - MARGIN_H - 6f - rL.width, ry)
            }
            currentPage.cursorY += maxOf(lL.height, rL.height) + 6f
          }
          addSpace(6f)
        }

        if (debt != null && (debt.totalToReceive > 0.0 || debt.totalToPay > 0.0 || debt.personGroups.isNotEmpty())) {
          val dPairs =
            listOf(
              (if (lang == AppLanguage.ENGLISH) "Receivable (পাব)" else "মোট পাব") to
                BengaliFormatters.formatTaka(debt.totalToReceive, language = lang),
              (if (lang == AppLanguage.ENGLISH) "Payable (দিতে হবে)" else "মোট দিতে হবে") to
                BengaliFormatters.formatTaka(debt.totalToPay, language = lang),
            )
          val rowH = 19f
          val boxH = dPairs.size * rowH + 14f
          ensureSpace(boxH + 8f)
          val boxTop = currentPage.cursorY
          currentPage.drawCommands.add { canvas ->
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_LIGHT_GREEN }
            canvas.drawRoundRect(
              RectF(MARGIN_H, boxTop, PAGE_WIDTH - MARGIN_H, boxTop + boxH),
              8f,
              8f,
              cardPaint,
            )
            dPairs.forEachIndexed { idx, (k, v) ->
              val ry = boxTop + 9f + idx * rowH
              val kl = buildStaticLayout(k, bodyBoldPaint, 220)
              val vl =
                buildStaticLayout(
                  v,
                  bodyBoldPaint,
                  (CONTENT_WIDTH - 240f).toInt(),
                  Layout.Alignment.ALIGN_OPPOSITE,
                )
              drawLayout(canvas, kl, MARGIN_H + 12f, ry)
              drawLayout(canvas, vl, PAGE_WIDTH - MARGIN_H - 12f - vl.width, ry)
            }
          }
            currentPage.cursorY += boxH + 10f
          }

          val owedShops = input.shopSummaries.filter { !it.shop.isArchived && it.owedAmount > 0.001 }
          if (owedShops.isNotEmpty() || input.totalShopOwed > 0.001) {
            val shopHdr =
              if (lang == AppLanguage.ENGLISH) {
                "Shop Credit Owed (Total ${BengaliFormatters.formatTaka(input.totalShopOwed, language = lang)})"
              } else {
                "দোকান বাকি (মোট ${BengaliFormatters.formatTaka(input.totalShopOwed, language = lang)})"
              }
            ensureSpace(24f)
            val sy = currentPage.cursorY
            val sHdrL = buildStaticLayout(shopHdr, bodyBoldPaint, CONTENT_WIDTH.toInt())
            currentPage.drawCommands.add { canvas -> drawLayout(canvas, sHdrL, MARGIN_H + 2f, sy) }
            currentPage.cursorY += sHdrL.height + 6f

            owedShops.forEach { ss ->
              ensureSpace(20f)
              val ry = currentPage.cursorY
              val owedTxt = BengaliFormatters.formatTaka(ss.owedAmount, language = lang)
              val lL = buildStaticLayout(ss.shop.name, bodyPaint, (CONTENT_WIDTH * 0.55f).toInt())
              val rL =
                buildStaticLayout(
                  owedTxt,
                  bodyBoldPaint,
                  (CONTENT_WIDTH * 0.40f).toInt(),
                  Layout.Alignment.ALIGN_OPPOSITE,
                )
              currentPage.drawCommands.add { canvas ->
                drawLayout(canvas, lL, MARGIN_H + 6f, ry)
                drawLayout(canvas, rL, PAGE_WIDTH - MARGIN_H - 6f - rL.width, ry)
              }
              currentPage.cursorY += maxOf(lL.height, rL.height) + 5f
            }
            addSpace(6f)
          }
        }
      }

    return pages
  }

  private fun decodeScaledBitmapForPdf(file: File, maxDim: Int): Bitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
          sample *= 2
        }
        BitmapFactory.decodeFile(
          file.absolutePath,
          BitmapFactory.Options().apply { inSampleSize = sample },
        )
      }
      .getOrNull()
  }

  private fun centerCropSrcRect(bmp: Bitmap, targetW: Float, targetH: Float): Rect {
    val srcW = bmp.width.toFloat()
    val srcH = bmp.height.toFloat()
    val targetRatio = targetW / targetH.coerceAtLeast(1f)
    val srcRatio = srcW / srcH.coerceAtLeast(1f)
    return if (srcRatio > targetRatio) {
      val desiredW = (srcH * targetRatio).toInt().coerceIn(1, bmp.width)
      val left = ((bmp.width - desiredW) / 2).coerceAtLeast(0)
      Rect(left, 0, left + desiredW, bmp.height)
    } else {
      val desiredH = (srcW / targetRatio).toInt().coerceIn(1, bmp.height)
      val top = ((bmp.height - desiredH) / 2).coerceAtLeast(0)
      Rect(0, top, bmp.width, top + desiredH)
    }
  }

  private fun createTextPaint(typeface: Typeface, sizePt: Float, colorInt: Int): TextPaint =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      this.typeface = typeface
      textSize = sizePt
      color = colorInt
    }

  private fun buildStaticLayout(
    text: String,
    paint: TextPaint,
    widthPx: Int,
    alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
  ): StaticLayout {
    val safeWidth = widthPx.coerceAtLeast(1)
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
      .setAlignment(alignment)
      .setLineSpacing(0f, 1.12f)
      .setIncludePad(false)
      .build()
  }

  private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
  }

  fun generateYearlyPdf(context: Context, input: YearlyPdfReportInput): GeneratedPdfResult {
    val pages = buildYearlyPagePlans(context, input)
    val totalPages = pages.size.coerceAtLeast(1)
    val lang = input.language
    val doc = PdfDocument()
    try {
      pages.forEachIndexed { idx, plan ->
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, idx + 1).create()
        val page = doc.startPage(pageInfo)
        renderPlanToCanvas(
          context = context,
          canvas = page.canvas,
          plan = plan,
          pageNumber = idx + 1,
          totalPages = totalPages,
          language = lang,
        )
        doc.finishPage(page)
      }

      val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
      val fileName = "KhorochKhata_Yearly_${input.generatedDateIso}.pdf"
      val outFile = File(reportsDir, fileName)
      FileOutputStream(outFile).use { fos ->
        doc.writeTo(fos)
        fos.flush()
      }
      return GeneratedPdfResult(
        file = outFile,
        fileName = fileName,
        yearMonth = input.generatedDateIso.take(7),
        pageCount = totalPages,
        entryCount = input.summary.periodsCount,
      )
    } finally {
      doc.close()
    }
  }

  internal fun buildYearlyPagePlans(
    context: Context,
    input: YearlyPdfReportInput,
  ): List<PageRenderPlan> {
    val baseTypeface =
      runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        ?: Typeface.DEFAULT
    val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)
    val normalTypeface = Typeface.create(baseTypeface, Typeface.NORMAL)

    val lang = input.language
    val summary = input.summary
    val generatedDateLabel = BengaliFormatters.formatBengaliDate(input.generatedDateIso, lang)
    val titlePaint = createTextPaint(boldTypeface, 18f, Color.WHITE)
    val subtitlePaint = createTextPaint(normalTypeface, 10.5f, 0xFFE3F1EC.toInt())
    val sectionTitlePaint = createTextPaint(boldTypeface, 12.5f, COLOR_GREEN)
    val bodyPaint = createTextPaint(normalTypeface, 10f, COLOR_INK)
    val bodyBoldPaint = createTextPaint(boldTypeface, 10f, COLOR_INK)
    val mutedPaint = createTextPaint(normalTypeface, 9f, COLOR_MUTED)

    val pages = mutableListOf<PageRenderPlan>()
    var currentPage = PageRenderPlan()
    pages.add(currentPage)

    fun startNewPage(): PageRenderPlan {
      val next = PageRenderPlan()
      pages.add(next)
      currentPage = next
      return next
    }

    fun ensureSpace(neededHeight: Float) {
      if (currentPage.cursorY + neededHeight > MAX_Y) {
        startNewPage()
      }
    }

    fun addSectionHeader(text: String) {
      ensureSpace(26f)
      val layout = buildStaticLayout(text, sectionTitlePaint, CONTENT_WIDTH.toInt())
      val y = currentPage.cursorY
      currentPage.drawCommands.add { canvas -> drawLayout(canvas, layout, MARGIN_H, y) }
      currentPage.cursorY += layout.height + 6f
    }

    // Banner
    val headerTitle =
      if (lang == AppLanguage.ENGLISH) "KhorochKhata - Yearly Report"
      else "খরচখাতা - বার্ষিক রিপোর্ট"
    val subLine =
      buildString {
        if (summary.rangeLabel.isNotBlank()) append(summary.rangeLabel)
        else append(generatedDateLabel)
        if (input.profileName.isNotBlank()) {
          append("  •  ").append(input.profileName.trim())
        }
        append("  •  ").append(generatedDateLabel)
      }
    val tLayout = buildStaticLayout(headerTitle, titlePaint, (CONTENT_WIDTH - 24f).toInt())
    val sLayout = buildStaticLayout(subLine, subtitlePaint, (CONTENT_WIDTH - 24f).toInt())
    val bannerHeight = tLayout.height + sLayout.height + 26f
    val bannerTop = currentPage.cursorY
    currentPage.drawCommands.add { canvas ->
      val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GREEN }
      canvas.drawRoundRect(
        RectF(MARGIN_H, bannerTop, PAGE_WIDTH - MARGIN_H, bannerTop + bannerHeight),
        12f,
        12f,
        bgPaint,
      )
      drawLayout(canvas, tLayout, MARGIN_H + 14f, bannerTop + 11f)
      drawLayout(canvas, sLayout, MARGIN_H + 14f, bannerTop + 15f + tLayout.height)
    }
    currentPage.cursorY += bannerHeight + 14f

    // Summary & Averages Box
    addSectionHeader(if (lang == AppLanguage.ENGLISH) "Yearly Totals & Averages" else "বার্ষিক সারসংক্ষেপ ও গড়")
    val rows =
      if (lang == AppLanguage.ENGLISH) {
        listOf(
          "Periods Included" to BengaliFormatters.formatInt(summary.periodsCount, lang),
          "Total Income" to BengaliFormatters.formatTaka(summary.totalIncome, language = lang),
          "Total Expenses" to BengaliFormatters.formatTaka(summary.totalExpense, language = lang),
          "Net Savings" to BengaliFormatters.formatTaka(summary.totalSavings, language = lang),
          "Avg Income / Period" to BengaliFormatters.formatTaka(summary.avgIncomePerPeriod, language = lang),
          "Avg Expense / Period" to BengaliFormatters.formatTaka(summary.avgExpensePerPeriod, language = lang),
          "Avg Savings / Period" to BengaliFormatters.formatTaka(summary.avgSavingsPerPeriod, language = lang),
        )
      } else {
        listOf(
          "মোট মাস (পিরিয়ড)" to "${BengaliFormatters.formatInt(summary.periodsCount, lang)}টি",
          "মোট আয়" to BengaliFormatters.formatTaka(summary.totalIncome, language = lang),
          "মোট খরচ" to BengaliFormatters.formatTaka(summary.totalExpense, language = lang),
          "মোট সঞ্চয়" to BengaliFormatters.formatTaka(summary.totalSavings, language = lang),
          "মাসিক গড় আয়" to BengaliFormatters.formatTaka(summary.avgIncomePerPeriod, language = lang),
          "মাসিক গড় খরচ" to BengaliFormatters.formatTaka(summary.avgExpensePerPeriod, language = lang),
          "মাসিক গড় সঞ্চয়" to BengaliFormatters.formatTaka(summary.avgSavingsPerPeriod, language = lang),
        )
      }
    val rowHeight = 20f
    val boxHeight = rows.size * rowHeight + 16f
    ensureSpace(boxHeight + 8f)
    val boxTop = currentPage.cursorY
    currentPage.drawCommands.add { canvas ->
      val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_WARM }
      canvas.drawRoundRect(
        RectF(MARGIN_H, boxTop, PAGE_WIDTH - MARGIN_H, boxTop + boxHeight),
        10f,
        10f,
        cardPaint,
      )
      rows.forEachIndexed { idx, (k, v) ->
        val ry = boxTop + 10f + idx * rowHeight
        val kl = buildStaticLayout(k, mutedPaint, 220)
        val vl =
          buildStaticLayout(
            v,
            bodyBoldPaint,
            (CONTENT_WIDTH - 244f).toInt(),
            Layout.Alignment.ALIGN_OPPOSITE,
          )
        drawLayout(canvas, kl, MARGIN_H + 12f, ry)
        drawLayout(canvas, vl, PAGE_WIDTH - MARGIN_H - 12f - vl.width, ry)
      }
    }
    currentPage.cursorY += boxHeight + 14f

    // Period-by-period Breakdown Table
    if (summary.periodPoints.isNotEmpty()) {
      addSectionHeader(
        if (lang == AppLanguage.ENGLISH) "Period Breakdown (Income / Expense / Savings)"
        else "প্রতি মাসের আয়, খরচ ও সঞ্চয়"
      )
      summary.periodPoints.forEach { pt ->
        val incStr = BengaliFormatters.formatTaka(pt.income, language = lang)
        val expStr = BengaliFormatters.formatTaka(pt.expense, language = lang)
        val savStr = BengaliFormatters.formatTaka(pt.savings, language = lang)
        val leftLayout = buildStaticLayout(pt.fullLabel, bodyBoldPaint, (CONTENT_WIDTH * 0.40f).toInt())
        val rightText = "$incStr / $expStr / $savStr"
        val rightLayout =
          buildStaticLayout(
            rightText,
            bodyPaint,
            (CONTENT_WIDTH * 0.56f).toInt(),
            Layout.Alignment.ALIGN_OPPOSITE,
          )
        val h = maxOf(leftLayout.height, rightLayout.height) + 8f
        ensureSpace(h)
        val ry = currentPage.cursorY
        currentPage.drawCommands.add { canvas ->
          drawLayout(canvas, leftLayout, MARGIN_H + 4f, ry + 2f)
          drawLayout(canvas, rightLayout, PAGE_WIDTH - MARGIN_H - 4f - rightLayout.width, ry + 2f)
          val divPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
              color = COLOR_DIVIDER
              strokeWidth = 0.5f
            }
          canvas.drawLine(MARGIN_H, ry + h - 1f, PAGE_WIDTH - MARGIN_H, ry + h - 1f, divPaint)
        }
        currentPage.cursorY += h
      }
      currentPage.cursorY += 12f
    }

    // Category Share Breakdown
    if (summary.topCategories.isNotEmpty()) {
      addSectionHeader(
        if (lang == AppLanguage.ENGLISH) "Yearly Expense Share by Category"
        else "ক্যাটাগরি অনুযায়ী বার্ষিক খরচের অংশ"
      )
      summary.topCategories.forEach { item ->
        ensureSpace(20f)
        val ry = currentPage.cursorY
        val pctStr = BengaliFormatters.formatPercentBengali(item.sharePercent, lang)
        val amtStr = "${BengaliFormatters.formatTaka(item.totalAmount, language = lang)} ($pctStr)"
        currentPage.drawCommands.add { canvas ->
          val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = item.colorHex.toInt() }
          canvas.drawCircle(MARGIN_H + 6f, ry + 7f, 4f, dotPaint)
          val nl = buildStaticLayout(item.categoryName, bodyPaint, (CONTENT_WIDTH * 0.54f).toInt())
          val al =
            buildStaticLayout(
              amtStr,
              bodyBoldPaint,
              (CONTENT_WIDTH * 0.40f).toInt(),
              Layout.Alignment.ALIGN_OPPOSITE,
            )
          drawLayout(canvas, nl, MARGIN_H + 16f, ry)
          drawLayout(canvas, al, PAGE_WIDTH - MARGIN_H - al.width, ry)
        }
        currentPage.cursorY += 18f
      }
    }

    return pages
  }

  fun generateShopStatementPdf(
    context: Context,
    summary: ShopSummary,
    periodLabel: String,
    profileName: String,
    generatedDateIso: String,
    language: AppLanguage,
  ): GeneratedPdfResult {
    val pages =
      buildShopStatementPagePlans(
        context = context,
        summary = summary,
        periodLabel = periodLabel,
        profileName = profileName,
        generatedDateIso = generatedDateIso,
        language = language,
      )
    val totalPages = pages.size.coerceAtLeast(1)
    val doc = PdfDocument()
    try {
      pages.forEachIndexed { idx, plan ->
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, idx + 1).create()
        val page = doc.startPage(pageInfo)
        renderPlanToCanvas(
          context = context,
          canvas = page.canvas,
          plan = plan,
          pageNumber = idx + 1,
          totalPages = totalPages,
          language = language,
        )
        doc.finishPage(page)
      }
      val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
      val safeShopName =
        summary.shop.name.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "shop" }
      val fileName = "KhorochKhata_Shop_${safeShopName}_$generatedDateIso.pdf"
      val outFile = File(reportsDir, fileName)
      FileOutputStream(outFile).use { fos ->
        doc.writeTo(fos)
        fos.flush()
      }
      return GeneratedPdfResult(
        file = outFile,
        fileName = fileName,
        yearMonth = generatedDateIso.take(7),
        pageCount = totalPages,
        entryCount = summary.timeline.size,
      )
    } finally {
      doc.close()
    }
  }

  internal fun buildShopStatementPagePlans(
    context: Context,
    summary: ShopSummary,
    periodLabel: String,
    profileName: String,
    generatedDateIso: String,
    language: AppLanguage,
  ): List<PageRenderPlan> {
    val baseTypeface =
      runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        ?: Typeface.DEFAULT
    val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)
    val normalTypeface = Typeface.create(baseTypeface, Typeface.NORMAL)

    val generatedLabel = BengaliFormatters.formatBengaliDate(generatedDateIso, language)
    val titlePaint = createTextPaint(boldTypeface, 17f, Color.WHITE)
    val subtitlePaint = createTextPaint(normalTypeface, 10f, 0xFFE3F1EC.toInt())
    val sectionTitlePaint = createTextPaint(boldTypeface, 12.5f, COLOR_GREEN)
    val bodyPaint = createTextPaint(normalTypeface, 10f, COLOR_INK)
    val bodyBoldPaint = createTextPaint(boldTypeface, 10f, COLOR_INK)
    val mutedPaint = createTextPaint(normalTypeface, 9f, COLOR_MUTED)
    val redBoldPaint = createTextPaint(boldTypeface, 10f, COLOR_RED)
    val greenBoldPaint = createTextPaint(boldTypeface, 10f, COLOR_GREEN)

    val pages = mutableListOf<PageRenderPlan>()
    var currentPage = PageRenderPlan()
    pages.add(currentPage)

    fun ensureSpace(neededHeight: Float) {
      if (currentPage.cursorY + neededHeight > MAX_Y) {
        val next = PageRenderPlan()
        pages.add(next)
        currentPage = next
      }
    }

    fun addSectionHeader(text: String) {
      ensureSpace(26f)
      val layout = buildStaticLayout(text, sectionTitlePaint, CONTENT_WIDTH.toInt())
      val y = currentPage.cursorY
      currentPage.drawCommands.add { canvas -> drawLayout(canvas, layout, MARGIN_H, y) }
      currentPage.cursorY += layout.height + 6f
    }

    val headerTitle =
      if (language == AppLanguage.ENGLISH) "Shop Credit Statement • ${summary.shop.name}"
      else "দোকান বাকি হিসাব • ${summary.shop.name}"
    val subParts =
      buildList {
        add(summary.shop.shopTypeEnum.displayName(language == AppLanguage.ENGLISH))
        if (periodLabel.isNotBlank()) add(periodLabel)
        if (summary.shop.phone.isNotBlank()) add(summary.shop.phone)
        if (profileName.isNotBlank()) add(profileName.trim())
        add(generatedLabel)
      }.joinToString("  •  ")

    val tLayout = buildStaticLayout(headerTitle, titlePaint, (CONTENT_WIDTH - 24f).toInt())
    val sLayout = buildStaticLayout(subParts, subtitlePaint, (CONTENT_WIDTH - 24f).toInt())
    val bannerH = tLayout.height + sLayout.height + 24f
    val bannerTop = currentPage.cursorY
    currentPage.drawCommands.add { canvas ->
      val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_GREEN }
      canvas.drawRoundRect(
        RectF(MARGIN_H, bannerTop, PAGE_WIDTH - MARGIN_H, bannerTop + bannerH),
        12f,
        12f,
        bgPaint,
      )
      drawLayout(canvas, tLayout, MARGIN_H + 14f, bannerTop + 10f)
      drawLayout(canvas, sLayout, MARGIN_H + 14f, bannerTop + 14f + tLayout.height)
    }
    currentPage.cursorY += bannerH + 14f

    val statPairs =
      if (language == AppLanguage.ENGLISH) {
        listOf(
          "Total Owed" to BengaliFormatters.formatTaka(summary.owedAmount, language = language),
          "This Period Purchases" to BengaliFormatters.formatTaka(summary.totalPurchasedThisPeriod, language = language),
          "Total Purchased (All)" to BengaliFormatters.formatTaka(summary.totalPurchased, language = language),
          "Total Paid" to BengaliFormatters.formatTaka(summary.totalPaid, language = language),
        )
      } else {
        listOf(
          "বর্তমান মোট বাকি" to BengaliFormatters.formatTaka(summary.owedAmount, language = language),
          "এই মাসে কেনা" to BengaliFormatters.formatTaka(summary.totalPurchasedThisPeriod, language = language),
          "সর্বমোট বাকি কেনা" to BengaliFormatters.formatTaka(summary.totalPurchased, language = language),
          "মোট পরিশোধ" to BengaliFormatters.formatTaka(summary.totalPaid, language = language),
        )
      }
    val boxH = statPairs.size * 20f + 16f
    ensureSpace(boxH + 8f)
    val boxTop = currentPage.cursorY
    currentPage.drawCommands.add { canvas ->
      val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_WARM }
      canvas.drawRoundRect(
        RectF(MARGIN_H, boxTop, PAGE_WIDTH - MARGIN_H, boxTop + boxH),
        10f,
        10f,
        cardPaint,
      )
      statPairs.forEachIndexed { idx, (k, v) ->
        val ry = boxTop + 10f + idx * 20f
        val kl = buildStaticLayout(k, if (idx == 0) bodyBoldPaint else mutedPaint, 240)
        val vl =
          buildStaticLayout(
            v,
            if (idx == 0) redBoldPaint else bodyBoldPaint,
            (CONTENT_WIDTH - 260f).toInt(),
            Layout.Alignment.ALIGN_OPPOSITE,
          )
        drawLayout(canvas, kl, MARGIN_H + 12f, ry)
        drawLayout(canvas, vl, PAGE_WIDTH - MARGIN_H - 12f - vl.width, ry)
      }
    }
    currentPage.cursorY += boxH + 14f

    addSectionHeader(if (language == AppLanguage.ENGLISH) "Timeline (Purchases & Payments)" else "লেনদেনের বিবরণী (কেনাকাটা ও পরিশোধ)")
    summary.timeline.forEach { item ->
      val dateStr = BengaliFormatters.formatBengaliShortDate(item.dateIso, language)
      val prefix = if (item.type == ShopTimelineType.PURCHASE) "+" else "-"
      val amtTxt = "$prefix${BengaliFormatters.formatTaka(item.amount, language = language)}"
      val balTxt =
        (if (language == AppLanguage.ENGLISH) "Bal: " else "বাকি: ") +
          BengaliFormatters.formatTaka(item.runningBalance, language = language)
      val leftL = buildStaticLayout("$dateStr · ${item.title}", bodyBoldPaint, (CONTENT_WIDTH * 0.62f).toInt())
      val subText =
        buildString {
          if (item.subtitle.isNotBlank()) append(item.subtitle)
          item.purchaseDetail?.items?.takeIf { it.isNotEmpty() }?.let { lines ->
            val itemsSummary =
              lines.joinToString("; ") { l ->
                val q =
                  if (l.quantity % 1.0 == 0.0) l.quantity.toInt().toString()
                  else l.quantity.toString()
                "${l.itemName} ($q × ${BengaliFormatters.formatTaka(l.unitPrice, language = language)})"
              }
            if (isNotEmpty()) append(" • ")
            append(itemsSummary)
          }
        }
      val subL =
        if (subText.isNotBlank()) buildStaticLayout(subText, mutedPaint, (CONTENT_WIDTH * 0.62f).toInt())
        else null
      val amtPaint = if (item.type == ShopTimelineType.PURCHASE) redBoldPaint else greenBoldPaint
      val rightTopL =
        buildStaticLayout(
          amtTxt,
          amtPaint,
          (CONTENT_WIDTH * 0.34f).toInt(),
          Layout.Alignment.ALIGN_OPPOSITE,
        )
      val rightSubL =
        buildStaticLayout(
          balTxt,
          mutedPaint,
          (CONTENT_WIDTH * 0.34f).toInt(),
          Layout.Alignment.ALIGN_OPPOSITE,
        )
      val rowH = maxOf(leftL.height + (subL?.height ?: 0), rightTopL.height + rightSubL.height) + 12f
      ensureSpace(rowH)
      val ry = currentPage.cursorY
      currentPage.drawCommands.add { canvas ->
        drawLayout(canvas, leftL, MARGIN_H + 4f, ry + 3f)
        if (subL != null) {
          drawLayout(canvas, subL, MARGIN_H + 4f, ry + 5f + leftL.height)
        }
        drawLayout(canvas, rightTopL, PAGE_WIDTH - MARGIN_H - 4f - rightTopL.width, ry + 3f)
        drawLayout(canvas, rightSubL, PAGE_WIDTH - MARGIN_H - 4f - rightSubL.width, ry + 5f + rightTopL.height)
        val divP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_DIVIDER; strokeWidth = 0.5f }
        canvas.drawLine(MARGIN_H, ry + rowH - 1f, PAGE_WIDTH - MARGIN_H, ry + rowH - 1f, divP)
      }
      currentPage.cursorY += rowH
    }

    return pages
  }
}
