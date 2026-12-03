package com.example.nisehaplanner.ui.examine

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nisehaplanner.R
import com.example.nisehaplanner.ui.components.GlassBox
import com.example.nisehaplanner.ui.components.SinCard
import com.example.nisehaplanner.ui.components.StaggeredEntrance
import com.example.nisehaplanner.ui.components.rememberScreenVisible
import com.example.nisehaplanner.ui.theme.LocalIsDarkTheme

data class CategoryFilter(val id: Int, val nameRes: Int)

val categories = listOf(
    CategoryFilter(0, R.string.category_all),
    CategoryFilter(1, R.string.category_ten_commandments),
    CategoryFilter(2, R.string.category_thought_word_deed),
    CategoryFilter(3, R.string.category_neighbor),
    CategoryFilter(4, R.string.category_god),
    CategoryFilter(5, R.string.category_spiritual_weakness)
)

@Composable
fun ExamineScreen(
    viewModel: ExamineViewModel,
    onProtectAction: (() -> Unit) -> Unit = { it() },
    modifier: Modifier = Modifier
) {
    val sins by viewModel.sins.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val guideScope by viewModel.guideScope.collectAsStateWithLifecycle()

    val isDark = LocalIsDarkTheme.current
    val visible = rememberScreenVisible()
    val listState = rememberLazyListState()
    var isHeaderVisible by remember { mutableStateOf(true) }
    var showFilters by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var prevIndex by remember { mutableIntStateOf(0) }
    var prevOffset by remember { mutableIntStateOf(0) }

    val hasActiveFilter = selectedCategory != 0 || guideScope != null

    LaunchedEffect(listState, searchQuery, isSearchFocused, showFilters) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                if (searchQuery.isNotEmpty() || isSearchFocused || showFilters || (index == 0 && offset < 20)) {
                    isHeaderVisible = true
                } else {
                    val isScrollingDown = index > prevIndex || (index == prevIndex && offset > prevOffset + 12)
                    val isScrollingUp = index < prevIndex || (index == prevIndex && offset < prevOffset - 12)
                    if (isScrollingDown && index >= 1) {
                        isHeaderVisible = false
                    } else if (isScrollingUp) {
                        isHeaderVisible = true
                    }
                }
                prevIndex = index
                prevOffset = offset
            }
    }

    LaunchedEffect(selectedCategory, searchQuery) {
        if (listState.firstVisibleItemIndex > 0) {
            listState.scrollToItem(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        StaggeredEntrance(visible = visible, index = 0) {
            AnimatedVisibility(
                visible = isHeaderVisible || sins.isEmpty(),
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp)
            ) {
                // Sleek Search Bar + Toggleable Filter Icon Beside It
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassBox(
                        shape = RoundedCornerShape(22.dp),
                        isHighlighted = isSearchFocused || searchQuery.isNotEmpty(),
                        accentColor = if (isSearchFocused || searchQuery.isNotEmpty()) {
                            MaterialTheme.colorScheme.secondary
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.search_placeholder),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { viewModel.onSearchQueryChanged(it) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isSearchFocused = it.isFocused }
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { viewModel.onSearchQueryChanged("") },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = stringResource(R.string.clear_search),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Filter Icon Button beside the Search Bar
                    GlassBox(
                        shape = CircleShape,
                        isHighlighted = showFilters || hasActiveFilter,
                        accentColor = if (showFilters || hasActiveFilter) {
                            MaterialTheme.colorScheme.secondary
                        } else null,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable { showFilters = !showFilters }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.category_all),
                                tint = if (showFilters || hasActiveFilter) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            if (hasActiveFilter) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 8.dp, end = 8.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                            }
                        }
                    }
                }

                // Filters hidden until Filter Icon is clicked
                AnimatedVisibility(
                    visible = showFilters,
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(170))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(categories) { cat ->
                                val isSelected = selectedCategory == cat.id
                                GlassBox(
                                    shape = RoundedCornerShape(18.dp),
                                    isHighlighted = isSelected,
                                    accentColor = if (isSelected) {
                                        MaterialTheme.colorScheme.secondary
                                    } else null,
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { viewModel.onCategorySelected(cat.id) }
                                ) {
                                    Text(
                                        text = stringResource(cat.nameRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            if (isDark) Color.White else MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        if (guideScope != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            GlassBox(
                                shape = RoundedCornerShape(14.dp),
                                isHighlighted = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.FilterList,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.checklist_scope_filtered),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    TextButton(
                                        onClick = { viewModel.clearGuideScope() },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.checklist_show_all),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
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

        // Sin List
        StaggeredEntrance(
            visible = visible,
            index = 1,
            modifier = Modifier.weight(1f)
        ) {
            if (sins.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val emptyText = if (searchQuery.isNotBlank()) {
                        stringResource(R.string.examine_search_empty, searchQuery.trim())
                    } else {
                        stringResource(R.string.examine_empty)
                    }
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (searchQuery.isNotEmpty() || selectedCategory != 0) {
                        Spacer(modifier = Modifier.height(14.dp))
                        FilledTonalButton(
                            shape = RoundedCornerShape(50),
                            onClick = {
                                viewModel.onSearchQueryChanged("")
                                viewModel.onCategorySelected(0)
                            }
                        ) {
                            Text(stringResource(R.string.clear_filters))
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
            ) {
                    items(sins, key = { it.id }) { sin ->
                        SinCard(
                            sin = sin,
                            onToggleSelect = { viewModel.toggleSinSelection(sin) },
                            onUpdateNote = { note -> viewModel.updatePersonalNote(sin.id, note) },
                            onProtectAction = onProtectAction,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
}
