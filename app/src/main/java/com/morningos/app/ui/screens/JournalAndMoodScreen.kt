package com.morningos.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.morningos.app.data.local.JournalAlign
import com.morningos.app.data.local.JournalBlock
import com.morningos.app.data.local.JournalBlockType
import com.morningos.app.data.local.JournalDocument
import com.morningos.app.data.local.JournalEntryEntity
import com.morningos.app.data.local.JournalPhotoStorage
import com.morningos.app.data.local.MoodLevel
import com.morningos.app.data.local.SpanStyleType
import com.morningos.app.ui.MorningOSUiState
import com.morningos.app.ui.components.BindAmbientScroll
import com.morningos.app.ui.components.ConnectedSegmentedControl
import com.morningos.app.ui.components.EditorialCard
import com.morningos.app.ui.components.HairlineDivider
import com.morningos.app.ui.components.MoodTrendChart
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.MorphingActionButton
import com.morningos.app.ui.components.SectionHeader
import com.morningos.app.ui.components.StatusPill
import com.morningos.app.ui.theme.JetBrainsMono
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.PopButterYellow
import com.morningos.app.ui.theme.PopCoralPink
import com.morningos.app.ui.theme.PopMint
import com.morningos.app.ui.theme.PopPeriwinkle
import com.morningos.app.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

private fun journalWordCount(entry: JournalEntryEntity): Int =
    JournalDocument.wordCount(entry.title, entry.content, entry.gratitude, entry.reflection)

private fun entryCountLabel(count: Int): String = when (count) {
    1 -> "1 entry"
    else -> "$count entries"
}

private fun relativeDraftTime(updatedAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val diffSec = ((nowMs - updatedAtMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3_600L -> "${diffSec / 60L}m ago"
        diffSec < 86_400L -> "${diffSec / 3_600L}h ago"
        diffSec < 172_800L -> "Yesterday"
        else -> Instant.ofEpochMilli(updatedAtMs)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM"))
    }
}

private data class JournalEditorSnapshot(
    val epochDay: Long,
    val title: String,
    val blocks: List<JournalBlock>,
    val gratitude: String,
    val reflection: String,
    val isVoice: Boolean
)

/**
 * Separate temporary edit-draft storage for already-published journal entries so pressing Back
 * never overwrites or turns a published Room entry into isDraft = true.
 */
private data class PublishedEditDraft(
    val epochDay: Long,
    val title: String,
    val content: String,
    val gratitude: String,
    val reflection: String,
    val isVoice: Boolean,
    val updatedAt: Long
)

private object PublishedEditDraftStore {
    private const val PREFS = "morningos_journal_edit_drafts"

    fun load(context: Context, entryId: String): PublishedEditDraft? {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(entryId, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            PublishedEditDraft(
                epochDay = o.getLong("epochDay"),
                title = o.optString("title", ""),
                content = o.optString("content", ""),
                gratitude = o.optString("gratitude", ""),
                reflection = o.optString("reflection", ""),
                isVoice = o.optBoolean("isVoice", false),
                updatedAt = o.optLong("updatedAt", 0L)
            )
        }.getOrNull()
    }

    fun save(context: Context, entryId: String, draft: PublishedEditDraft) {
        val json = JSONObject().apply {
            put("epochDay", draft.epochDay)
            put("title", draft.title)
            put("content", draft.content)
            put("gratitude", draft.gratitude)
            put("reflection", draft.reflection)
            put("isVoice", draft.isVoice)
            put("updatedAt", draft.updatedAt)
        }.toString()
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(entryId, json)
            .apply()
    }

    fun clear(context: Context, entryId: String) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(entryId)
            .apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun JournalAndMoodScreen(
    state: MorningOSUiState,
    prefillContent: String? = null,
    onConsumePrefill: () -> Unit = {},
    onSaveJournal: (existingId: String?, epochDay: Long, title: String, content: String, gratitude: String, reflection: String, isVoice: Boolean) -> Unit,
    onSaveJournalDraft: (draftId: String, epochDay: Long, title: String, content: String, gratitude: String, reflection: String, isVoice: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteJournal: (JournalEntryEntity) -> Unit,
    onDeleteJournalDraftById: (String) -> Unit = {},
    onDraftSavedNotice: (draftId: String) -> Unit = {},
    onSaveMood: (mood: Int, energy: Int, stress: Int, note: String, epochDay: Long) -> Unit,
    onOpenAiPrivacySettings: () -> Unit = {},
    onFullScreenModeChanged: (Boolean) -> Unit = {}
) {
    val view = LocalView.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Journal, 1 = Mood
    var readingEntryId by remember { mutableStateOf<String?>(null) }
    var isEditingFullScreen by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var draftPrefillContent by remember { mutableStateOf<String?>(null) }
    var returnToReaderAfterEdit by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(prefillContent) {
        if (!prefillContent.isNullOrBlank()) {
            activeTab = 0
            readingEntryId = null
            editingEntry = null
            draftPrefillContent = prefillContent
            returnToReaderAfterEdit = false
            isEditingFullScreen = true
            onConsumePrefill()
        }
    }

    val sortedEntries = remember(state.journalEntries) {
        state.journalEntries
            .filter { !it.isDraft }
            .sortedWith(compareByDescending<JournalEntryEntity> { it.epochDay }.thenByDescending { it.updatedAt })
    }
    val sortedDrafts = remember(state.journalDrafts) {
        state.journalDrafts.sortedByDescending { it.updatedAt }
    }
    val currentReadIndex = remember(readingEntryId, sortedEntries) {
        if (readingEntryId == null) -1 else sortedEntries.indexOfFirst { it.id == readingEntryId }
    }
    val readingEntry = if (currentReadIndex in sortedEntries.indices) sortedEntries[currentReadIndex] else null

    val isFullScreen = isEditingFullScreen || readingEntry != null
    LaunchedEffect(isFullScreen) {
        onFullScreenModeChanged(isFullScreen)
    }

    BackHandler(enabled = !isEditingFullScreen && readingEntry != null) {
        readingEntryId = null
    }

    if (isEditingFullScreen) {
        JournalEditorScreen(
            existing = editingEntry,
            initialContent = draftPrefillContent,
            todayEpochDay = state.todayEpochDay,
            onAutoSaveDraft = onSaveJournalDraft,
            onDiscardDraft = { id ->
                onDeleteJournalDraftById(id)
                isEditingFullScreen = false
                draftPrefillContent = null
                editingEntry = null
                returnToReaderAfterEdit = false
            },
            onDeletePublished = { entry ->
                onDeleteJournal(entry)
                isEditingFullScreen = false
                draftPrefillContent = null
                readingEntryId = null
                editingEntry = null
                returnToReaderAfterEdit = false
            },
            onExitSavedDraft = { draftId, showNotice ->
                isEditingFullScreen = false
                draftPrefillContent = null
                if (!returnToReaderAfterEdit) editingEntry = null
                returnToReaderAfterEdit = false
                if (showNotice && draftId != null) {
                    onDraftSavedNotice(draftId)
                }
            },
            onSave = { id, day, t, c, g, r, voice ->
                onSaveJournal(id, day, t, c, g, r, voice)
                isEditingFullScreen = false
                draftPrefillContent = null
                if (returnToReaderAfterEdit && id != null) {
                    readingEntryId = id
                }
                editingEntry = null
                returnToReaderAfterEdit = false
            }
        )
        return
    }

    if (readingEntry != null) {
        JournalReaderScreen(
            entry = readingEntry,
            hasPrevious = currentReadIndex < sortedEntries.lastIndex,
            hasNext = currentReadIndex > 0,
            onBack = { readingEntryId = null },
            onEdit = {
                editingEntry = readingEntry
                returnToReaderAfterEdit = true
                isEditingFullScreen = true
            },
            onDelete = {
                val id = readingEntry.id
                onDeleteJournal(readingEntry)
                if (readingEntryId == id) readingEntryId = null
            },
            onToggleChecklist = { blockId ->
                val blocks = JournalDocument.decode(readingEntry.content).map { b ->
                    if (b.id == blockId) b.copy(checked = !b.checked) else b
                }
                onSaveJournal(
                    readingEntry.id,
                    readingEntry.epochDay,
                    readingEntry.title,
                    JournalDocument.encode(blocks),
                    readingEntry.gratitude,
                    readingEntry.reflection,
                    readingEntry.isVoiceEntry
                )
            },
            onPrevious = {
                if (currentReadIndex < sortedEntries.lastIndex) {
                    readingEntryId = sortedEntries[currentReadIndex + 1].id
                }
            },
            onNext = {
                if (currentReadIndex > 0) {
                    readingEntryId = sortedEntries[currentReadIndex - 1].id
                }
            },
            onOpenAiPrivacy = {
                readingEntryId = null
                onOpenAiPrivacySettings()
            }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        val isPop = MorningTheme.isPop
        val isCyber = MorningTheme.isCyber
        val sidePad = if (isPop || isCyber) 16.dp else 20.dp

        Column(modifier = Modifier.padding(start = sidePad, end = sidePad, top = 12.dp, bottom = 0.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (activeTab == 0) "Journal" else "Mood & Energy",
                    style = if (isCyber) MaterialTheme.typography.headlineLarge
                    else MaterialTheme.typography.headlineLarge.copy(fontFamily = MorningTheme.displayFont),
                    color = MorningTheme.colors.textPrimary
                )
                if (activeTab == 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (sortedEntries.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    MorningHaptics.tick(view)
                                    if (searchOpen) {
                                        searchOpen = false
                                        searchQuery = ""
                                    } else {
                                        searchOpen = true
                                    }
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = if (searchOpen) Icons.Outlined.Close else Icons.Outlined.Search,
                                    contentDescription = if (searchOpen) "Close search" else "Search entries",
                                    tint = if (searchOpen) MorningTheme.colors.textPrimary else MorningTheme.colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        val writeShape = when {
                            isCyber -> CutCornerShape(6.dp)
                            else -> RoundedCornerShape(999.dp)
                        }
                        val writeBg = when {
                            isPop -> PopButterYellow
                            isCyber -> MorningTheme.colors.surface
                            else -> Color.Transparent
                        }
                        val writeBorder = when {
                            isPop -> BorderStroke(1.5.dp, OnAccentCharcoal)
                            isCyber -> BorderStroke(1.dp, MorningTheme.colors.accent.copy(alpha = 0.55f))
                            else -> BorderStroke(1.dp, MorningTheme.colors.border.copy(alpha = 0.85f))
                        }
                        val writeInk = when {
                            isPop -> OnAccentCharcoal
                            isCyber -> MorningTheme.colors.accent
                            else -> MorningTheme.colors.textPrimary
                        }
                        Surface(
                            onClick = {
                                MorningHaptics.tick(view)
                                editingEntry = null
                                draftPrefillContent = null
                                returnToReaderAfterEdit = false
                                isEditingFullScreen = true
                            },
                            shape = writeShape,
                            color = writeBg,
                            border = writeBorder,
                            modifier = Modifier.height(34.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 13.dp)
                            ) {
                                Text(
                                    text = "+ Write",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isPop) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = writeInk,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                } else {
                    StatusPill(
                        text = if (state.preferences.aiShareJournal) "AI Opt-in" else "Private",
                        backgroundColor = if (state.preferences.aiShareJournal) MorningTheme.colors.amberSoft else MorningTheme.colors.oliveSoft,
                        contentColor = if (state.preferences.aiShareJournal) MorningTheme.colors.amber else MorningTheme.colors.olive
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Quiet underline tab switcher (replaces bulky pill capsule)
            val tabUnderlineColor = if (isPop) PopPeriwinkle else MorningTheme.colors.accent
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    listOf("Entries", "Mood").forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Column(
                            modifier = Modifier
                                .clickable {
                                    MorningHaptics.tick(view)
                                    activeTab = idx
                                    if (idx != 0) {
                                        searchOpen = false
                                        searchQuery = ""
                                    }
                                }
                                .padding(top = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    fontFamily = if (isCyber) JetBrainsMono else MaterialTheme.typography.titleSmall.fontFamily
                                ),
                                color = if (selected) MorningTheme.colors.textPrimary else MorningTheme.colors.textMuted,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 44.dp else 0.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(if (selected) tabUnderlineColor else Color.Transparent)
                            )
                        }
                    }
                }
                HairlineDivider()
            }

            AnimatedVisibility(
                visible = activeTab == 0 && searchOpen && sortedEntries.isNotEmpty(),
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(170)) + fadeOut(tween(120))
            ) {
                val searchFocus = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    searchFocus.requestFocus()
                }
                val searchShape = if (isCyber) CutCornerShape(6.dp) else RoundedCornerShape(12.dp)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search entries...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MorningTheme.colors.textMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MorningTheme.colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = MorningTheme.colors.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = searchShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp)
                        .focusRequester(searchFocus)
                )
            }
        }

        if (activeTab == 0) {
            JournalFeedContent(
                entries = sortedEntries,
                drafts = sortedDrafts,
                moodEntries = state.moodEntries,
                todayEpochDay = state.todayEpochDay,
                search = searchQuery,
                onClearSearch = { searchQuery = "" },
                onOpenEntry = { entry ->
                    MorningHaptics.tick(view)
                    readingEntryId = entry.id
                },
                onOpenDraft = { draft ->
                    MorningHaptics.tick(view)
                    editingEntry = draft
                    draftPrefillContent = null
                    returnToReaderAfterEdit = false
                    isEditingFullScreen = true
                },
                onDeleteDraft = { draft ->
                    MorningHaptics.tick(view)
                    onDeleteJournalDraftById(draft.id)
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            MoodTabContent(
                state = state,
                onSaveMood = onSaveMood,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun JournalFeedContent(
    entries: List<JournalEntryEntity>,
    drafts: List<JournalEntryEntity>,
    moodEntries: List<com.morningos.app.data.local.MoodEntryEntity>,
    todayEpochDay: Long,
    search: String,
    onClearSearch: () -> Unit,
    onOpenEntry: (JournalEntryEntity) -> Unit,
    onOpenDraft: (JournalEntryEntity) -> Unit,
    onDeleteDraft: (JournalEntryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var draftsExpanded by remember(drafts.size > 3) { mutableStateOf(drafts.size <= 3) }
    var pendingDeleteDraft by remember { mutableStateOf<JournalEntryEntity?>(null) }

    val filtered = remember(entries, search) {
        entries.filter { e ->
            search.isBlank() ||
                e.title.contains(search, true) ||
                JournalDocument.plainText(e.content).contains(search, true) ||
                e.gratitude.contains(search, true) ||
                e.reflection.contains(search, true)
        }
    }
    val moodByDay = remember(moodEntries) {
        moodEntries.groupBy { it.epochDay }.mapValues { (_, list) -> list.maxByOrNull { it.timestamp }?.moodLevel }
    }

    val listState = rememberLazyListState()
    BindAmbientScroll(listState)
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 6 }
    }
    val scrimAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(180),
        label = "journalTopScrim"
    )

    if (entries.isEmpty() && drafts.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(bottom = 140.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (MorningTheme.isPop) com.morningos.app.ui.theme.PopPeriwinkle else MorningTheme.colors.accentSoft,
                    border = if (MorningTheme.isPop) BorderStroke(1.5.dp, Color(0xFF141311)) else null
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = if (MorningTheme.isPop) OnAccentCharcoal else MorningTheme.colors.accent,
                        modifier = Modifier.padding(12.dp).size(22.dp)
                    )
                }
                Text(
                    "Your notebook is quiet.",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MorningTheme.displayFont),
                    color = MorningTheme.colors.textPrimary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Text(
                    "Entries stay private on your device. Capture a quick thought whenever you're ready.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MorningTheme.colors.textSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        return
    }

    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val currentYear = remember(todayEpochDay) { LocalDate.ofEpochDay(todayEpochDay).year }
    val shortDateFmt = remember { DateTimeFormatter.ofPattern("d MMM · EEE") }
    val yearDateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy") }
    val sidePad = if (isPop || isCyber) 16.dp else 20.dp

    Box(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = sidePad,
                end = sidePad,
                top = if (isPop || isCyber) 12.dp else 6.dp,
                bottom = 124.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (isPop || isCyber) 10.dp else 0.dp)
        ) {
            if (drafts.isNotEmpty() && search.isBlank()) {
                item(key = "drafts_header") {
                    val canCollapse = drafts.size > 3
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .then(if (canCollapse) Modifier.clickable { draftsExpanded = !draftsExpanded } else Modifier)
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isCyber) "// DRAFTS · ${drafts.size}" else "DRAFTS · ${drafts.size}",
                            style = if (isCyber) {
                                MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono).tabular()
                            } else {
                                MaterialTheme.typography.labelSmall.tabular()
                            },
                            color = if (isPop) PopButterYellow else MorningTheme.colors.accent
                        )
                        if (canCollapse) {
                            Icon(
                                imageVector = if (draftsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (draftsExpanded) "Collapse drafts" else "Expand drafts",
                                tint = MorningTheme.colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (draftsExpanded) {
                    item(key = "drafts_list") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = if (isPop || isCyber) 4.dp else 12.dp)
                        ) {
                            drafts.forEach { draft ->
                                DraftCard(
                                    draft = draft,
                                    onOpen = { onOpenDraft(draft) },
                                    onDelete = { pendingDeleteDraft = draft }
                                )
                            }
                        }
                    }
                }
            }

            if (entries.isNotEmpty()) {
                if (filtered.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "No matching entries.",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MorningTheme.displayFont),
                                color = MorningTheme.colors.textPrimary
                            )
                            TextButton(onClick = onClearSearch, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Clear search", color = MorningTheme.colors.accent, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                } else {
                    items(filtered.size, key = { filtered[it].id }) { idx ->
                        val entry = filtered[idx]
                        val entryDate = remember(entry.epochDay) { LocalDate.ofEpochDay(entry.epochDay) }
                        val dateTxt = remember(entry.epochDay, todayEpochDay) {
                            when {
                                entry.epochDay == todayEpochDay -> "Today"
                                entry.epochDay == todayEpochDay - 1L -> "Yesterday"
                                entryDate.year == currentYear -> entryDate.format(shortDateFmt)
                                else -> entryDate.format(yearDateFmt)
                            }
                        }
                        val moodLabel = moodByDay[entry.epochDay]?.let { MoodLevel.fromValue(it).label }
                        val metaLine = if (moodLabel != null) "$dateTxt · $moodLabel" else dateTxt
                        val cleanPreview = remember(entry.content, entry.gratitude, entry.reflection) {
                            JournalDocument.previewText(entry.content, entry.gratitude, entry.reflection)
                        }

                        when {
                            isPop -> {
                                val popPalette = listOf(PopPeriwinkle, PopButterYellow, PopMint, PopCoralPink)
                                val rowTint = popPalette[idx % popPalette.size]
                                EditorialCard(
                                    containerColor = MorningTheme.colors.surface,
                                    popLipTint = rowTint,
                                    contentPadding = 16.dp
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenEntry(entry) },
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = metaLine,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = rowTint
                                        )
                                        Text(
                                            text = entry.title.ifBlank { "Untitled entry" },
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = MorningTheme.displayFont,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MorningTheme.colors.textPrimary
                                        )
                                        if (cleanPreview.isNotBlank()) {
                                            Text(
                                                text = cleanPreview,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MorningTheme.colors.textSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            isCyber -> {
                                val rowShape = CutCornerShape(6.dp)
                                Surface(
                                    onClick = { onOpenEntry(entry) },
                                    shape = rowShape,
                                    color = MorningTheme.colors.surface.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, MorningTheme.colors.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = metaLine.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            color = MorningTheme.colors.accent
                                        )
                                        Text(
                                            text = entry.title.ifBlank { "Untitled entry" },
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Medium),
                                            color = MorningTheme.colors.textPrimary
                                        )
                                        if (cleanPreview.isNotBlank()) {
                                            Text(
                                                text = cleanPreview,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                                color = MorningTheme.colors.textSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                // Open, borderless Editorial notebook index directly on the canvas
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (idx > 0) HairlineDivider()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenEntry(entry) }
                                            .padding(vertical = 18.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = metaLine,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MorningTheme.colors.textMuted
                                        )
                                        Text(
                                            text = entry.title.ifBlank { "Untitled entry" },
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFamily = MorningTheme.displayFont,
                                                fontWeight = FontWeight.Normal
                                            ),
                                            color = MorningTheme.colors.textPrimary
                                        )
                                        if (cleanPreview.isNotBlank()) {
                                            Spacer(Modifier.height(1.dp))
                                            Text(
                                                text = cleanPreview,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MorningTheme.colors.textSecondary.copy(alpha = 0.85f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val canvas = MorningTheme.colors.background
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(22.dp)
                .graphicsLayer { alpha = scrimAlpha }
                .background(
                    Brush.verticalGradient(
                        0.0f to canvas,
                        0.6f to canvas.copy(alpha = 0.65f),
                        1.0f to Color.Transparent
                    )
                )
        )
    }

    pendingDeleteDraft?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDraft = null },
            title = { Text("Discard this draft?") },
            text = { Text("This removes your unfinished draft permanently.") },
            confirmButton = {
                TextButton(onClick = {
                    val d = target
                    pendingDeleteDraft = null
                    onDeleteDraft(d)
                }) {
                    Text("Discard", color = MorningTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDraft = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DraftCard(
    draft: JournalEntryEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val preview = remember(draft.content, draft.gratitude, draft.reflection) {
        JournalDocument.previewText(draft.content, draft.gratitude, draft.reflection)
    }
    val timeLabel = remember(draft.updatedAt) { relativeDraftTime(draft.updatedAt) }

    EditorialCard(
        onClick = onOpen,
        contentPadding = 14.dp,
        popLipTint = if (isPop) PopButterYellow else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val badgeBg = when {
                        isPop -> PopButterYellow
                        isCyber -> Color.Transparent
                        else -> MorningTheme.colors.accentSoft
                    }
                    val badgeFg = when {
                        isPop -> OnAccentCharcoal
                        else -> MorningTheme.colors.accent
                    }
                    val badgeText = if (isCyber) "[DRAFT]" else "DRAFT"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(if (isCyber) 4.dp else 6.dp))
                            .background(badgeBg)
                            .padding(horizontal = if (isCyber) 0.dp else 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = if (isCyber) {
                                MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold)
                            } else {
                                MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                            },
                            color = badgeFg
                        )
                    }
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MorningTheme.colors.textMuted
                    )
                }
                Text(
                    text = draft.title.ifBlank { "Untitled draft" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MorningTheme.displayFont,
                        fontStyle = if (draft.title.isBlank()) FontStyle.Italic else FontStyle.Normal
                    ),
                    color = if (draft.title.isBlank()) MorningTheme.colors.textSecondary else MorningTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (preview.isNotBlank()) {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MorningTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Discard draft",
                    tint = MorningTheme.colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun JournalReaderScreen(
    entry: JournalEntryEntity,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleChecklist: (String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenAiPrivacy: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val dateEyebrow = remember(entry.epochDay) {
        LocalDate.ofEpochDay(entry.epochDay)
            .format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy"))
            .uppercase()
    }
    val blocks = remember(entry.content) { JournalDocument.decode(entry.content) }
    val wc = remember(entry) { journalWordCount(entry) }

    fun sharePlainText() {
        val text = buildString {
            appendLine(dateEyebrow)
            if (entry.title.isNotBlank()) appendLine(entry.title)
            appendLine()
            val plain = JournalDocument.plainText(entry.content)
            if (plain.isNotBlank()) appendLine(plain)
            if (entry.gratitude.isNotBlank()) {
                appendLine()
                appendLine("GRATITUDE")
                appendLine(entry.gratitude)
            }
            if (entry.reflection.isNotBlank()) {
                appendLine()
                appendLine("DAILY REFLECTION")
                appendLine(entry.reflection)
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, entry.title.ifBlank { dateEyebrow })
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share journal entry")) }
    }

    val toolbarScrollBehavior = FloatingToolbarDefaults.exitAlwaysScrollBehavior(
        exitDirection = androidx.compose.material3.FloatingToolbarExitDirection.Bottom
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MorningTheme.colors.background)
            .nestedScroll(toolbarScrollBehavior)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to journal", tint = MorningTheme.colors.textPrimary)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onPrevious, enabled = hasPrevious, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Outlined.ChevronLeft,
                        contentDescription = "Older entry",
                        tint = if (hasPrevious) MorningTheme.colors.textPrimary else MorningTheme.colors.textMuted.copy(alpha = 0.35f)
                    )
                }
                IconButton(onClick = onNext, enabled = hasNext, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = "Newer entry",
                        tint = if (hasNext) MorningTheme.colors.textPrimary else MorningTheme.colors.textMuted.copy(alpha = 0.35f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    dateEyebrow,
                    style = MaterialTheme.typography.labelMedium,
                    color = MorningTheme.colors.accent
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = entry.title.ifBlank { "Untitled entry" },
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = MorningTheme.displayFont,
                        fontSize = 30.sp,
                        lineHeight = 36.sp
                    ),
                    color = MorningTheme.colors.textPrimary
                )
                Spacer(Modifier.height(20.dp))

                JournalRichReader(
                    blocks = blocks,
                    onToggleChecklist = { id ->
                        MorningHaptics.tick(view)
                        onToggleChecklist(id)
                    }
                )

                if (entry.gratitude.isNotBlank()) {
                    Spacer(Modifier.height(24.dp))
                    HairlineDivider()
                    Spacer(Modifier.height(18.dp))
                    Text("GRATITUDE", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.olive)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        entry.gratitude,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 26.sp, fontStyle = FontStyle.Italic),
                        color = MorningTheme.colors.textPrimary
                    )
                }

                if (entry.reflection.isNotBlank()) {
                    Spacer(Modifier.height(24.dp))
                    HairlineDivider()
                    Spacer(Modifier.height(18.dp))
                    Text("DAILY REFLECTION", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        entry.reflection,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 26.sp),
                        color = MorningTheme.colors.textPrimary
                    )
                }

                Spacer(Modifier.height(28.dp))
                HairlineDivider()
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(12.dp), tint = MorningTheme.colors.textMuted)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Stored locally · Private · $wc word${if (wc == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MorningTheme.colors.textMuted
                    )
                }
                Spacer(Modifier.height(104.dp))
            }
        }

        HorizontalFloatingToolbar(
            expanded = true,
            scrollBehavior = toolbarScrollBehavior,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
            colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(
                toolbarContainerColor = MorningTheme.colors.elevated,
                toolbarContentColor = MorningTheme.colors.textPrimary
            )
        ) {
            IconButton(onClick = { MorningHaptics.tick(view); onEdit() }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit entry", tint = MorningTheme.colors.accent)
            }
            IconButton(onClick = { MorningHaptics.tick(view); sharePlainText() }) {
                Icon(Icons.Outlined.Share, contentDescription = "Share entry")
            }
            IconButton(onClick = { MorningHaptics.tick(view); onOpenAiPrivacy() }) {
                Icon(Icons.Outlined.Lock, contentDescription = "AI Privacy settings")
            }
            IconButton(onClick = { MorningHaptics.tick(view); showDeleteConfirm = true }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete entry", tint = MorningTheme.colors.danger)
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this entry?") },
            text = { Text("This permanently removes this journal entry from your device.") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDelete() }) {
                    Text("Delete", color = MorningTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun JournalEditorScreen(
    existing: JournalEntryEntity?,
    initialContent: String? = null,
    todayEpochDay: Long,
    onAutoSaveDraft: (draftId: String, epochDay: Long, title: String, content: String, gratitude: String, reflection: String, isVoice: Boolean) -> Unit,
    onDiscardDraft: (draftId: String) -> Unit,
    onDeletePublished: (JournalEntryEntity) -> Unit,
    onExitSavedDraft: (draftId: String?, showNotice: Boolean) -> Unit,
    onSave: (String?, Long, String, String, String, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val uiScope = rememberCoroutineScope()

    val isPublishedEdit = existing != null && !existing.isDraft
    val isEditingDraft = existing != null && existing.isDraft
    val sessionDraftId = remember(existing?.id) { existing?.id ?: UUID.randomUUID().toString() }

    val restoredPublishedEdit = remember(existing?.id, isPublishedEdit) {
        if (isPublishedEdit && existing != null) PublishedEditDraftStore.load(context, existing.id) else null
    }
    var showRestoredBanner by remember(existing?.id) { mutableStateOf(restoredPublishedEdit != null) }

    val initialRawContent = restoredPublishedEdit?.content ?: existing?.content ?: initialContent.orEmpty()
    var selectedDay by remember(existing?.id) {
        mutableLongStateOf(restoredPublishedEdit?.epochDay ?: existing?.epochDay ?: todayEpochDay)
    }
    var title by remember(existing?.id) {
        mutableStateOf(restoredPublishedEdit?.title ?: existing?.title ?: "")
    }
    var blocks by remember(existing?.id, initialContent) {
        mutableStateOf(JournalDocument.decode(initialRawContent))
    }
    var gratitude by remember(existing?.id) {
        mutableStateOf(restoredPublishedEdit?.gratitude ?: existing?.gratitude ?: "")
    }
    var reflection by remember(existing?.id) {
        mutableStateOf(restoredPublishedEdit?.reflection ?: existing?.reflection ?: "")
    }
    var isVoice by remember(existing?.id) {
        mutableStateOf(restoredPublishedEdit?.isVoice ?: existing?.isVoiceEntry ?: false)
    }

    // Live TextFieldValues & FocusRequesters per block id for real-time annotated rendering
    val tfvMap = remember { mutableStateMapOf<String, TextFieldValue>() }
    val focusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val bringRequesters = remember { mutableMapOf<String, BringIntoViewRequester>() }
    val layoutMap = remember { mutableMapOf<String, TextLayoutResult?>() }

    var activeBlockId by remember { mutableStateOf(blocks.firstOrNull { it.type != JournalBlockType.DIVIDER && it.type != JournalBlockType.PHOTO }?.id ?: "") }
    var focusedLowerField by remember { mutableIntStateOf(0) } // 0=none/block, 2=gratitude, 3=reflection
    var pendingFocusBlockId by remember { mutableStateOf<String?>(null) }

    var formatDrawerOpen by remember { mutableStateOf(false) }
    var showTopOverflow by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showDeletePublishedConfirm by remember { mutableStateOf(false) }
    var speechHint by remember { mutableStateOf<String?>(null) }
    var voiceListening by remember { mutableStateOf(false) }
    var recentCmds by remember { mutableStateOf(JournalRecentCommands.load(context)) }
    var dismissSlashBlockId by remember { mutableStateOf<String?>(null) }
    var publishedAlready by remember { mutableStateOf(false) }
    var discardedAlready by remember { mutableStateOf(false) }

    // Smart floating toolbar tucking state (never jitters on single taps)
    var toolbarTucked by remember { mutableStateOf(false) }
    var manualExpandHold by remember { mutableStateOf(false) }
    var typingBurstStartMs by remember { mutableLongStateOf(0L) }
    var lastKeystrokeMs by remember { mutableLongStateOf(0L) }
    var keystrokesInBurst by remember { mutableIntStateOf(0) }
    val onKeystroke: () -> Unit = {
        val now = System.currentTimeMillis()
        if (lastKeystrokeMs == 0L || now - lastKeystrokeMs > 1800L) {
            typingBurstStartMs = now
            keystrokesInBurst = 1
        } else {
            keystrokesInBurst++
        }
        lastKeystrokeMs = now
        manualExpandHold = false
    }

    // Track plain-field selection cleanly without changing persisted String schema
    var gratitudeTfv by remember(existing?.id) {
        mutableStateOf(TextFieldValue(gratitude, TextRange(gratitude.length)))
    }
    var reflectionTfv by remember(existing?.id) {
        mutableStateOf(TextFieldValue(reflection, TextRange(reflection.length)))
    }
    val clipboardManager = LocalClipboardManager.current

    // Undo / Redo history stacks
    val undoStack = remember { mutableStateListOf<JournalEditorSnapshot>() }
    val redoStack = remember { mutableStateListOf<JournalEditorSnapshot>() }
    var lastRecordedSnapshot by remember {
        mutableStateOf(JournalEditorSnapshot(selectedDay, title, blocks, gratitude, reflection, isVoice))
    }

    val isDark = MorningTheme.colors.isDark
    val accent = MorningTheme.colors.accent
    val defaultInk = MorningTheme.colors.textPrimary
    val mutedInk = MorningTheme.colors.textMuted

    fun syncBlockTfv(block: JournalBlock, selection: TextRange? = null): TextFieldValue {
        val annotated = JournalDocument.toAnnotatedString(block.text, block.spans, defaultInk, accent, mutedInk, isDark)
        val prev = tfvMap[block.id]
        val sel = (selection ?: prev?.selection ?: TextRange(block.text.length)).let {
            TextRange(it.start.coerceIn(0, block.text.length), it.end.coerceIn(0, block.text.length))
        }
        val next = TextFieldValue(annotatedString = annotated, selection = sel, composition = null)
        tfvMap[block.id] = next
        return next
    }

    fun currentSnapshot(): JournalEditorSnapshot =
        JournalEditorSnapshot(selectedDay, title, blocks, gratitude, reflection, isVoice)

    fun pushUndoNow() {
        val cur = currentSnapshot()
        if (cur != lastRecordedSnapshot) {
            undoStack.add(lastRecordedSnapshot)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
            lastRecordedSnapshot = cur
        }
    }

    fun applySnapshot(snap: JournalEditorSnapshot) {
        selectedDay = snap.epochDay
        title = snap.title
        blocks = snap.blocks
        gratitude = snap.gratitude
        reflection = snap.reflection
        gratitudeTfv = TextFieldValue(snap.gratitude, TextRange(snap.gratitude.length))
        reflectionTfv = TextFieldValue(snap.reflection, TextRange(snap.reflection.length))
        isVoice = snap.isVoice
        snap.blocks.forEach { b -> syncBlockTfv(b, TextRange(b.text.length)) }
        lastRecordedSnapshot = snap
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        MorningHaptics.tick(view)
        redoStack.add(currentSnapshot())
        val prev = undoStack.removeAt(undoStack.lastIndex)
        applySnapshot(prev)
    }

    fun performRedo() {
        if (redoStack.isEmpty()) return
        MorningHaptics.tick(view)
        undoStack.add(currentSnapshot())
        val next = redoStack.removeAt(redoStack.lastIndex)
        applySnapshot(next)
    }

    // Re-tint live annotated strings when theme/accent changes
    LaunchedEffect(defaultInk, accent, mutedInk, isDark) {
        blocks.forEach { b ->
            if (b.type != JournalBlockType.DIVIDER && b.type != JournalBlockType.PHOTO) {
                syncBlockTfv(b)
            }
        }
    }

    LaunchedEffect(pendingFocusBlockId) {
        val target = pendingFocusBlockId ?: return@LaunchedEffect
        delay(50L)
        runCatching { focusRequesters[target]?.requestFocus() }
        pendingFocusBlockId = null
    }

    val activeBlock = blocks.firstOrNull { it.id == activeBlockId }
        ?: blocks.firstOrNull { it.type != JournalBlockType.DIVIDER && it.type != JournalBlockType.PHOTO }
        ?: JournalBlock()
    val activeTfv = tfvMap[activeBlock.id] ?: TextFieldValue(activeBlock.text)
    val hasActiveSelection = focusedLowerField == 0 && activeTfv.selection.length > 0 &&
        activeBlock.type != JournalBlockType.DIVIDER && activeBlock.type != JournalBlockType.PHOTO
    val hasPlainSelection = (focusedLowerField == 2 && gratitudeTfv.selection.length > 0) ||
        (focusedLowerField == 3 && reflectionTfv.selection.length > 0)

    // Slash menu detection on leading "/" in the active block
    val slashQuery: String? = remember(activeBlock.id, activeBlock.text, activeTfv.selection, dismissSlashBlockId) {
        if (activeBlock.id == dismissSlashBlockId) null
        else if (activeBlock.type == JournalBlockType.DIVIDER || activeBlock.type == JournalBlockType.PHOTO) null
        else {
            val t = activeBlock.text
            if (t.startsWith("/") && !t.contains(" ") && !t.contains("\n") && t.length <= 16) {
                t.removePrefix("/")
            } else null
        }
    }

    fun updateActiveBlock(transform: (JournalBlock) -> JournalBlock, selectionAfter: TextRange? = null) {
        val idx = blocks.indexOfFirst { it.id == activeBlock.id }
        if (idx < 0) return
        pushUndoNow()
        val updated = transform(blocks[idx])
        blocks = blocks.toMutableList().also { it[idx] = updated }
        syncBlockTfv(updated, selectionAfter)
        lastRecordedSnapshot = currentSnapshot()
    }

    fun toggleInlineStyle(type: SpanStyleType, colorKey: String = "") {
        val sel = activeTfv.selection
        val start = if (sel.length > 0) sel.min else 0
        val end = if (sel.length > 0) sel.max else activeBlock.text.length
        if (end <= start) return
        updateActiveBlock(
            transform = { b -> b.copy(spans = JournalDocument.toggleSpan(b.spans, start, end, type, colorKey)) },
            selectionAfter = sel
        )
    }

    fun insertBlockBelowActive(newBlock: JournalBlock, focusNew: Boolean = true) {
        pushUndoNow()
        val idx = blocks.indexOfFirst { it.id == activeBlock.id }
        val insertAt = if (idx >= 0) idx + 1 else blocks.size
        val mutable = blocks.toMutableList()
        mutable.add(insertAt, newBlock)
        // Ensure there's always a writable block after Divider/Photo at the end
        if ((newBlock.type == JournalBlockType.DIVIDER || newBlock.type == JournalBlockType.PHOTO) &&
            insertAt == mutable.lastIndex
        ) {
            val trailing = JournalBlock(type = JournalBlockType.BODY)
            mutable.add(trailing)
            blocks = mutable
            if (focusNew) {
                activeBlockId = trailing.id
                pendingFocusBlockId = trailing.id
            }
        } else {
            blocks = mutable
            if (focusNew && newBlock.type != JournalBlockType.DIVIDER && newBlock.type != JournalBlockType.PHOTO) {
                activeBlockId = newBlock.id
                pendingFocusBlockId = newBlock.id
            }
        }
        lastRecordedSnapshot = currentSnapshot()
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uiScope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    JournalPhotoStorage.importFromUri(context, uri)
                }
                if (savedPath != null) {
                    insertBlockBelowActive(JournalBlock(type = JournalBlockType.PHOTO, photoPath = savedPath), focusNew = true)
                } else {
                    speechHint = "Could not load selected photo."
                }
            }
        }
    }

    fun runSlashCommand(cmd: JournalSlashCommand, fromSlashMenu: Boolean) {
        MorningHaptics.tick(view)
        recentCmds = JournalRecentCommands.record(context, cmd)
        val clearSlash: (JournalBlock) -> JournalBlock = { b ->
            if (fromSlashMenu && b.text.startsWith("/")) b.copy(text = "", spans = emptyList()) else b
        }
        when (cmd) {
            JournalSlashCommand.TITLE -> updateActiveBlock({ clearSlash(it).copy(type = JournalBlockType.TITLE) }, TextRange(0))
            JournalSlashCommand.SUBTITLE -> updateActiveBlock({ clearSlash(it).copy(type = JournalBlockType.SUBTITLE) }, TextRange(0))
            JournalSlashCommand.HEADING -> updateActiveBlock({ clearSlash(it).copy(type = JournalBlockType.HEADING) }, TextRange(0))
            JournalSlashCommand.BODY -> updateActiveBlock({ clearSlash(it).copy(type = JournalBlockType.BODY) }, TextRange(0))
            JournalSlashCommand.QUOTE -> updateActiveBlock({ clearSlash(it).copy(type = JournalBlockType.QUOTE) }, TextRange(0))
            JournalSlashCommand.BULLET -> updateActiveBlock({ clearSlash(it).copy(type = JournalBlockType.BULLET) }, TextRange(0))
            JournalSlashCommand.NUMBERED -> updateActiveBlock({ clearSlash(it).copy(type = JournalBlockType.NUMBERED) }, TextRange(0))
            JournalSlashCommand.CHECKLIST -> updateActiveBlock({ clearSlash(it).copy(type = JournalBlockType.CHECKLIST) }, TextRange(0))
            JournalSlashCommand.INDENT_INC -> updateActiveBlock({ clearSlash(it).let { b -> b.copy(indent = (b.indent + 1).coerceAtMost(4)) } })
            JournalSlashCommand.INDENT_DEC -> updateActiveBlock({ clearSlash(it).let { b -> b.copy(indent = (b.indent - 1).coerceAtLeast(0)) } })
            JournalSlashCommand.ALIGN_LEFT -> updateActiveBlock({ clearSlash(it).copy(align = JournalAlign.START) })
            JournalSlashCommand.ALIGN_CENTER -> updateActiveBlock({ clearSlash(it).copy(align = JournalAlign.CENTER) })
            JournalSlashCommand.ALIGN_RIGHT -> updateActiveBlock({ clearSlash(it).copy(align = JournalAlign.END) })
            JournalSlashCommand.DIVIDER -> {
                if (fromSlashMenu) updateActiveBlock({ clearSlash(it) }, TextRange(0))
                insertBlockBelowActive(JournalBlock(type = JournalBlockType.DIVIDER), focusNew = true)
            }
            JournalSlashCommand.PHOTO -> {
                if (fromSlashMenu) updateActiveBlock({ clearSlash(it) }, TextRange(0))
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
        dismissSlashBlockId = null
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        voiceListening = false
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                isVoice = true
                speechHint = null
                updateActiveBlock({ b ->
                    val next = if (b.text.isBlank()) spoken else "${b.text} $spoken"
                    b.copy(text = next)
                })
            }
        }
    }

    val hasContent = JournalDocument.hasMeaningfulContent(title, blocks, gratitude, reflection)
    val encodedContent = remember(blocks) { JournalDocument.encode(blocks) }
    val liveWordCount = remember(title, encodedContent, gratitude, reflection) {
        JournalDocument.wordCount(title, encodedContent, gratitude, reflection)
    }

    val hasPublishedEdits = isPublishedEdit && existing != null && (
        title != existing.title ||
            encodedContent != existing.content ||
            gratitude != existing.gratitude ||
            reflection != existing.reflection ||
            selectedDay != existing.epochDay ||
            isVoice != existing.isVoiceEntry
        )

    fun flushDraftNow() {
        if (publishedAlready || discardedAlready) return
        val enc = JournalDocument.encode(blocks)
        if (isPublishedEdit && existing != null) {
            if (hasPublishedEdits) {
                PublishedEditDraftStore.save(
                    context,
                    existing.id,
                    PublishedEditDraft(selectedDay, title, enc, gratitude, reflection, isVoice, System.currentTimeMillis())
                )
            } else {
                PublishedEditDraftStore.clear(context, existing.id)
            }
        } else if (JournalDocument.hasMeaningfulContent(title, blocks, gratitude, reflection)) {
            onAutoSaveDraft(sessionDraftId, selectedDay, title, enc, gratitude, reflection, isVoice)
        }
    }

    fun handleExitBack() {
        if (formatDrawerOpen) {
            formatDrawerOpen = false
            return
        }
        if (isPublishedEdit) {
            flushDraftNow()
            onExitSavedDraft(null, false)
        } else if (JournalDocument.hasMeaningfulContent(title, blocks, gratitude, reflection)) {
            flushDraftNow()
            onExitSavedDraft(sessionDraftId, true)
        } else {
            onExitSavedDraft(null, false)
        }
    }

    BackHandler { handleExitBack() }

    DisposableEffect(lifecycleOwner, title, blocks, gratitude, reflection, selectedDay, isVoice) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                flushDraftNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Debounced auto-save (~400ms) + Undo history snapshot (~500ms after typing settles)
    LaunchedEffect(title, blocks, gratitude, reflection, selectedDay, isVoice) {
        if (publishedAlready || discardedAlready) return@LaunchedEffect
        delay(420L)
        flushDraftNow()
        val cur = currentSnapshot()
        if (cur != lastRecordedSnapshot) {
            undoStack.add(lastRecordedSnapshot)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
            lastRecordedSnapshot = cur
        }
    }

    val scrollState = rememberScrollState()
    val gratitudeBring = remember { BringIntoViewRequester() }
    val reflectionBring = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val imeVisible = imeBottomPx > 0

    // Smart non-intrusive tucking:
    // - Never tucks when keyboard is closed, selecting text, Format drawer open, "/" menu open, or mic listening.
    // - Single tap never triggers tuck (requires >= 2 keystrokes or steady typing >= 900ms).
    // - Auto-expands smoothly after ~2.2s idle pause.
    LaunchedEffect(
        lastKeystrokeMs,
        keystrokesInBurst,
        imeVisible,
        hasActiveSelection,
        hasPlainSelection,
        formatDrawerOpen,
        slashQuery,
        voiceListening,
        manualExpandHold
    ) {
        if (!imeVisible || hasActiveSelection || hasPlainSelection || formatDrawerOpen || slashQuery != null || voiceListening) {
            toolbarTucked = false
            return@LaunchedEffect
        }
        if (manualExpandHold) {
            toolbarTucked = false
            delay(4000L)
            manualExpandHold = false
            return@LaunchedEffect
        }
        if (lastKeystrokeMs == 0L) {
            toolbarTucked = false
            return@LaunchedEffect
        }
        val elapsedSinceBurst = (System.currentTimeMillis() - typingBurstStartMs).coerceAtLeast(0L)
        val idleMs = (System.currentTimeMillis() - lastKeystrokeMs).coerceAtLeast(0L)
        if (!toolbarTucked) {
            if (keystrokesInBurst >= 2 && idleMs < 2000L) {
                val waitToTuck = (950L - elapsedSinceBurst).coerceAtLeast(0L)
                if (waitToTuck > 0L) delay(waitToTuck)
                toolbarTucked = true
            }
        }
        // Once tucked (or after waiting), stay quiet until 2.2s with no new keystroke
        delay(2200L)
        toolbarTucked = false
        keystrokesInBurst = 0
        typingBurstStartMs = 0L
    }

    LaunchedEffect(focusedLowerField, activeBlockId, imeBottomPx, blocks, gratitude.length, reflection.length) {
        delay(100L)
        when (focusedLowerField) {
            2 -> runCatching { gratitudeBring.bringIntoView() }
            3 -> runCatching { reflectionBring.bringIntoView() }
            0 -> if (imeBottomPx > 0) {
                runCatching { bringRequesters[activeBlockId]?.bringIntoView() }
            }
        }
    }

    val dateLine = remember(selectedDay, todayEpochDay, liveWordCount, isEditingDraft) {
        val dateStr = LocalDate.ofEpochDay(selectedDay)
            .format(DateTimeFormatter.ofPattern("d MMM yyyy"))
        val words = "$liveWordCount word${if (liveWordCount == 1) "" else "s"}"
        buildString {
            append(dateStr)
            if (selectedDay == todayEpochDay) append(" · Today")
            append(" · ")
            append(words)
            if (isEditingDraft) append(" · DRAFT")
        }
    }

    val numbers = remember(blocks) { computeListNumbers(blocks) }

    // Outer Column owns imePadding() + navigationBarsPadding() so BOTH the bottom toolbar
    // and the scrollable viewport shrink cleanly above Gboard — zero hidden Gratitude text!
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MorningTheme.colors.background)
            .imePadding()
            .navigationBarsPadding()
    ) {
        // 1. Cleaner Top Bar: Back | Undo | Redo | Save/Update | 3-dot Menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { handleExitBack() }, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Save draft and go back",
                    tint = MorningTheme.colors.textPrimary
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { performUndo() }, enabled = undoStack.isNotEmpty(), modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Undo,
                    contentDescription = "Undo",
                    tint = if (undoStack.isNotEmpty()) MorningTheme.colors.textPrimary else MorningTheme.colors.textMuted.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = { performRedo() }, enabled = redoStack.isNotEmpty(), modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Redo,
                    contentDescription = "Redo",
                    tint = if (redoStack.isNotEmpty()) MorningTheme.colors.textPrimary else MorningTheme.colors.textMuted.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            MorphingActionButton(
                text = if (isPublishedEdit) "Update" else "Save",
                enabled = hasContent,
                onClick = {
                    publishedAlready = true
                    if (isPublishedEdit && existing != null) {
                        PublishedEditDraftStore.clear(context, existing.id)
                    }
                    MorningHaptics.confirm(view)
                    onSave(
                        if (isPublishedEdit) existing?.id else sessionDraftId,
                        selectedDay,
                        title,
                        JournalDocument.encode(blocks),
                        gratitude,
                        reflection,
                        isVoice
                    )
                }
            )
            Box {
                IconButton(onClick = { showTopOverflow = true }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "More options",
                        tint = MorningTheme.colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(expanded = showTopOverflow, onDismissRequest = { showTopOverflow = false }) {
                    if (isEditingDraft) {
                        DropdownMenuItem(
                            text = { Text("Discard draft", color = MorningTheme.colors.danger) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MorningTheme.colors.danger, modifier = Modifier.size(18.dp)) },
                            onClick = { showTopOverflow = false; showDiscardConfirm = true }
                        )
                    } else if (isPublishedEdit && existing != null) {
                        DropdownMenuItem(
                            text = { Text("Delete entry", color = MorningTheme.colors.danger) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MorningTheme.colors.danger, modifier = Modifier.size(18.dp)) },
                            onClick = { showTopOverflow = false; showDeletePublishedConfirm = true }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Clear & discard", color = MorningTheme.colors.danger) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MorningTheme.colors.danger, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                showTopOverflow = false
                                if (hasContent) showDiscardConfirm = true else handleExitBack()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Share as text") },
                        leadingIcon = { Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            showTopOverflow = false
                            val bodyPlain = JournalDocument.plainText(JournalDocument.encode(blocks))
                            val txt = buildString {
                                if (title.isNotBlank()) appendLine(title)
                                if (bodyPlain.isNotBlank()) { appendLine(); appendLine(bodyPlain) }
                                if (gratitude.isNotBlank()) { appendLine(); appendLine("GRATITUDE"); appendLine(gratitude) }
                                if (reflection.isNotBlank()) { appendLine(); appendLine("DAILY REFLECTION"); appendLine(reflection) }
                            }
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, txt)
                            }
                            runCatching { context.startActivity(Intent.createChooser(share, "Share entry")) }
                        }
                    )
                }
            }
        }
        HairlineDivider()

        AnimatedVisibility(visible = showRestoredBanner && isPublishedEdit && existing != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MorningTheme.colors.accentSoft)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Unsaved edits restored", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.textPrimary)
                TextButton(
                    onClick = {
                        existing?.let {
                            PublishedEditDraftStore.clear(context, it.id)
                            selectedDay = it.epochDay
                            title = it.title
                            blocks = JournalDocument.decode(it.content)
                            gratitude = it.gratitude
                            reflection = it.reflection
                            isVoice = it.isVoiceEntry
                            blocks.forEach { b -> syncBlockTfv(b) }
                        }
                        showRestoredBanner = false
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Discard", color = MorningTheme.colors.accent, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 2. Scrollable Writing Viewport + Floating Formatting Capsule Overlay
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 22.dp, vertical = 10.dp)
        ) {
            // Quiet date selector + live word count directly beneath top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dateLine.uppercase(),
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MorningTheme.colors.accent
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selectedDay -= 1 }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous day", tint = MorningTheme.colors.textMuted, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { if (selectedDay < todayEpochDay) selectedDay += 1 }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next day", tint = MorningTheme.colors.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Headline
            Box(modifier = Modifier.fillMaxWidth()) {
                if (title.isEmpty()) {
                    Text(
                        "Entry headline…",
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MorningTheme.displayFont),
                        color = MorningTheme.colors.textMuted
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = false,
                    maxLines = 4,
                    textStyle = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = MorningTheme.displayFont,
                        color = MorningTheme.colors.textPrimary
                    ),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusEvent { if (it.isFocused) { focusedLowerField = 0; formatDrawerOpen = false } }
                )
            }

            if (speechHint != null) {
                Spacer(Modifier.height(6.dp))
                Text(speechHint!!, style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.danger)
            }

            Spacer(Modifier.height(14.dp))

            // Rich Blocks Editor
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                blocks.forEachIndexed { bIdx, block ->
                    when (block.type) {
                        JournalBlockType.DIVIDER -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        pushUndoNow()
                                        blocks = blocks.filterNot { it.id == block.id }.ifEmpty { listOf(JournalBlock()) }
                                        lastRecordedSnapshot = currentSnapshot()
                                    }
                                    .padding(vertical = 12.dp)
                            ) {
                                HairlineDivider()
                            }
                        }
                        JournalBlockType.PHOTO -> {
                            JournalPhotoBlockView(
                                photoPath = block.photoPath,
                                editable = true,
                                onRemove = {
                                    pushUndoNow()
                                    JournalPhotoStorage.deleteQuietly(block.photoPath)
                                    blocks = blocks.filterNot { it.id == block.id }.ifEmpty { listOf(JournalBlock()) }
                                    lastRecordedSnapshot = currentSnapshot()
                                }
                            )
                        }
                        else -> {
                            val fr = focusRequesters.getOrPut(block.id) { FocusRequester() }
                            val br = bringRequesters.getOrPut(block.id) { BringIntoViewRequester() }
                            val tfv = tfvMap[block.id] ?: syncBlockTfv(block)
                            val style = journalBlockTextStyle(block)
                            val indentDp = (block.indent.coerceIn(0, 4) * 20).dp
                            val isActive = activeBlockId == block.id

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(br)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = indentDp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    when (block.type) {
                                        JournalBlockType.QUOTE -> {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 3.dp, end = 12.dp)
                                                    .width(3.dp)
                                                    .heightIn(min = 24.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(accent.copy(alpha = 0.72f))
                                            )
                                        }
                                        JournalBlockType.BULLET -> {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 11.dp, start = 4.dp, end = 10.dp)
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(accent.copy(alpha = 0.85f))
                                            )
                                        }
                                        JournalBlockType.NUMBERED -> {
                                            Text(
                                                text = "${numbers[block.id] ?: 1}.",
                                                style = MaterialTheme.typography.bodyLarge.tabular(),
                                                color = accent,
                                                modifier = Modifier.padding(end = 8.dp, top = 1.dp)
                                            )
                                        }
                                        JournalBlockType.CHECKLIST -> {
                                            JournalChecklistBox(
                                                checked = block.checked,
                                                onToggle = {
                                                    MorningHaptics.tick(view)
                                                    pushUndoNow()
                                                    blocks = blocks.map { if (it.id == block.id) it.copy(checked = !it.checked) else it }
                                                    lastRecordedSnapshot = currentSnapshot()
                                                }
                                            )
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        else -> Unit
                                    }

                                    Box(modifier = Modifier.weight(1f).heightIn(min = 28.dp)) {
                                        if (block.text.isEmpty() && (bIdx == 0 || isActive || block.type != JournalBlockType.BODY)) {
                                            val placeholder = when {
                                                block.type == JournalBlockType.TITLE -> "Title…"
                                                block.type == JournalBlockType.SUBTITLE -> "Subtitle…"
                                                block.type == JournalBlockType.HEADING -> "Heading…"
                                                block.type == JournalBlockType.QUOTE -> "Quote or note…"
                                                block.type == JournalBlockType.CHECKLIST -> "To-do…"
                                                bIdx == 0 -> "Write freely… type / for quick tools"
                                                else -> "Type / for commands…"
                                            }
                                            Text(
                                                text = placeholder,
                                                style = style.copy(color = mutedInk.copy(alpha = 0.7f))
                                            )
                                        }
                                        BasicTextField(
                                            value = tfv,
                                            onValueChange = { newTfv ->
                                                val newRaw = newTfv.text
                                                if (newRaw != block.text) {
                                                    onKeystroke()
                                                }
                                                if (newRaw.contains('\n')) {
                                                    // Split block cleanly on Enter (continuing lists or exiting empty list item)
                                                    val nlIdx = newRaw.indexOf('\n')
                                                    val before = newRaw.substring(0, nlIdx)
                                                    val after = newRaw.substring(nlIdx + 1)
                                                    val isList = block.type == JournalBlockType.BULLET ||
                                                        block.type == JournalBlockType.NUMBERED ||
                                                        block.type == JournalBlockType.CHECKLIST
                                                    pushUndoNow()
                                                    val mutable = blocks.toMutableList()
                                                    if (isList && before.isBlank() && after.isEmpty()) {
                                                        val reset = block.copy(type = JournalBlockType.BODY, text = "", spans = emptyList())
                                                        mutable[bIdx] = reset
                                                        blocks = mutable
                                                        syncBlockTfv(reset, TextRange(0))
                                                    } else {
                                                        val keptSpans = block.spans.mapNotNull { sp ->
                                                            if (sp.start >= nlIdx) null else sp.copy(end = sp.end.coerceAtMost(nlIdx))
                                                        }.filter { it.end > it.start }
                                                        val nextBlockType = if (isList) block.type else JournalBlockType.BODY
                                                        val first = block.copy(text = before, spans = keptSpans)
                                                        val second = JournalBlock(
                                                            type = nextBlockType,
                                                            text = after,
                                                            indent = if (isList) block.indent else 0
                                                        )
                                                        mutable[bIdx] = first
                                                        mutable.add(bIdx + 1, second)
                                                        blocks = mutable
                                                        syncBlockTfv(first, TextRange(before.length))
                                                        syncBlockTfv(second, TextRange(0))
                                                        activeBlockId = second.id
                                                        pendingFocusBlockId = second.id
                                                    }
                                                    lastRecordedSnapshot = currentSnapshot()
                                                } else {
                                                    if (block.id == dismissSlashBlockId && !newRaw.startsWith("/")) {
                                                        dismissSlashBlockId = null
                                                    }
                                                    val adjustedSpans = JournalDocument.adjustSpansOnEdit(block.spans, block.text, newRaw)
                                                    val updated = block.copy(text = newRaw, spans = adjustedSpans)
                                                    blocks = blocks.toMutableList().also { it[bIdx] = updated }
                                                    val annotated = JournalDocument.toAnnotatedString(newRaw, adjustedSpans, defaultInk, accent, mutedInk, isDark)
                                                    tfvMap[block.id] = newTfv.copy(annotatedString = annotated)
                                                }
                                            },
                                            textStyle = style,
                                            cursorBrush = SolidColor(accent),
                                            onTextLayout = { layoutMap[block.id] = it },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(fr)
                                                .wavyUnderlineOverlay(block.spans, { layoutMap[block.id] }, accent)
                                                .onFocusEvent { fs ->
                                                    if (fs.isFocused) {
                                                        activeBlockId = block.id
                                                        focusedLowerField = 0
                                                        formatDrawerOpen = false
                                                        uiScope.launch { delay(90L); runCatching { br.bringIntoView() } }
                                                    }
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(26.dp))
            HairlineDivider()
            Spacer(Modifier.height(14.dp))
            Text("GRATITUDE", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.olive)
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .bringIntoViewRequester(gratitudeBring)
            ) {
                if (gratitude.isEmpty()) {
                    Text("One or two quiet things worth appreciating", style = MaterialTheme.typography.bodyMedium, color = mutedInk)
                }
                BasicTextField(
                    value = gratitudeTfv,
                    onValueChange = { next ->
                        if (next.text != gratitude) onKeystroke()
                        gratitudeTfv = next
                        gratitude = next.text
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = defaultInk, lineHeight = 22.sp),
                    cursorBrush = SolidColor(MorningTheme.colors.olive),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusEvent { fs ->
                            if (fs.isFocused) {
                                focusedLowerField = 2
                                formatDrawerOpen = false
                                uiScope.launch { delay(90L); runCatching { gratitudeBring.bringIntoView() } }
                            }
                        }
                )
            }

            Spacer(Modifier.height(18.dp))
            HairlineDivider()
            Spacer(Modifier.height(14.dp))
            Text("DAILY REFLECTION", style = MaterialTheme.typography.labelSmall, color = MorningTheme.colors.textSecondary)
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .bringIntoViewRequester(reflectionBring)
            ) {
                if (reflection.isEmpty()) {
                    Text("What deserves repeating or changing tomorrow?", style = MaterialTheme.typography.bodyMedium, color = mutedInk)
                }
                BasicTextField(
                    value = reflectionTfv,
                    onValueChange = { next ->
                        if (next.text != reflection) onKeystroke()
                        reflectionTfv = next
                        reflection = next.text
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = defaultInk, lineHeight = 22.sp),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusEvent { fs ->
                            if (fs.isFocused) {
                                focusedLowerField = 3
                                formatDrawerOpen = false
                                uiScope.launch { delay(90L); runCatching { reflectionBring.bringIntoView() } }
                            }
                        }
                )
            }
            // Generous bottom scroll cushion so the floating capsule or tucked chip never covers text
            Spacer(Modifier.height(116.dp))
        }

        // 3. Floating "/" Quick Command Menu (hides the formatting capsule so two panels never crowd)
        androidx.compose.animation.AnimatedVisibility(
            visible = slashQuery != null && !formatDrawerOpen,
            enter = fadeIn(tween(120)) + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut(tween(100)) + shrinkVertically(shrinkTowards = Alignment.Bottom),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            JournalSlashMenu(
                query = slashQuery.orEmpty(),
                recent = recentCmds,
                onSelect = { cmd -> runSlashCommand(cmd, fromSlashMenu = true) },
                onDismiss = { dismissSlashBlockId = activeBlock.id }
            )
        }

        // 4. Floating M3 Expressive Capsule / Tucked Corner Chip / Unobstructed Quick Format Row
        // Hides politely when "/" menu or "Aa" Format drawer is open so menus never stack redundantly.
        androidx.compose.animation.AnimatedVisibility(
            visible = !formatDrawerOpen && slashQuery == null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(110)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val sel = activeTfv.selection
            val selMin = sel.min.coerceIn(0, activeBlock.text.length)
            val selMax = sel.max.coerceIn(selMin, activeBlock.text.length)

            val doCut: () -> Unit = {
                when (focusedLowerField) {
                    2 -> {
                        val s = gratitudeTfv.selection.min.coerceIn(0, gratitude.length)
                        val e = gratitudeTfv.selection.max.coerceIn(s, gratitude.length)
                        if (e > s) {
                            clipboardManager.setText(AnnotatedString(gratitude.substring(s, e)))
                            val nextText = gratitude.removeRange(s, e)
                            gratitude = nextText
                            gratitudeTfv = TextFieldValue(nextText, TextRange(s))
                        }
                    }
                    3 -> {
                        val s = reflectionTfv.selection.min.coerceIn(0, reflection.length)
                        val e = reflectionTfv.selection.max.coerceIn(s, reflection.length)
                        if (e > s) {
                            clipboardManager.setText(AnnotatedString(reflection.substring(s, e)))
                            val nextText = reflection.removeRange(s, e)
                            reflection = nextText
                            reflectionTfv = TextFieldValue(nextText, TextRange(s))
                        }
                    }
                    else -> if (selMax > selMin) {
                        clipboardManager.setText(AnnotatedString(activeBlock.text.substring(selMin, selMax)))
                        updateActiveBlock(
                            { b ->
                                val nextText = b.text.removeRange(selMin, selMax)
                                b.copy(text = nextText, spans = JournalDocument.adjustSpansOnEdit(b.spans, b.text, nextText))
                            },
                            selectionAfter = TextRange(selMin)
                        )
                    }
                }
            }
            val doCopy: () -> Unit = {
                when (focusedLowerField) {
                    2 -> {
                        val s = gratitudeTfv.selection.min.coerceIn(0, gratitude.length)
                        val e = gratitudeTfv.selection.max.coerceIn(s, gratitude.length)
                        if (e > s) clipboardManager.setText(AnnotatedString(gratitude.substring(s, e)))
                    }
                    3 -> {
                        val s = reflectionTfv.selection.min.coerceIn(0, reflection.length)
                        val e = reflectionTfv.selection.max.coerceIn(s, reflection.length)
                        if (e > s) clipboardManager.setText(AnnotatedString(reflection.substring(s, e)))
                    }
                    else -> if (selMax > selMin) {
                        clipboardManager.setText(AnnotatedString(activeBlock.text.substring(selMin, selMax)))
                    }
                }
            }
            val doPaste: () -> Unit = {
                val clip = clipboardManager.getText()?.text.orEmpty()
                if (clip.isNotEmpty()) {
                    when (focusedLowerField) {
                        2 -> {
                            val s = gratitudeTfv.selection.min.coerceIn(0, gratitude.length)
                            val e = gratitudeTfv.selection.max.coerceIn(s, gratitude.length)
                            val nextText = gratitude.replaceRange(s, e, clip)
                            gratitude = nextText
                            gratitudeTfv = TextFieldValue(nextText, TextRange(s + clip.length))
                        }
                        3 -> {
                            val s = reflectionTfv.selection.min.coerceIn(0, reflection.length)
                            val e = reflectionTfv.selection.max.coerceIn(s, reflection.length)
                            val nextText = reflection.replaceRange(s, e, clip)
                            reflection = nextText
                            reflectionTfv = TextFieldValue(nextText, TextRange(s + clip.length))
                        }
                        else -> updateActiveBlock(
                            { b ->
                                val nextText = b.text.replaceRange(selMin, selMax, clip)
                                b.copy(text = nextText, spans = JournalDocument.adjustSpansOnEdit(b.spans, b.text, nextText))
                            },
                            selectionAfter = TextRange(selMin + clip.length)
                        )
                    }
                }
            }
            val doSelectAll: () -> Unit = {
                when (focusedLowerField) {
                    2 -> gratitudeTfv = gratitudeTfv.copy(selection = TextRange(0, gratitude.length))
                    3 -> reflectionTfv = reflectionTfv.copy(selection = TextRange(0, reflection.length))
                    else -> syncBlockTfv(activeBlock, TextRange(0, activeBlock.text.length))
                }
            }

            JournalBottomToolbar(
                formatDrawerOpen = formatDrawerOpen,
                activeBlockType = activeBlock.type,
                tucked = toolbarTucked,
                onExpandFromTuck = {
                    toolbarTucked = false
                    manualExpandHold = true
                },
                voiceListening = voiceListening,
                hasRichSelection = hasActiveSelection,
                hasPlainSelection = hasPlainSelection,
                boldActive = hasActiveSelection && JournalDocument.hasStyleInRange(activeBlock.spans, selMin, selMax, SpanStyleType.BOLD),
                italicActive = hasActiveSelection && JournalDocument.hasStyleInRange(activeBlock.spans, selMin, selMax, SpanStyleType.ITALIC),
                underlineActive = hasActiveSelection && JournalDocument.hasStyleInRange(activeBlock.spans, selMin, selMax, SpanStyleType.UNDERLINE),
                highlightActive = hasActiveSelection && JournalDocument.hasStyleInRange(activeBlock.spans, selMin, selMax, SpanStyleType.HIGHLIGHT),
                onToggleBold = { toggleInlineStyle(SpanStyleType.BOLD) },
                onToggleItalic = { toggleInlineStyle(SpanStyleType.ITALIC) },
                onToggleUnderline = { toggleInlineStyle(SpanStyleType.UNDERLINE) },
                onToggleHighlight = { toggleInlineStyle(SpanStyleType.HIGHLIGHT, "accent") },
                onPickColor = { key -> toggleInlineStyle(SpanStyleType.COLOR, key) },
                onCut = doCut,
                onCopy = doCopy,
                onPaste = doPaste,
                onSelectAll = doSelectAll,
                onToggleFormatDrawer = {
                    if (!formatDrawerOpen) {
                        keyboardController?.hide()
                        formatDrawerOpen = true
                    } else {
                        formatDrawerOpen = false
                        pendingFocusBlockId = activeBlock.id
                    }
                },
                onInsertChecklist = {
                    val target = if (activeBlock.text.isBlank()) {
                        updateActiveBlock({ it.copy(type = JournalBlockType.CHECKLIST) }, TextRange(0))
                        null
                    } else JournalBlock(type = JournalBlockType.CHECKLIST)
                    if (target != null) insertBlockBelowActive(target)
                },
                onToggleBullet = { runSlashCommand(JournalSlashCommand.BULLET, fromSlashMenu = false) },
                onToggleNumbered = { runSlashCommand(JournalSlashCommand.NUMBERED, fromSlashMenu = false) },
                onVoiceInput = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your journal thought...")
                    }
                    voiceListening = true
                    runCatching { speechLauncher.launch(intent) }
                        .onFailure {
                            voiceListening = false
                            speechHint = "Voice recognition unavailable on this device."
                        }
                },
                onInsertDivider = { runSlashCommand(JournalSlashCommand.DIVIDER, fromSlashMenu = false) },
                onInsertQuote = {
                    if (activeBlock.text.isBlank()) {
                        runSlashCommand(JournalSlashCommand.QUOTE, fromSlashMenu = false)
                    } else {
                        insertBlockBelowActive(JournalBlock(type = JournalBlockType.QUOTE))
                    }
                },
                onInsertPhoto = { runSlashCommand(JournalSlashCommand.PHOTO, fromSlashMenu = false) }
            )
        }
        } // end Box overlay around scroll viewport + floating toolbar

        // 5. Slide-up Format Drawer ("Aa") replacing keyboard cleanly
        AnimatedVisibility(
            visible = formatDrawerOpen,
            enter = expandVertically(expandFrom = Alignment.Bottom),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            val sel = activeTfv.selection
            val s = if (sel.length > 0) sel.min else 0
            val e = if (sel.length > 0) sel.max else activeBlock.text.length
            JournalFormatDrawer(
                block = activeBlock,
                boldActive = JournalDocument.hasStyleInRange(activeBlock.spans, s, e, SpanStyleType.BOLD),
                italicActive = JournalDocument.hasStyleInRange(activeBlock.spans, s, e, SpanStyleType.ITALIC),
                strikeActive = JournalDocument.hasStyleInRange(activeBlock.spans, s, e, SpanStyleType.STRIKETHROUGH),
                highlightActive = JournalDocument.hasStyleInRange(activeBlock.spans, s, e, SpanStyleType.HIGHLIGHT),
                underlineActive = JournalDocument.hasStyleInRange(activeBlock.spans, s, e, SpanStyleType.UNDERLINE),
                wavyActive = JournalDocument.hasStyleInRange(activeBlock.spans, s, e, SpanStyleType.WAVY_UNDERLINE),
                onClose = { formatDrawerOpen = false },
                onSetBlockType = { bt -> updateActiveBlock({ it.copy(type = bt) }) },
                onToggleStyle = { st -> toggleInlineStyle(st, if (st == SpanStyleType.HIGHLIGHT) "accent" else "") },
                onIndentDelta = { delta -> updateActiveBlock({ it.copy(indent = (it.indent + delta).coerceIn(0, 4)) }) },
                onSetAlign = { al -> updateActiveBlock({ it.copy(align = al) }) },
                onInsertDivider = { runSlashCommand(JournalSlashCommand.DIVIDER, fromSlashMenu = false) },
                onSizeStepDelta = { delta -> updateActiveBlock({ it.copy(fontScaleStep = (it.fontScaleStep + delta).coerceIn(-1, 2)) }) },
                onSetTextColor = { key -> toggleInlineStyle(SpanStyleType.COLOR, key) }
            )
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Discard this draft?") },
            text = { Text("This permanently deletes this unfinished draft from your device.") },
            confirmButton = {
                TextButton(onClick = {
                    discardedAlready = true
                    showDiscardConfirm = false
                    onDiscardDraft(sessionDraftId)
                }) {
                    Text("Discard", color = MorningTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeletePublishedConfirm && existing != null) {
        AlertDialog(
            onDismissRequest = { showDeletePublishedConfirm = false },
            title = { Text("Delete this entry?") },
            text = { Text("This permanently removes this journal entry from your device.") },
            confirmButton = {
                TextButton(onClick = {
                    discardedAlready = true
                    PublishedEditDraftStore.clear(context, existing.id)
                    showDeletePublishedConfirm = false
                    onDeletePublished(existing)
                }) {
                    Text("Delete", color = MorningTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePublishedConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MoodTabContent(
    state: MorningOSUiState,
    onSaveMood: (Int, Int, Int, String, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var selectedMood by remember { mutableIntStateOf(3) }
    var energy by remember { mutableFloatStateOf(3f) }
    var stress by remember { mutableFloatStateOf(2f) }
    var note by remember { mutableStateOf("") }

    val chartPoints = remember(state.moodEntries, state.todayEpochDay) {
        (state.todayEpochDay - 6..state.todayEpochDay).map { d ->
            val list = state.moodEntries.filter { it.epochDay == d }
            if (list.isEmpty()) 0f else list.map { it.moodLevel.toFloat() }.average().toFloat()
        }
    }
    val chartLabels = remember(state.todayEpochDay) {
        (state.todayEpochDay - 6..state.todayEpochDay).map { d ->
            LocalDate.ofEpochDay(d).format(DateTimeFormatter.ofPattern("E")).take(3)
        }
    }

    val listState = rememberLazyListState()
    BindAmbientScroll(listState)
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 6 }
    }
    val scrimAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(180),
        label = "moodTopScrim"
    )

    Box(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                EditorialCard {
                    Text("HOW ARE YOU FEELING?", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.textSecondary)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        MoodLevel.entries.forEach { m ->
                            val active = selectedMood == m.value
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) MorningTheme.colors.accent else MorningTheme.colors.surface)
                                    .clickable {
                                        MorningHaptics.tick(view)
                                        selectedMood = m.value
                                    }
                                    .padding(horizontal = 3.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    m.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium),
                                    color = if (active) MorningTheme.colors.onAccent else MorningTheme.colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Energy: ${energy.toInt()} / 5", style = MaterialTheme.typography.titleSmall.tabular())
                    Slider(
                        value = energy,
                        onValueChange = { energy = it },
                        valueRange = 1f..5f,
                        steps = 3,
                        colors = SliderDefaults.colors(thumbColor = MorningTheme.colors.olive, activeTrackColor = MorningTheme.colors.olive)
                    )
                    Text("Stress: ${stress.toInt()} / 5", style = MaterialTheme.typography.titleSmall.tabular())
                    Slider(
                        value = stress,
                        onValueChange = { stress = it },
                        valueRange = 1f..5f,
                        steps = 3,
                        colors = SliderDefaults.colors(thumbColor = MorningTheme.colors.danger, activeTrackColor = MorningTheme.colors.danger)
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = { Text("Optional context note...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                    Spacer(Modifier.height(12.dp))
                    MorphingActionButton(
                        text = "Record check-in",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            MorningHaptics.confirm(view)
                            onSaveMood(selectedMood, energy.toInt(), stress.toInt(), note, state.todayEpochDay)
                            note = ""
                        }
                    )
                }
            }

            if (chartPoints.any { it > 0f }) {
                item {
                    EditorialCard {
                        SectionHeader("7-Day Mood Trend")
                        Spacer(Modifier.height(10.dp))
                        MoodTrendChart(points = chartPoints, labels = chartLabels, lineColor = MorningTheme.colors.accent)
                    }
                }
            }

            if (state.moodEntries.isNotEmpty()) {
                item {
                    EditorialCard(contentPadding = 0.dp) {
                        Text(
                            "RECENT CHECK-INS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MorningTheme.colors.textSecondary,
                            modifier = Modifier.padding(start = 18.dp, top = 16.dp, bottom = 8.dp)
                        )
                        state.moodEntries.take(15).forEachIndexed { idx, m ->
                            if (idx > 0) HairlineDivider(Modifier.padding(horizontal = 18.dp))
                            val ts = Instant.ofEpochMilli(m.timestamp)
                                .atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("d MMM, h:mm a"))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp)
                            ) {
                                StatusPill(MoodLevel.fromValue(m.moodLevel).label, MorningTheme.colors.accentSoft, MorningTheme.colors.textPrimary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Energy ${m.energyLevel}/5 · Stress ${m.stressLevel}/5",
                                        style = MaterialTheme.typography.bodyMedium.tabular(),
                                        color = MorningTheme.colors.textPrimary
                                    )
                                    if (m.note.isNotBlank()) {
                                        Text(m.note, style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textSecondary)
                                    }
                                }
                                Text(
                                    text = ts,
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = MorningTheme.colors.textMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        val canvas = MorningTheme.colors.background
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(24.dp)
                .graphicsLayer { alpha = scrimAlpha }
                .background(
                    Brush.verticalGradient(
                        0.0f to canvas,
                        0.55f to canvas.copy(alpha = 0.65f),
                        1.0f to Color.Transparent
                    )
                )
        )
    }
}
