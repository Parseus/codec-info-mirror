package com.parseus.codecinfo.utils

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.collection.ObjectList
import androidx.core.graphics.withTranslation
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.ExportScope
import com.parseus.codecinfo.data.codecinfo.getDetailedCodecInfo
import com.parseus.codecinfo.data.codecinfo.getSimpleCodecInfoList
import com.parseus.codecinfo.data.codecinfo.isDetailedCodecInfoComplete
import com.parseus.codecinfo.data.drm.getExportableDrmInfo
import com.parseus.codecinfo.data.drm.getSimpleDrmInfoList
import java.io.FileOutputStream
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PrintableLine(
    val label: String?,
    val value: String,
    val isMonospace: Boolean = false,
)

data class PrintableSection(
    val heading: String?,
    val lines: List<PrintableLine>,
)

data class PrintableReport(
    val title: String,
    val subtitle: String,
    val jobName: String,
    val sections: List<PrintableSection>,
)

private fun ObjectList<DetailsProperty>.toPrintableLines(): List<PrintableLine> {
    val result = ArrayList<PrintableLine>(size)
    forEach { property ->
        result.add(
            PrintableLine(
                label = property.name.ifEmpty { null },
                value = property.value,
                isMonospace = property.isMonospace,
            )
        )
    }
    return result
}

suspend fun buildPrintableReport(
    context: Context,
    scope: ExportScope,
    cachedProperties: ObjectList<DetailsProperty>? = null,
): PrintableReport =
    withContext(Dispatchers.IO) {
        val subtitle =
            context.getString(
                R.string.print_device_summary,
                Build.MANUFACTURER,
                Build.MODEL,
                Build.VERSION.RELEASE,
                Build.VERSION.SDK_INT.toString(),
            )
        val title: String
        val sections = mutableListOf<PrintableSection>()

        when (scope) {
            is ExportScope.CurrentList -> {
                title =
                    context.getString(if (scope.isDrm) R.string.drm_list else R.string.codec_list)
                val lines =
                    if (scope.isDrm) {
                        getSimpleDrmInfoList(context).asList().map {
                            PrintableLine(it.drmName, it.drmUuid.toString(), isMonospace = true)
                        }
                    } else {
                        (getSimpleCodecInfoList(context, true).asList() +
                                getSimpleCodecInfoList(context, false).asList())
                            .map { PrintableLine(it.codecName, it.codecId, isMonospace = true) }
                    }
                sections.add(PrintableSection(heading = null, lines = lines))
            }
            ExportScope.CodecAndDrmList -> {
                title =
                    context.getString(
                        R.string.export_codec_and_drm_list_format,
                        context.getString(R.string.codec_list),
                        context.getString(R.string.drm_list),
                    )
                val codecLines =
                    (getSimpleCodecInfoList(context, true).asList() +
                            getSimpleCodecInfoList(context, false).asList())
                        .map { PrintableLine(it.codecName, it.codecId, isMonospace = true) }
                sections.add(
                    PrintableSection(
                        heading = context.getString(R.string.codec_list),
                        lines = codecLines,
                    )
                )
                val drmLines =
                    getSimpleDrmInfoList(context).asList().map {
                        PrintableLine(it.drmName, it.drmUuid.toString(), isMonospace = true)
                    }
                sections.add(
                    PrintableSection(
                        heading = context.getString(R.string.drm_list),
                        lines = drmLines,
                    )
                )
            }
            ExportScope.AllInfo,
            is ExportScope.Selection -> {
                title = getScopeShortLabel(context, scope)
                val codecs = scope.reportCodecs(context)
                for (codec in codecs) {
                    val props =
                        getDetailedCodecInfo(
                            context,
                            codec.codecId,
                            codec.codecName,
                            logToLogcat = false,
                        )
                    sections.add(
                        PrintableSection(
                            heading = "${codec.codecId} (${codec.codecName})",
                            lines = props.toPrintableLines(),
                        )
                    )
                }
                scope.reportDrms(context).forEach { drm ->
                    val props = getExportableDrmInfo(context, drm.drmUuid)
                    sections.add(
                        PrintableSection(
                            heading = "${drm.drmName} (${drm.drmUuid})",
                            lines = props.toPrintableLines(),
                        )
                    )
                }
            }
            is ExportScope.CodecDetails -> {
                title =
                    context.getString(
                        R.string.export_title_with_name_format,
                        context.getString(R.string.codec_details),
                        scope.codecName,
                    )
                val props =
                    if (
                        cachedProperties != null &&
                            isDetailedCodecInfoComplete(scope.codecId, scope.codecName)
                    ) {
                        cachedProperties
                    } else {
                        getDetailedCodecInfo(
                            context,
                            scope.codecId,
                            scope.codecName,
                            logToLogcat = false,
                        )
                    }
                val lines = buildList {
                    add(
                        PrintableLine(
                            label = context.getString(R.string.codec_mime_type),
                            value = scope.codecId,
                            isMonospace = true,
                        )
                    )
                    addAll(props.toPrintableLines())
                }
                sections.add(PrintableSection(heading = null, lines = lines))
            }
            is ExportScope.DrmDetails -> {
                title =
                    context.getString(
                        R.string.export_title_with_name_format,
                        context.getString(R.string.drm_details),
                        scope.drmName,
                    )
                val props = getExportableDrmInfo(context, scope.drmUuid, cachedProperties)
                val lines = buildList {
                    add(
                        PrintableLine(
                            label = context.getString(R.string.drm_property_uuid),
                            value = scope.drmUuid.toString(),
                            isMonospace = true,
                        )
                    )
                    addAll(props.toPrintableLines())
                }
                sections.add(PrintableSection(heading = null, lines = lines))
            }
            ExportScope.DeviceInfo -> {
                title = context.getString(R.string.device_info)
                val props = getDeviceInfoCapabilities(context)
                sections.add(PrintableSection(heading = null, lines = props.toPrintableLines()))
            }
        }

        PrintableReport(
            title = title,
            subtitle = subtitle,
            jobName = context.getString(R.string.print_job_name, title),
            sections = sections,
        )
    }

fun Activity.launchPrintReport(report: PrintableReport): Boolean {
    val printManager = getSystemService(PrintManager::class.java) ?: return false
    return try {
        printManager.print(
            report.jobName,
            CodecInfoPrintDocumentAdapter(applicationContext, report),
            PrintAttributes.Builder().build(),
        )
        true
    } catch (_: Exception) {
        false
    }
}

private class CodecInfoPrintDocumentAdapter(
    private val context: Context,
    private val report: PrintableReport,
) : PrintDocumentAdapter() {

    private sealed interface PrintElement {
        val heightPx: Float
        val spaceAfterPx: Float

        data class Title(val layout: StaticLayout, override val spaceAfterPx: Float) :
            PrintElement {
            override val heightPx: Float = layout.height.toFloat()
        }

        data class Subtitle(val layout: StaticLayout, override val spaceAfterPx: Float) :
            PrintElement {
            override val heightPx: Float = layout.height.toFloat()
        }

        data class SectionHeading(val layout: StaticLayout, override val spaceAfterPx: Float) :
            PrintElement {
            override val heightPx: Float = layout.height.toFloat() + 6f
        }

        data class PropertyBlock(
            val labelLayout: StaticLayout?,
            val valueLayout: StaticLayout,
            override val spaceAfterPx: Float,
        ) : PrintElement {
            override val heightPx: Float =
                (labelLayout?.height?.toFloat() ?: 0f) +
                    (if (labelLayout != null) 2f else 0f) +
                    valueLayout.height.toFloat()
        }
    }

    private class PreparedLayout(
        val attributes: PrintAttributes,
        val pageWidthPt: Int,
        val pageHeightPt: Int,
        val pages: List<List<PrintElement>>,
    )

    private val adapterScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var activeJob: Job? = null
    @Volatile private var preparedLayout: PreparedLayout? = null

    private val titlePaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    private val subtitlePaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 9.5f
        }
    private val headingPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    private val labelPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    private val bodyPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
        }
    private val monoBodyPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.5f
            typeface = Typeface.MONOSPACE
        }
    private val dividerPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.LTGRAY
            strokeWidth = 0.75f
        }
    private val footerPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.GRAY
            textSize = 8f
            textAlign = Paint.Align.CENTER
        }

    private fun buildLayout(text: CharSequence, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        activeJob?.cancel()
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }

        val job =
            adapterScope.launch(Dispatchers.Default) {
                try {
                    val layout =
                        buildPreparedLayout(
                            newAttributes = newAttributes,
                            isCancelled = {
                                coroutineContext.ensureActive()
                                cancellationSignal?.isCanceled == true
                            },
                        )
                    if (layout == null || cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return@launch
                    }

                    preparedLayout = layout
                    val info =
                        PrintDocumentInfo.Builder(report.jobName)
                            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                            .setPageCount(layout.pages.size)
                            .build()
                    callback.onLayoutFinished(info, true)
                } catch (_: CancellationException) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                    }
                }
            }
        activeJob = job
        cancellationSignal?.setOnCancelListener { job.cancel() }
    }

    override fun onWrite(
        pageRanges: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback,
    ) {
        activeJob?.cancel()
        if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            return
        }

        val layout = preparedLayout
        if (layout == null) {
            callback.onWriteFailed(context.getString(R.string.print_error))
            return
        }

        val job =
            adapterScope.launch(Dispatchers.IO) {
                try {
                    val completed =
                        writePdfDocument(
                            layout = layout,
                            pageRanges = pageRanges,
                            destination = destination,
                            isCancelled = {
                                coroutineContext.ensureActive()
                                cancellationSignal?.isCanceled == true
                            },
                        )
                    if (completed && cancellationSignal?.isCanceled != true) {
                        callback.onWriteFinished(pageRanges ?: arrayOf(PageRange.ALL_PAGES))
                    } else {
                        callback.onWriteCancelled()
                    }
                } catch (_: CancellationException) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                    }
                } catch (e: IOException) {
                    callback.onWriteFailed(e.message)
                }
            }
        activeJob = job
        cancellationSignal?.setOnCancelListener { job.cancel() }
    }

    override fun onFinish() {
        activeJob?.cancel()
        activeJob = null
        adapterScope.cancel()
        super.onFinish()
    }

    private fun buildPreparedLayout(
        newAttributes: PrintAttributes,
        isCancelled: () -> Boolean,
    ): PreparedLayout? {
        val mediaSize = newAttributes.mediaSize ?: PrintAttributes.MediaSize.ISO_A4
        val pageWidthPt = (mediaSize.widthMils * 72 / 1000).coerceAtLeast(144)
        val pageHeightPt = (mediaSize.heightMils * 72 / 1000).coerceAtLeast(144)

        val contentWidth = (pageWidthPt - MARGIN_PT * 2).toInt().coerceAtLeast(72)
        val contentHeight = pageHeightPt - MARGIN_PT * 2 - FOOTER_RESERVE_PT

        val elements = mutableListOf<PrintElement>()
        elements.add(
            PrintElement.Title(
                buildLayout(report.title, titlePaint, contentWidth),
                spaceAfterPx = 4f,
            )
        )
        elements.add(
            PrintElement.Subtitle(
                buildLayout(report.subtitle, subtitlePaint, contentWidth),
                spaceAfterPx = 14f,
            )
        )

        for ((heading, lines) in report.sections) {
            if (isCancelled()) return null
            heading?.let { sectionHeading ->
                elements.add(
                    PrintElement.SectionHeading(
                        buildLayout(sectionHeading, headingPaint, contentWidth),
                        spaceAfterPx = 6f,
                    )
                )
            }
            for ((label, value, isMonospace) in lines) {
                if (isCancelled()) return null
                appendPropertyBlocks(
                    elements = elements,
                    label = label,
                    value = value,
                    valuePaint = if (isMonospace) monoBodyPaint else bodyPaint,
                    contentWidth = contentWidth,
                    contentHeight = contentHeight,
                )
            }
        }

        return PreparedLayout(
            attributes = newAttributes,
            pageWidthPt = pageWidthPt,
            pageHeightPt = pageHeightPt,
            pages = paginateElements(elements, contentHeight),
        )
    }

    private fun appendPropertyBlocks(
        elements: MutableList<PrintElement>,
        label: String?,
        value: String,
        valuePaint: TextPaint,
        contentWidth: Int,
        contentHeight: Float,
    ) {
        val labelLayout = label?.let { buildLayout(it, labelPaint, contentWidth) }
        val fullValueLayout = buildLayout(value, valuePaint, contentWidth)
        val labelOverhead = if (labelLayout != null) labelLayout.height + 2f else 0f
        if (
            labelOverhead + fullValueLayout.height <= contentHeight ||
                fullValueLayout.lineCount <= 1
        ) {
            elements.add(
                PrintElement.PropertyBlock(labelLayout, fullValueLayout, spaceAfterPx = 6f)
            )
            return
        }

        var startLine = 0
        var remainingLabel = labelLayout
        while (startLine < fullValueLayout.lineCount) {
            val overhead = if (remainingLabel != null) remainingLabel.height + 2f else 0f
            val availableHeight = (contentHeight - overhead).coerceAtLeast(1f)
            val endLine = findFittingEndLine(fullValueLayout, startLine, availableHeight)
            val startChar = fullValueLayout.getLineStart(startLine)
            val endChar = fullValueLayout.getLineEnd(endLine).coerceAtMost(value.length)
            val sliceText = value.substring(startChar, endChar).trimEnd('\n')
            val sliceLayout = buildLayout(sliceText, valuePaint, contentWidth)
            val isLastSlice = endLine >= fullValueLayout.lineCount - 1
            elements.add(
                PrintElement.PropertyBlock(
                    labelLayout = remainingLabel,
                    valueLayout = sliceLayout,
                    spaceAfterPx = if (isLastSlice) 6f else 0f,
                )
            )
            remainingLabel = null
            startLine = endLine + 1
        }
    }

    private fun findFittingEndLine(
        layout: StaticLayout,
        startLine: Int,
        availableHeight: Float,
    ): Int {
        val startTop = layout.getLineTop(startLine)
        var endLine = startLine
        while (endLine + 1 < layout.lineCount) {
            val nextBottom = layout.getLineBottom(endLine + 1) - startTop
            if (nextBottom > availableHeight) break
            endLine++
        }
        return endLine
    }

    private fun paginateElements(
        elements: List<PrintElement>,
        contentHeight: Float,
    ): List<List<PrintElement>> {
        val paginated = mutableListOf<List<PrintElement>>()
        val currentPage = mutableListOf<PrintElement>()
        var currentY = 0f

        for (element in elements) {
            val totalHeight = element.heightPx + element.spaceAfterPx
            if (currentPage.isNotEmpty() && currentY + element.heightPx > contentHeight) {
                paginated.add(currentPage.toList())
                currentPage.clear()
                currentY = 0f
            }
            currentPage.add(element)
            currentY += totalHeight
        }
        if (currentPage.isNotEmpty()) {
            paginated.add(currentPage.toList())
        }
        return paginated
    }

    private fun writePdfDocument(
        layout: PreparedLayout,
        pageRanges: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        isCancelled: () -> Boolean,
    ): Boolean {
        val pdfDocument = PrintedPdfDocument(context, layout.attributes)
        try {
            val totalPages = layout.pages.size
            for (pageIndex in 0 until totalPages) {
                if (isCancelled()) return false
                if (!isPageInRange(pageRanges, pageIndex)) continue

                val page = pdfDocument.startPage(pageIndex)
                val canvas = page.canvas
                var y = MARGIN_PT

                for (element in layout.pages[pageIndex]) {
                    canvas.withTranslation(MARGIN_PT, y) {
                        when (element) {
                            is PrintElement.Title -> element.layout.draw(this)
                            is PrintElement.Subtitle -> element.layout.draw(this)
                            is PrintElement.SectionHeading -> {
                                element.layout.draw(this)
                                val dividerY = element.layout.height + 3f
                                drawLine(
                                    0f,
                                    dividerY,
                                    layout.pageWidthPt - MARGIN_PT * 2,
                                    dividerY,
                                    dividerPaint,
                                )
                            }

                            is PrintElement.PropertyBlock -> {
                                var offset = 0f
                                element.labelLayout?.let { label ->
                                    label.draw(this)
                                    offset += label.height + 2f
                                }
                                translate(0f, offset)
                                element.valueLayout.draw(this)
                            }
                        }
                    }
                    y += element.heightPx + element.spaceAfterPx
                }

                val footerText =
                    context.getString(R.string.print_page_footer, pageIndex + 1, totalPages)
                canvas.drawText(
                    footerText,
                    layout.pageWidthPt / 2f,
                    layout.pageHeightPt - MARGIN_PT / 2f,
                    footerPaint,
                )
                pdfDocument.finishPage(page)
            }

            if (isCancelled()) return false
            FileOutputStream(destination.fileDescriptor).use { output ->
                pdfDocument.writeTo(output)
            }
            return true
        } finally {
            pdfDocument.close()
        }
    }

    private fun isPageInRange(ranges: Array<out PageRange>?, pageIndex: Int): Boolean {
        return ranges.isNullOrEmpty() || ranges.any { range -> pageIndex in range.start..range.end }
    }

    companion object {
        private const val MARGIN_PT = 36f
        private const val FOOTER_RESERVE_PT = 20f
    }
}
