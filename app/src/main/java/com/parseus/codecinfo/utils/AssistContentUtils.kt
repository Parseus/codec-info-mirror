package com.parseus.codecinfo.utils

import android.app.Activity
import android.app.SearchManager
import android.app.assist.AssistContent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.collection.ObjectList
import androidx.core.net.toUri
import androidx.core.text.HtmlCompat
import com.parseus.codecinfo.BuildConfig
import com.parseus.codecinfo.R
import com.parseus.codecinfo.data.CodecSimpleInfo
import com.parseus.codecinfo.data.DetailsProperty
import com.parseus.codecinfo.data.DrmSimpleInfo
import com.parseus.codecinfo.data.InfoType
import com.parseus.codecinfo.data.SimpleInfo
import com.parseus.codecinfo.data.codecinfo.getCachedDetailedCodecInfo
import com.parseus.codecinfo.data.drm.getCachedDetailedDrmInfo
import com.parseus.codecinfo.data.knownproblems.DATABASES_INITIALIZED
import com.parseus.codecinfo.data.knownproblems.DEVICE_PROBLEMS_DB
import com.parseus.codecinfo.ui.AppNavKey
import com.parseus.codecinfo.viewmodels.ItemsViewModel
import com.parseus.codecinfo.viewmodels.SearchResultState
import com.parseus.codecinfo.viewmodels.SearchViewModel
import java.util.UUID
import kotlinx.serialization.json.JsonArrayBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

private const val SCHEMA_ORG_CONTEXT = "https://schema.org"
private const val HTTP_SCHEME = "http"
private const val HTTPS_SCHEME = "https"
private const val AUDIO_MIME_PREFIX = "audio/"

private const val MAX_ASSIST_PROPERTIES = 20
private const val MAX_PROPERTY_VALUE_LENGTH = 256
private const val MAX_LIST_ITEMS = 50
private const val MAX_CLIP_DATA_CHARS = 8_000
private const val MAX_ISSUE_DESCRIPTION_CHARS = 300

sealed interface AssistScreenContext {
    data class WebPage(val uri: Uri) : AssistScreenContext

    data class CodecDetails(
        val codecId: String,
        val codecName: String,
        val isAudio: Boolean? = null,
        val isEncoder: Boolean? = null,
        val isHardwareAccelerated: Boolean? = null,
    ) : AssistScreenContext

    data class DrmDetails(val drmName: String, val drmUuid: UUID) : AssistScreenContext

    data class ItemList(val infoType: InfoType, val items: ObjectList<out SimpleInfo>?) :
        AssistScreenContext

    data class Search(val query: String, val resultState: SearchResultState) : AssistScreenContext

    data object DeviceInfo : AssistScreenContext

    data object DeviceIssues : AssistScreenContext

    data object About : AssistScreenContext

    data object Settings : AssistScreenContext

    data object None : AssistScreenContext
}

fun isHttpWebUri(uri: Uri?): Boolean =
    uri != null &&
        (uri.scheme.equals(HTTP_SCHEME, ignoreCase = true) ||
            uri.scheme.equals(HTTPS_SCHEME, ignoreCase = true))

fun itemsForInfoType(
    itemsViewModel: ItemsViewModel,
    infoType: InfoType,
): ObjectList<out SimpleInfo>? =
    when (infoType) {
        InfoType.Audio -> itemsViewModel.allAudioState.value
        InfoType.Video -> itemsViewModel.allVideoState.value
        InfoType.DRM -> itemsViewModel.allDrmsState.value
    }

fun resolveAppNavAssistContext(
    openedUrl: Uri?,
    backstack: List<AppNavKey>,
    currentInfoType: InfoType,
    isSearchExpanded: Boolean,
    searchViewModel: SearchViewModel,
    itemsViewModel: ItemsViewModel,
): AssistScreenContext {
    val destination =
        backstack.lastOrNull { it !is AppNavKey.Share && it !is AppNavKey.KeyboardShortcuts }
            ?: AppNavKey.List
    return when {
        openedUrl != null && isHttpWebUri(openedUrl) -> AssistScreenContext.WebPage(openedUrl)
        isSearchExpanded && (destination == AppNavKey.List || destination is AppNavKey.Details) ->
            AssistScreenContext.Search(
                query = searchViewModel.queryState.text.toString(),
                resultState = searchViewModel.searchResultState.value,
            )
        else ->
            AssistDataHelper.mapDestinationToAssistContext(
                destination = destination,
                currentInfoType = currentInfoType,
                searchViewModel = searchViewModel,
                itemsViewModel = itemsViewModel,
            )
    }
}

fun populateAssistContent(
    context: Context,
    outContent: AssistContent,
    screenContext: AssistScreenContext,
    targetActivity: Class<out Activity>,
) {
    when (screenContext) {
        is AssistScreenContext.WebPage ->
            AssistContentBuilder.populateWebPage(outContent, screenContext)
        is AssistScreenContext.CodecDetails ->
            AssistContentBuilder.populateCodecDetails(
                context,
                outContent,
                screenContext,
                targetActivity,
            )
        is AssistScreenContext.DrmDetails ->
            AssistContentBuilder.populateDrmDetails(
                context,
                outContent,
                screenContext,
                targetActivity,
            )
        is AssistScreenContext.ItemList ->
            AssistContentBuilder.populateItemList(
                context,
                outContent,
                screenContext,
                targetActivity,
            )
        is AssistScreenContext.Search ->
            AssistContentBuilder.populateSearch(
                context,
                outContent,
                screenContext,
                targetActivity,
            )
        AssistScreenContext.DeviceInfo ->
            AssistContentBuilder.populateDeviceInfo(context, outContent, targetActivity)
        AssistScreenContext.DeviceIssues ->
            AssistContentBuilder.populateDeviceIssues(context, outContent, targetActivity)
        AssistScreenContext.About -> AssistContentBuilder.populateAbout(context, outContent)
        AssistScreenContext.Settings ->
            outContent.intent =
                Intent(context, targetActivity).setAction(Intent.ACTION_APPLICATION_PREFERENCES)
        AssistScreenContext.None -> Unit
    }
}

private object AssistContentBuilder {
    fun populateWebPage(outContent: AssistContent, page: AssistScreenContext.WebPage) {
        outContent.webUri = page.uri
        outContent.intent = Intent(Intent.ACTION_VIEW, page.uri)
        outContent.structuredData =
            buildJsonObject {
                put("@context", SCHEMA_ORG_CONTEXT)
                put("@type", "WebPage")
                put("url", page.uri.toString())
            }
                .toString()
    }

    fun populateCodecDetails(
        context: Context,
        outContent: AssistContent,
        codec: AssistScreenContext.CodecDetails,
        targetActivity: Class<out Activity>,
    ) {
        val isAudio =
            codec.isAudio ?: codec.codecId.startsWith(AUDIO_MIME_PREFIX, ignoreCase = true)
        outContent.intent =
            createOpenCodecIntent(context, targetActivity, codec.codecId, codec.codecName, isAudio)

        val properties = getCachedDetailedCodecInfo(codec.codecId, codec.codecName)
        val deviceSummary = AssistDataHelper.buildDeviceSummary(context)
        val description = AssistDataHelper.buildCodecDescription(context, codec, deviceSummary)
        val title =
            context.getString(
                R.string.export_title_with_name_format,
                context.getString(R.string.codec_details),
                codec.codecName,
            )

        outContent.structuredData =
            AssistDataHelper.buildDetailsStructuredData(
                name = codec.codecName,
                identifier = codec.codecId,
                description = description,
                properties = properties,
            )
        val mimeLine = "${context.getString(R.string.codec_mime_type)}: ${codec.codecId}"
        val clipText =
            AssistDataHelper.buildDetailsClipText(
                headerLines = listOf(title, mimeLine, deviceSummary),
                properties = properties,
            )
        outContent.clipData = ClipData.newPlainText(title, clipText)
    }

    fun populateDrmDetails(
        context: Context,
        outContent: AssistContent,
        drm: AssistScreenContext.DrmDetails,
        targetActivity: Class<out Activity>,
    ) {
        outContent.intent = createOpenDrmIntent(context, targetActivity, drm.drmUuid)

        val safeProperties =
            getCachedDetailedDrmInfo(drm.drmUuid)?.let {
                AssistDataHelper.filterSafeDrmProperties(context, it)
            }
        val deviceSummary = AssistDataHelper.buildDeviceSummary(context)
        val title =
            context.getString(
                R.string.export_title_with_name_format,
                context.getString(R.string.drm_details),
                drm.drmName,
            )
        val uuidString = drm.drmUuid.toString()

        outContent.structuredData =
            AssistDataHelper.buildDetailsStructuredData(
                name = drm.drmName,
                identifier = uuidString,
                description = "$title — $deviceSummary",
                properties = safeProperties,
            )
        val uuidLine = "${context.getString(R.string.drm_property_uuid)}: $uuidString"
        val clipText =
            AssistDataHelper.buildDetailsClipText(
                headerLines = listOf(title, uuidLine, deviceSummary),
                properties = safeProperties,
            )
        outContent.clipData = ClipData.newPlainText(title, clipText)
    }

    fun populateItemList(
        context: Context,
        outContent: AssistContent,
        itemList: AssistScreenContext.ItemList,
        targetActivity: Class<out Activity>,
    ) {
        outContent.intent =
            createOpenTabIntent(context, targetActivity, itemList.infoType.tabPosition)

        val listLabelRes =
            if (itemList.infoType == InfoType.DRM) R.string.drm_list else R.string.codec_list
        val name =
            "${context.getString(itemList.infoType.tabTextResId)} — ${context.getString(listLabelRes)}"
        val items = itemList.items
        outContent.structuredData =
            buildJsonObject {
                put("@context", SCHEMA_ORG_CONTEXT)
                put("@type", "ItemList")
                put("name", name)
                if (items != null) {
                    put("numberOfItems", items.size)
                    putJsonArray("itemListElement") {
                        val limit = minOf(items.size, MAX_LIST_ITEMS)
                        for (index in 0 until limit) {
                            addListItem(index + 1, items[index].displayName)
                        }
                    }
                }
            }
                .toString()
    }

    fun populateSearch(
        context: Context,
        outContent: AssistContent,
        search: AssistScreenContext.Search,
        targetActivity: Class<out Activity>,
    ) {
        val query = search.query
        if (query.isBlank()) {
            outContent.intent = Intent(context, targetActivity).setAction(ACTION_OPEN_SEARCH)
            return
        }

        outContent.intent =
            Intent(context, targetActivity)
                .setAction(Intent.ACTION_SEARCH)
                .putExtra(SearchManager.QUERY, query)

        val resultState = search.resultState
        val hasMatchingResults = !resultState.isLoading && resultState.query == query
        val matchedNames = if (hasMatchingResults) collectMatchedNames(resultState) else emptyList()

        outContent.structuredData =
            buildJsonObject {
                put("@context", SCHEMA_ORG_CONTEXT)
                put("@type", "SearchResultsPage")
                put("name", query)
                if (hasMatchingResults) {
                    val totalCount =
                        resultState.audioResults.size +
                            resultState.videoResults.size +
                            resultState.drmResults.size
                    putJsonObject("mainEntity") {
                        put("@type", "ItemList")
                        put("numberOfItems", totalCount)
                        putJsonArray("itemListElement") {
                            matchedNames.forEachIndexed { index, itemName ->
                                addListItem(index + 1, itemName)
                            }
                        }
                    }
                }
            }
                .toString()

        val clipLabel = context.getString(R.string.action_search)
        val clipText = AssistDataHelper.buildClipText(listOf(query) + matchedNames)
        outContent.clipData = ClipData.newPlainText(clipLabel, clipText)
    }

    fun populateDeviceInfo(
        context: Context,
        outContent: AssistContent,
        targetActivity: Class<out Activity>,
    ) {
        outContent.intent = Intent(context, targetActivity).setAction(ACTION_OPEN_DEVICE_INFO)
        val title = context.getString(R.string.device_info)
        val deviceSummary = AssistDataHelper.buildDeviceSummary(context)
        outContent.structuredData =
            buildJsonObject {
                put("@context", SCHEMA_ORG_CONTEXT)
                put("@type", "TechArticle")
                put("name", title)
                put("description", deviceSummary)
            }
                .toString()
        outContent.clipData = ClipData.newPlainText(title, "$title\n$deviceSummary")
    }

    fun populateDeviceIssues(
        context: Context,
        outContent: AssistContent,
        targetActivity: Class<out Activity>,
    ) {
        outContent.intent = Intent(context, targetActivity).setAction(ACTION_OPEN_DEVICE_ISSUES)
        val title = context.getString(R.string.action_warning)
        val issues =
            if (DATABASES_INITIALIZED) {
                DEVICE_PROBLEMS_DB.fastFilter { it.isAffected(context, null) }
            } else {
                null
            }
        outContent.structuredData =
            buildJsonObject {
                put("@context", SCHEMA_ORG_CONTEXT)
                put("@type", "ItemList")
                put("name", title)
                if (issues != null) {
                    put("numberOfItems", issues.size)
                    putJsonArray("itemListElement") {
                        val limit = minOf(issues.size, MAX_LIST_ITEMS)
                        for (index in 0 until limit) {
                            val issue = issues[index]
                            val plainDescription =
                                HtmlCompat.fromHtml(
                                        issue.description,
                                        HtmlCompat.FROM_HTML_MODE_COMPACT,
                                    )
                                    .toString()
                                    .trim()
                            val webUrl =
                                issue.urls.asList().firstOrNull { isHttpWebUri(it.toUri()) }
                            addListItem(
                                position = index + 1,
                                name =
                                    AssistDataHelper.truncateText(
                                        plainDescription,
                                        MAX_ISSUE_DESCRIPTION_CHARS,
                                    ),
                                url = webUrl,
                            )
                        }
                    }
                }
            }
                .toString()
    }

    fun populateAbout(context: Context, outContent: AssistContent) {
        val repoUrl = context.getString(R.string.source_code_link)
        val repoUri = repoUrl.toUri()
        outContent.webUri = repoUri
        outContent.structuredData =
            buildJsonObject {
                put("@context", SCHEMA_ORG_CONTEXT)
                put("@type", "SoftwareApplication")
                put("name", context.getString(R.string.app_name))
                put("softwareVersion", BuildConfig.VERSION_NAME)
                put("url", repoUrl)
            }
                .toString()
    }

    private fun collectMatchedNames(resultState: SearchResultState): List<String> {
        val names = ArrayList<String>(MAX_LIST_ITEMS)
        appendNames(names, resultState.audioResults)
        appendNames(names, resultState.videoResults)
        appendNames(names, resultState.drmResults)
        return names
    }

    private fun appendNames(target: MutableList<String>, source: ObjectList<out SimpleInfo>) {
        var index = 0
        while (index < source.size && target.size < MAX_LIST_ITEMS) {
            target.add(source[index].displayName)
            index++
        }
    }

    private fun JsonArrayBuilder.addListItem(position: Int, name: String, url: String? = null) {
        add(
            buildJsonObject {
                put("@type", "ListItem")
                put("position", position)
                put("name", name)
                if (url != null) {
                    put("url", url)
                }
            }
        )
    }
}

private object AssistDataHelper {
    fun mapDestinationToAssistContext(
        destination: AppNavKey,
        currentInfoType: InfoType,
        searchViewModel: SearchViewModel,
        itemsViewModel: ItemsViewModel,
    ): AssistScreenContext =
        when (destination) {
            is AppNavKey.Details ->
                when (val item = destination.item) {
                    is CodecSimpleInfo ->
                        AssistScreenContext.CodecDetails(
                            codecId = item.codecId,
                            codecName = item.codecName,
                            isAudio = item.isAudio,
                            isEncoder = item.isEncoder,
                            isHardwareAccelerated = item.isHardwareAccelereated,
                        )
                    is DrmSimpleInfo ->
                        AssistScreenContext.DrmDetails(
                            drmName = item.drmName,
                            drmUuid = item.drmUuid,
                        )
                }
            AppNavKey.List ->
                AssistScreenContext.ItemList(
                    infoType = currentInfoType,
                    items = itemsForInfoType(itemsViewModel, currentInfoType),
                )
            AppNavKey.Search ->
                AssistScreenContext.Search(
                    query = searchViewModel.queryState.text.toString(),
                    resultState = searchViewModel.searchResultState.value,
                )
            AppNavKey.DeviceInfo -> AssistScreenContext.DeviceInfo
            AppNavKey.DeviceIssues -> AssistScreenContext.DeviceIssues
            AppNavKey.About -> AssistScreenContext.About
            AppNavKey.Settings -> AssistScreenContext.Settings
            is AppNavKey.Share,
            AppNavKey.KeyboardShortcuts -> AssistScreenContext.None
        }

    fun filterSafeDrmProperties(
        context: Context,
        properties: ObjectList<DetailsProperty>,
    ): List<DetailsProperty> {
        val excludedNames =
            setOf(
                context.getString(R.string.drm_property_device_id),
                context.getString(R.string.drm_property_provisioning_id),
                context.getString(R.string.drm_property_service_certificate),
                context.getString(R.string.drm_property_provisioning_service_certificate),
                context.getString(R.string.drm_property_oem_crypto_api_session_id),
                context.getString(R.string.drm_property_app_id),
                context.getString(R.string.drm_property_origin),
                context.getString(R.string.drm_property_metrics),
            )
        val vendorMetricsPrefix = context.getString(R.string.drm_property_metrics_vendor, "")
        val safe = ArrayList<DetailsProperty>(properties.size)
        properties.forEach { property ->
            val isVendorMetrics =
                vendorMetricsPrefix.isNotEmpty() && property.name.startsWith(vendorMetricsPrefix)
            if (property.name !in excludedNames && !isVendorMetrics) {
                safe.add(property)
            }
        }
        return safe
    }

    fun buildDeviceSummary(context: Context): String =
        context.getString(
            R.string.export_device_summary,
            Build.MANUFACTURER,
            Build.MODEL,
            Build.VERSION.RELEASE,
            Build.VERSION.SDK_INT.toString(),
        )

    fun buildCodecDescription(
        context: Context,
        codec: AssistScreenContext.CodecDetails,
        deviceSummary: String,
    ): String {
        val traits = buildList {
            codec.isHardwareAccelerated?.let {
                add(
                    context.getString(
                        if (it) R.string.hardware_acceleration else R.string.software_only
                    )
                )
            }
            codec.isAudio?.let {
                add(context.getString(if (it) R.string.category_audio else R.string.category_video))
            }
            codec.isEncoder?.let {
                add(context.getString(if (it) R.string.encoder else R.string.decoder))
            }
        }
        val prefix = if (traits.isNotEmpty()) "${traits.joinToString(", ")} " else ""
        return "$prefix(${codec.codecId}) — $deviceSummary"
    }

    fun buildDetailsStructuredData(
        name: String,
        identifier: String,
        description: String,
        properties: ObjectList<DetailsProperty>?,
    ): String = buildDetailsStructuredData(name, identifier, description, properties?.asList())

    fun buildDetailsStructuredData(
        name: String,
        identifier: String,
        description: String,
        properties: List<DetailsProperty>?,
    ): String = buildJsonObject {
        put("@context", SCHEMA_ORG_CONTEXT)
        put("@type", "TechArticle")
        put("name", name)
        put("identifier", identifier)
        put("description", description)
        if (!properties.isNullOrEmpty()) {
            putJsonArray("additionalProperty") {
                val limit = minOf(properties.size, MAX_ASSIST_PROPERTIES)
                for (index in 0 until limit) {
                    val property = properties[index]
                    add(
                        buildJsonObject {
                            put("@type", "PropertyValue")
                            put("name", property.name)
                            put(
                                "value",
                                truncateText(
                                    property.value.replace('\n', ' '),
                                    MAX_PROPERTY_VALUE_LENGTH,
                                ),
                            )
                        }
                    )
                }
            }
        }
    }
        .toString()

    fun buildDetailsClipText(
        headerLines: List<String>,
        properties: ObjectList<DetailsProperty>?,
    ): String = buildDetailsClipText(headerLines, properties?.asList())

    fun buildDetailsClipText(
        headerLines: List<String>,
        properties: List<DetailsProperty>?,
    ): String {
        val lines = ArrayList<String>(headerLines.size + (properties?.size ?: 0))
        lines.addAll(headerLines)
        properties?.forEach { property ->
            lines.add(
                "${property.name}: ${truncateText(property.value, MAX_PROPERTY_VALUE_LENGTH)}"
            )
        }
        return buildClipText(lines)
    }

    fun buildClipText(lines: List<String>): String = buildString {
        for (line in lines) {
            val separatorLength = if (isEmpty()) 0 else 1
            if (length + separatorLength + line.length > MAX_CLIP_DATA_CHARS) {
                val remaining = MAX_CLIP_DATA_CHARS - length - separatorLength
                if (remaining > 1) {
                    if (separatorLength > 0) append('\n')
                    append(line.take(remaining - 1))
                    append('…')
                }
                break
            }
            if (separatorLength > 0) append('\n')
            append(line)
        }
    }

    fun truncateText(value: String, maxLength: Int): String {
        val trimmed = value.trim()
        return if (trimmed.length > maxLength) {
            "${trimmed.take(maxLength - 1)}…"
        } else {
            trimmed
        }
    }
}
