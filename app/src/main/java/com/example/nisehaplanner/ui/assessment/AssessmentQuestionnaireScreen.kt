package com.example.nisehaplanner.ui.assessment

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nisehaplanner.R
import com.example.nisehaplanner.data.bible.BibleVersesCatalog
import com.example.nisehaplanner.data.preferences.AppLanguage
import com.example.nisehaplanner.ui.components.GlassCard
import com.example.nisehaplanner.ui.components.PersonalNoteDialog
import com.example.nisehaplanner.ui.components.QuoteCard
import com.example.nisehaplanner.ui.components.StaggeredEntrance
import com.example.nisehaplanner.ui.components.rememberScreenVisible
import com.example.nisehaplanner.ui.theme.LocalIsDarkTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssessmentQuestionnaireScreen(
    viewModel: SelfAssessmentViewModel,
    appLanguage: AppLanguage = AppLanguage.AMHARIC,
    onFinishAssessment: () -> Unit,
    onProtectAction: (() -> Unit) -> Unit = { it() },
    modifier: Modifier = Modifier
) {
    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentQuestionIndex.collectAsStateWithLifecycle()
    val reviewedIds by viewModel.reviewedIds.collectAsStateWithLifecycle()

    if (questions.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.examine_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val safeIndex = currentIndex.coerceIn(0, questions.lastIndex)
    val currentSin = questions[safeIndex]
    val totalCount = questions.size
    val isLastQuestion = safeIndex == questions.lastIndex
    val isDark = LocalIsDarkTheme.current
    val haptics = LocalHapticFeedback.current
    val visible = rememberScreenVisible()

    var showNoteDialog by remember(currentSin.id) { mutableStateOf(false) }
    var selectedRefLabel by remember(currentSin.id) { mutableStateOf<String?>(null) }
    var movingForward by remember { mutableStateOf(true) }

    if (showNoteDialog) {
        PersonalNoteDialog(
            initialNote = currentSin.personalNote,
            sinTitle = currentSin.titleAm,
            onDismiss = { showNoteDialog = false },
            onSave = { note -> viewModel.updatePersonalNote(currentSin.id, note) }
        )
    }

    val partTitle = when (currentSin.questionnairePart) {
        1 -> stringResource(R.string.part_1_title)
        2 -> stringResource(R.string.part_2_title)
        else -> stringResource(R.string.part_3_title)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (safeIndex + 1f) / totalCount.toFloat(),
        animationSpec = tween(250),
        label = "questionnaire_progress"
    )

    val isRepentingSelected = currentSin.isSelected
    val isRighteousSelected = !currentSin.isSelected && (currentSin.id in reviewedIds)

    val righteousAccent = if (isDark) Color(0xFF4CD4B8) else Color(0xFF0E7C6B)
    val repentingAccent = if (isDark) Color(0xFFE68A73) else Color(0xFFB3432F)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Scrollable Question Body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 14.dp, bottom = 14.dp)
        ) {
            // Top Category & Progress Row
            StaggeredEntrance(visible = visible, index = 0) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.category_prefix, partTitle),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = stringResource(R.string.question_progress, safeIndex + 1, totalCount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    if (currentSin.relatedCommandmentAm.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentSin.relatedCommandmentAm,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Central Question Card (animates only when moving between questions, not on decision clicks)
            StaggeredEntrance(visible = visible, index = 1) {
                AnimatedContent(
                targetState = currentSin.id,
                transitionSpec = {
                    val direction = if (movingForward) 1 else -1
                    (slideInHorizontally(tween(240)) { width -> (width * 0.25f * direction).toInt() } +
                        fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(180)) { width -> -(width * 0.18f * direction).toInt() } +
                            fadeOut(tween(150)))
                },
                label = "question_card_transition"
            ) { targetSinId ->
                val sin = questions.firstOrNull { it.id == targetSinId } ?: currentSin
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    isHighlighted = true
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = sin.reflectionQuestionAm,
                            style = MaterialTheme.typography.titleMedium.copy(lineHeight = 1.6.em),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = stringResource(R.string.summarized_as),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = sin.titleAm,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        if (sin.personalNote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "${stringResource(R.string.personal_note)}፡ ${sin.personalNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        TextButton(
                            onClick = { onProtectAction { showNoteDialog = true } },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(
                                imageVector = if (sin.personalNote.isNotBlank()) Icons.Rounded.Edit else Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (sin.personalNote.isNotBlank()) {
                                    stringResource(R.string.edit_note)
                                } else {
                                    stringResource(R.string.add_note)
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Decision Cards: Righteous vs Repenting
            StaggeredEntrance(visible = visible, index = 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DecisionCard(
                        prefix = stringResource(R.string.decision_righteous_prefix),
                        label = stringResource(R.string.decision_righteous_label),
                        isSelected = isRighteousSelected,
                        accentColor = righteousAccent,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.markRighteous(currentSin)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    DecisionCard(
                        prefix = stringResource(R.string.decision_repenting_prefix),
                        label = stringResource(R.string.decision_repenting_label),
                        isSelected = isRepentingSelected,
                        accentColor = repentingAccent,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onProtectAction { viewModel.markRepenting(currentSin) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Biblical References Section
            val references = buildList {
                if (currentSin.verseReferenceAm.isNotBlank()) {
                    add(currentSin.verseReferenceAm.trim())
                }
                currentSin.extraReferencesAm
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .forEach { add(it) }
            }.distinct()

            if (references.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.biblical_references),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.tap_reference_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    references.forEach { ref ->
                        val isRefActive = selectedRefLabel == ref
                        Text(
                            text = ref,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = TextDecoration.Underline
                            ),
                            fontWeight = if (isRefActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isRefActive) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier
                                .clickable {
                                    selectedRefLabel = if (isRefActive) null else ref
                                }
                                .padding(vertical = 4.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = selectedRefLabel != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val activeRef = selectedRefLabel ?: currentSin.verseReferenceAm
                    val activeVerseText = BibleVersesCatalog.resolveVerseText(activeRef, currentSin, appLanguage)
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        if (activeVerseText.isNotBlank()) {
                            AnimatedContent(
                                targetState = Pair(activeRef, activeVerseText),
                                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                                label = "verse_content_transition"
                            ) { (refLabel, verseBody) ->
                                QuoteCard(
                                    verseTextAm = verseBody,
                                    verseReferenceAm = refLabel
                                )
                            }
                        }
                        if (currentSin.explanationAm.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = currentSin.explanationAm,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Bottom Previous / Next-Submit Row
        StaggeredEntrance(visible = visible, index = 3) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            movingForward = false
                            viewModel.previousQuestion()
                        },
                        enabled = safeIndex > 0,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_previous),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            if (isLastQuestion) {
                                onProtectAction { onFinishAssessment() }
                            } else {
                                movingForward = true
                                viewModel.nextQuestion()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Text(
                            text = if (isLastQuestion) {
                                stringResource(R.string.action_submit)
                            } else {
                                stringResource(R.string.action_next)
                            },
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isLastQuestion) {
                                Icons.Rounded.TaskAlt
                            } else {
                                Icons.AutoMirrored.Rounded.ArrowForward
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DecisionCard(
    prefix: String,
    label: String,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.02f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "decision_card_scale"
    )

    GlassCard(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        isHighlighted = isSelected,
        accentColor = if (isSelected) accentColor else null,
        borderWidth = if (isSelected) 1.5.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = prefix,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
