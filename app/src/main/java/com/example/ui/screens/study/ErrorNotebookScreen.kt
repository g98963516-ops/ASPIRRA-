package com.example.ui.screens.study

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ErrorRecordEntity
import com.example.data.model.ErrorCategory
import com.example.data.model.Subject
import com.example.ui.components.AnimatedSegmentBar
import com.example.ui.components.AspirraCard
import com.example.ui.components.AspirraPrimaryButton
import com.example.ui.components.AspirraSecondaryButton
import com.example.ui.components.AspirraSubTopBar
import com.example.ui.components.EmptyStateView
import com.example.ui.motion.AspirraMotion
import com.example.ui.motion.aspirraPressEffect
import com.example.ui.motion.notebookPageTurnEffect
import com.example.ui.theme.AspirraThemeTokens
import com.example.ui.theme.ChemistryColor
import com.example.ui.theme.ChemistryColorDark
import com.example.ui.theme.CoralError
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MathColor
import com.example.ui.theme.MathColorDark
import com.example.ui.theme.PhysicsColor
import com.example.ui.theme.PhysicsColorDark
import com.example.ui.theme.fontFamilyForText
import com.example.ui.theme.tabular
import com.example.ui.util.DateUtils
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private data class NotebookTheme(
    val subject: Subject,
    val title: String,
    val subtitle: String,
    val primaryColor: Color,
    val deepCoverColor: Color,
    val badgeLabel: String,
)

private fun notebookThemes(): List<NotebookTheme> = listOf(
    NotebookTheme(
        subject = Subject.PHYSICS,
        title = "Physics",
        subtitle = "Mechanics · EM · Optics · Modern",
        primaryColor = PhysicsColor,
        deepCoverColor = PhysicsColorDark,
        badgeLabel = "BLUE VOLUME",
    ),
    NotebookTheme(
        subject = Subject.CHEMISTRY,
        title = "Chemistry",
        subtitle = "Physical · Inorganic · Organic",
        primaryColor = ChemistryColor,
        deepCoverColor = ChemistryColorDark,
        badgeLabel = "GREEN VOLUME",
    ),
    NotebookTheme(
        subject = Subject.MATHEMATICS,
        title = "Mathematics",
        subtitle = "Algebra · Calculus · Coordinate",
        primaryColor = MathColor,
        deepCoverColor = MathColorDark,
        badgeLabel = "PURPLE VOLUME",
    ),
)

@Composable
fun ErrorNotebookScreen(
    errors: List<ErrorRecordEntity>,
    onBack: () -> Unit,
    onSaveError: (
        existing: ErrorRecordEntity?,
        subject: String,
        chapterName: String,
        topicName: String,
        category: String,
        questionRef: String,
        studentMistake: String,
        correctSolution: String,
        revisionSuggestion: String,
        revisionStatus: String,
    ) -> Unit,
    onSetStatus: (ErrorRecordEntity, String) -> Unit,
    onRepeat: (ErrorRecordEntity) -> Unit,
    onDelete: (String) -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    var openedSubject by remember { mutableStateOf<String?>(null) } // null = 3-notebook shelf
    var shelfTab by remember { mutableIntStateOf(0) } // 0 = Notebooks, 1 = Analytics
    var editorTarget by remember { mutableStateOf<ErrorRecordEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteConfirmId by remember { mutableStateOf<String?>(null) }

    // Back closes open notebook smoothly before returning to parent screen
    BackHandler(enabled = openedSubject != null) {
        openedSubject = null
    }

    val themes = remember { notebookThemes() }
    val activeTheme = themes.firstOrNull { it.subject.name == openedSubject }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (shelfTab == 0 || openedSubject != null) {
                FloatingActionButton(
                    onClick = {
                        editorTarget = null
                        showEditor = true
                    },
                    containerColor = activeTheme?.primaryColor ?: MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("error_notebook_add_fab"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add error entry")
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedContent(
                targetState = openedSubject,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    } else if (targetState != null) {
                        // Opening notebook cover: crisp scale-up + subtle slide + fade
                        (fadeIn(tween(260, easing = AspirraMotion.EmphasizedDecelerate)) +
                            scaleIn(spring(dampingRatio = 0.85f, stiffness = 360f), initialScale = 0.91f)) togetherWith
                            (fadeOut(tween(180)) + scaleOut(tween(200), targetScale = 1.04f))
                    } else {
                        // Closing notebook back to shelf
                        (fadeIn(tween(240)) + scaleIn(tween(260), initialScale = 1.03f)) togetherWith
                            (fadeOut(tween(180)) + scaleOut(tween(200), targetScale = 0.92f))
                    }
                },
                label = "notebookOpenClose",
                modifier = Modifier.fillMaxSize(),
            ) { currentSubject ->
                if (currentSubject == null) {
                    ErrorNotebookShelfView(
                        themes = themes,
                        errors = errors,
                        selectedTab = shelfTab,
                        onSelectTab = { shelfTab = it },
                        onBack = onBack,
                        onOpenNotebook = { openedSubject = it },
                    )
                } else {
                    val nbTheme = themes.first { it.subject.name == currentSubject }
                    SubjectNotebookReaderView(
                        theme = nbTheme,
                        allSubjectErrors = errors.filter { it.subject == currentSubject },
                        onCloseNotebook = { openedSubject = null },
                        onAddEntry = {
                            editorTarget = null
                            showEditor = true
                        },
                        onEditEntry = {
                            editorTarget = it
                            showEditor = true
                        },
                        onSetStatus = onSetStatus,
                        onRepeat = onRepeat,
                        onRequestDelete = { deleteConfirmId = it.id },
                    )
                }
            }
        }
    }

    if (showEditor) {
        ErrorEntryEditorDialog(
            initialSubject = openedSubject ?: editorTarget?.subject ?: Subject.PHYSICS.name,
            existing = editorTarget,
            onDismiss = {
                showEditor = false
                editorTarget = null
            },
            onSave = { subject, chap, topic, cat, qRef, mistake, sol, suggestion, status ->
                onSaveError(editorTarget, subject, chap, topic, cat, qRef, mistake, sol, suggestion, status)
                showEditor = false
                editorTarget = null
            },
        )
    }

    if (deleteConfirmId != null) {
        val targetId = deleteConfirmId!!
        AlertDialog(
            onDismissRequest = { deleteConfirmId = null },
            title = { Text("Delete error page?") },
            text = { Text("This removes the entry permanently from your notebook.") },
            confirmButton = {
                TextButton(onClick = { onDelete(targetId); deleteConfirmId = null }) {
                    Text("Delete", color = CoralError)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmId = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ErrorNotebookShelfView(
    themes: List<NotebookTheme>,
    errors: List<ErrorRecordEntity>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onBack: () -> Unit,
    onOpenNotebook: (String) -> Unit,
) {
    val openCount = errors.count { !it.isResolved && it.revisionStatus != "RESOLVED" }
    val resolvedCount = errors.size - openCount

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(
            title = "Error Notebooks",
            subtitle = "$openCount open · $resolvedCount resolved",
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp),
        ) {
            AnimatedSegmentBar(
                options = listOf("Notebooks", "Error Analytics"),
                selectedIndex = selectedTab,
                onSelected = onSelectTab,
            )
            Spacer(Modifier.height(14.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(220)) + slideInHorizontally(tween(250)) { dir * it / 8 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { -dir * it / 8 })
                },
                label = "shelfTab",
                modifier = Modifier.weight(1f),
            ) { tab ->
                if (tab == 0) {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            Text(
                                "Choose a subject volume to open and flip through your mistake pages.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AspirraThemeTokens.colors.textMuted,
                            )
                        }
                        themes.forEach { theme ->
                            item(key = theme.subject.name) {
                                val subErrors = errors.filter { it.subject == theme.subject.name }
                                NotebookCoverCard(
                                    theme = theme,
                                    totalPages = subErrors.size,
                                    openPages = subErrors.count { !it.isResolved && it.revisionStatus != "RESOLVED" },
                                    repeatedPages = subErrors.count { it.repeatCount > 1 || it.category == ErrorCategory.REPEATED.name },
                                    onClick = { onOpenNotebook(theme.subject.name) },
                                )
                            }
                        }
                    }
                } else {
                    ErrorAnalyticsView(errors = errors)
                }
            }
        }
    }
}

@Composable
private fun NotebookCoverCard(
    theme: NotebookTheme,
    totalPages: Int,
    openPages: Int,
    repeatedPages: Int,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 22.dp, bottomEnd = 22.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .aspirraPressEffect(pressed)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(theme.deepCoverColor, theme.primaryColor),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 400f),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = onClick,
            )
            .testTag("notebook_cover_${theme.subject.name.lowercase()}"),
    ) {
        // Subtle subject-specific geometric vector artwork on cover right side
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            val motifColor = Color.White.copy(alpha = 0.14f)
            when (theme.subject) {
                Subject.PHYSICS -> {
                    // Orbital arcs + vector field rays
                    val cx = size.width * 0.82f
                    val cy = size.height * 0.52f
                    drawCircle(motifColor, radius = 48.dp.toPx(), center = Offset(cx, cy), style = stroke)
                    drawCircle(motifColor, radius = 26.dp.toPx(), center = Offset(cx, cy), style = stroke)
                    drawLine(motifColor, Offset(cx - 56.dp.toPx(), cy + 28.dp.toPx()), Offset(cx + 56.dp.toPx(), cy - 28.dp.toPx()), strokeWidth = 2.dp.toPx())
                }
                Subject.CHEMISTRY -> {
                    // Hexagonal benzene ring motif
                    val cx = size.width * 0.83f
                    val cy = size.height * 0.50f
                    val r = 40.dp.toPx()
                    val path = Path()
                    for (i in 0..6) {
                        val angle = Math.toRadians((60 * i - 30).toDouble())
                        val x = cx + (r * cos(angle)).toFloat()
                        val y = cy + (r * sin(angle)).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, motifColor, style = stroke)
                    drawCircle(motifColor, radius = 20.dp.toPx(), center = Offset(cx, cy), style = stroke)
                }
                Subject.MATHEMATICS -> {
                    // Parabolic curve + coordinate axes
                    val ox = size.width * 0.80f
                    val oy = size.height * 0.72f
                    drawLine(motifColor, Offset(ox - 64.dp.toPx(), oy), Offset(ox + 64.dp.toPx(), oy), strokeWidth = 1.6.dp.toPx())
                    drawLine(motifColor, Offset(ox, oy + 20.dp.toPx()), Offset(ox, oy - 78.dp.toPx()), strokeWidth = 1.6.dp.toPx())
                    val curve = Path().apply {
                        moveTo(ox - 46.dp.toPx(), oy - 72.dp.toPx())
                        quadraticTo(ox, oy + 18.dp.toPx(), ox + 46.dp.toPx(), oy - 72.dp.toPx())
                    }
                    drawPath(curve, motifColor, style = stroke)
                }
                else -> Unit
            }
        }

        // Book spine on the left edge
        Box(
            modifier = Modifier
                .width(14.dp)
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.24f)),
        )
        Box(
            modifier = Modifier
                .padding(start = 14.dp)
                .width(1.dp)
                .fillMaxSize()
                .background(Color.White.copy(alpha = 0.22f)),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 28.dp, end = 20.dp, top = 18.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f)) {
                    Text(
                        text = theme.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "$totalPages ${if (totalPages == 1) "page" else "pages"}",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = Color.White.copy(alpha = 0.9f),
                )
            }

            Column {
                Text(
                    text = theme.title,
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                )
                Text(
                    text = theme.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$openPages open",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
                if (repeatedPages > 0) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.28f)) {
                        Text(
                            text = "$repeatedPages repeated",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = Color(0xFFFCA5A5),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Open →",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun SubjectNotebookReaderView(
    theme: NotebookTheme,
    allSubjectErrors: List<ErrorRecordEntity>,
    onCloseNotebook: () -> Unit,
    onAddEntry: () -> Unit,
    onEditEntry: (ErrorRecordEntity) -> Unit,
    onSetStatus: (ErrorRecordEntity, String) -> Unit,
    onRepeat: (ErrorRecordEntity) -> Unit,
    onRequestDelete: (ErrorRecordEntity) -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<String?>(null) } // null, OPEN, REVIEWED, RESOLVED
    var categoryFilter by remember { mutableStateOf<String?>(null) }

    val filtered = remember(allSubjectErrors, search, statusFilter, categoryFilter) {
        allSubjectErrors.filter { rec ->
            val effectiveStatus = if (rec.isResolved) "RESOLVED" else rec.revisionStatus.ifBlank { "OPEN" }
            val matchStatus = statusFilter == null || effectiveStatus == statusFilter
            val matchCat = categoryFilter == null || rec.category == categoryFilter
            val q = search.trim()
            val matchSearch = q.isEmpty() ||
                rec.chapterName.contains(q, true) ||
                rec.topicName.contains(q, true) ||
                rec.summary.contains(q, true) ||
                rec.studentMistake.contains(q, true) ||
                rec.correctionNote.contains(q, true) ||
                rec.questionRef.contains(q, true)
            matchStatus && matchCat && matchSearch
        }
    }

    val pagerState = rememberPagerState(pageCount = { filtered.size.coerceAtLeast(1) })

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AspirraSubTopBar(
            title = "${theme.title} Notebook",
            subtitle = "${allSubjectErrors.size} recorded · Swipe pages horizontally",
            onBack = onCloseNotebook,
        )

        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Search field
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search chapters, topics, mistakes…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = theme.primaryColor) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            // Status & Category filters
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(null to "All", "OPEN" to "Open", "REVIEWED" to "Reviewed", "RESOLVED" to "Resolved").forEach { (key, lbl) ->
                    NotebookFilterPill(lbl, statusFilter == key, theme.primaryColor) {
                        statusFilter = key
                    }
                }
                Spacer(Modifier.width(4.dp))
                ErrorCategory.entries.forEach { cat ->
                    NotebookFilterPill(cat.label.substringBefore(" "), categoryFilter == cat.name, theme.primaryColor) {
                        categoryFilter = if (categoryFilter == cat.name) null else cat.name
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        icon = Icons.Rounded.MenuBook,
                        title = if (allSubjectErrors.isEmpty()) "Fresh ${theme.title} Notebook" else "No matching pages",
                        description = if (allSubjectErrors.isEmpty()) {
                            "Log your first ${theme.title.lowercase()} mistake with chapter, explanation, and solution to build your revision deck."
                        } else {
                            "Try clearing your search or status filter."
                        },
                        actionLabel = "Add Page",
                        onAction = onAddEntry,
                    )
                }
            } else {
                // Interactive Horizontal Page-Turn Viewer
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    pageSpacing = 12.dp,
                ) { pageIndex ->
                    val record = filtered.getOrNull(pageIndex) ?: return@HorizontalPager
                    val pageOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                    ErrorNotebookPage(
                        theme = theme,
                        record = record,
                        pageNumber = pageIndex + 1,
                        totalPages = filtered.size,
                        modifier = Modifier
                            .fillMaxSize()
                            .notebookPageTurnEffect(pageOffset, reducedMotion),
                        onEdit = { onEditEntry(record) },
                        onSetStatus = { status -> onSetStatus(record, status) },
                        onRepeat = { onRepeat(record) },
                        onDelete = { onRequestDelete(record) },
                    )
                }

                // Bottom Previous / Page Count / Next navigation bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                        modifier = Modifier.testTag("notebook_prev_page"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous page")
                    }

                    Text(
                        text = "Page ${(pagerState.currentPage + 1).coerceAtMost(filtered.size)} of ${filtered.size}",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = theme.primaryColor,
                    )

                    IconButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(filtered.lastIndex))
                            }
                        },
                        enabled = pagerState.currentPage < filtered.lastIndex,
                        modifier = Modifier.testTag("notebook_next_page"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next page")
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorNotebookPage(
    theme: NotebookTheme,
    record: ErrorRecordEntity,
    pageNumber: Int,
    totalPages: Int,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit,
    onSetStatus: (String) -> Unit,
    onRepeat: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = AspirraThemeTokens.colors
    val effectiveStatus = if (record.isResolved) "RESOLVED" else record.revisionStatus.ifBlank { "OPEN" }
    val statusColor = when (effectiveStatus) {
        "RESOLVED" -> colors.success
        "REVIEWED" -> theme.primaryColor
        else -> colors.warning
    }
    val mistakeBody = record.studentMistake.ifBlank { record.summary }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // Top subject-colored notebook header stripe
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(theme.primaryColor),
            )
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = theme.primaryColor.copy(alpha = 0.14f)) {
                            Text(
                                text = runCatching { ErrorCategory.valueOf(record.category).label }.getOrDefault(record.category),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (record.category == "REPEATED") CoralError else theme.primaryColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                        Surface(shape = CircleShape, color = statusColor.copy(alpha = 0.14f)) {
                            Text(
                                text = effectiveStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Text(
                        text = "×${record.repeatCount}",
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        color = if (record.repeatCount > 1) CoralError else colors.textMuted,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Chapter, Topic & Date header
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = record.chapterName,
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = fontFamilyForText(record.chapterName)),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    val metaLine = buildString {
                        if (record.topicName.isNotBlank()) append("${record.topicName} · ")
                        append(DateUtils.formatFullDate(DateUtils.millisToEpochDay(record.createdAt)))
                        append(" · #$pageNumber/$totalPages")
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamilyForText(metaLine)),
                        color = colors.textMuted,
                    )
                }

                // Subtle ruled-paper divider
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.border.copy(alpha = 0.7f)))

                if (record.questionRef.isNotBlank()) {
                    PageSection(
                        label = "QUESTION / REFERENCE",
                        content = record.questionRef,
                        accent = colors.textMuted,
                    )
                }

                PageSection(
                    label = "WHAT WENT WRONG",
                    content = mistakeBody,
                    accent = CoralError,
                )

                if (record.correctionNote.isNotBlank()) {
                    PageSection(
                        label = "CORRECT CONCEPT & SOLUTION",
                        content = record.correctionNote,
                        accent = colors.success,
                    )
                }

                if (record.revisionSuggestion.isNotBlank()) {
                    PageSection(
                        label = "REVISION SUGGESTION",
                        content = record.revisionSuggestion,
                        accent = theme.primaryColor,
                    )
                }

                Spacer(Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.border.copy(alpha = 0.5f)))

                // Status & CRUD Action Row
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AspirraSecondaryButton(
                        text = "Reviewed",
                        icon = Icons.Rounded.Visibility,
                        onClick = { onSetStatus("REVIEWED") },
                    )
                    AspirraPrimaryButton(
                        text = if (effectiveStatus == "RESOLVED") "Reopen" else "Resolve",
                        icon = Icons.Rounded.CheckCircle,
                        onClick = { onSetStatus(if (effectiveStatus == "RESOLVED") "OPEN" else "RESOLVED") },
                    )
                    AspirraSecondaryButton(
                        text = "Repeat +1",
                        icon = Icons.Rounded.Repeat,
                        onClick = onRepeat,
                    )
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit error entry", tint = theme.primaryColor)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete error entry", tint = CoralError.copy(alpha = 0.85f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PageSection(label: String, content: String, accent: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.08f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = content,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = fontFamilyForText(content)),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun NotebookFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (selected) accent else AspirraThemeTokens.colors.border),
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else AspirraThemeTokens.colors.textMuted,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ErrorEntryEditorDialog(
    initialSubject: String,
    existing: ErrorRecordEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, String) -> Unit,
) {
    var subject by remember { mutableStateOf(existing?.subject ?: initialSubject) }
    var chapter by remember { mutableStateOf(existing?.chapterName.orEmpty()) }
    var topic by remember { mutableStateOf(existing?.topicName.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: ErrorCategory.CONCEPTUAL.name) }
    var questionRef by remember { mutableStateOf(existing?.questionRef.orEmpty()) }
    var mistake by remember { mutableStateOf(existing?.studentMistake?.ifBlank { existing.summary }.orEmpty()) }
    var solution by remember { mutableStateOf(existing?.correctionNote.orEmpty()) }
    var suggestion by remember { mutableStateOf(existing?.revisionSuggestion.orEmpty()) }
    var status by remember {
        mutableStateOf(
            when {
                existing == null -> "OPEN"
                existing.isResolved -> "RESOLVED"
                else -> existing.revisionStatus.ifBlank { "OPEN" }
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Error Page" else "Edit Error Page") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Subject.PHYSICS to PhysicsColor, Subject.CHEMISTRY to ChemistryColor, Subject.MATHEMATICS to MathColor).forEach { (s, col) ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { subject = s.name },
                            shape = RoundedCornerShape(10.dp),
                            color = if (subject == s.name) col else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    s.shortCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (subject == s.name) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ErrorCategory.entries.forEach { cat ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { category = cat.name },
                            shape = RoundedCornerShape(8.dp),
                            color = if (category == cat.name) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    cat.label.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (category == cat.name) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = questionRef, onValueChange = { questionRef = it }, label = { Text("Question / reference (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mistake, onValueChange = { mistake = it }, label = { Text("What went wrong? (English or हिन्दी)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = solution, onValueChange = { solution = it }, label = { Text("Correct concept & solution") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = suggestion, onValueChange = { suggestion = it }, label = { Text("Revision suggestion (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("OPEN" to "Open", "REVIEWED" to "Reviewed", "RESOLVED" to "Resolved").forEach { (k, lbl) ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { status = k },
                            shape = RoundedCornerShape(8.dp),
                            color = if (status == k) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (status == k) MaterialTheme.colorScheme.primary else Color.Transparent),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (status == k) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = mistake.isNotBlank(),
                onClick = { onSave(subject, chapter, topic, category, questionRef, mistake, solution, suggestion, status) },
                modifier = Modifier.testTag("error_entry_save_button"),
            ) { Text("Save Page") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
