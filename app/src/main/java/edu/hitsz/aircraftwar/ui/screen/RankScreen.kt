package edu.hitsz.aircraftwar.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.hitsz.aircraftwar.data.dao.GradeDao
import edu.hitsz.aircraftwar.data.model.GradeRecord
import edu.hitsz.aircraftwar.model.CustomGameConfig
import edu.hitsz.aircraftwar.model.DifficultyRepository
import edu.hitsz.aircraftwar.ui.theme.MonoPalette
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun RankScreen(
    gradeDao: GradeDao,
    initialDifficultyFilter: Int? = null,
    onBackHome: () -> Unit
) {
    var selectedFilter by remember(initialDifficultyFilter) { mutableStateOf(initialDifficultyFilter) }
    var records by remember(selectedFilter) { mutableStateOf(gradeDao.getAllGrades(selectedFilter)) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    val filters = remember {
        listOf(null) + DifficultyRepository.configs.map { it.level } + CustomGameConfig.RANK_DIFFICULTY
    }

    fun refresh() {
        records = gradeDao.getAllGrades(selectedFilter)
    }

    BackHandler(onBack = onBackHome)

    Box(
        modifier = Modifier.fillMaxSize().background(MonoPalette.PaperWhite).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedIconButton(onClick = onBackHome, border = MonoBorder) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回首页")
                }
                Spacer(Modifier.weight(1f))
                OutlinedIconButton(onClick = { showAddDialog = true }, border = MonoBorder) {
                    Icon(Icons.Default.Add, contentDescription = "添加成绩")
                }
                OutlinedIconButton(onClick = { showClearDialog = true }, border = MonoBorder) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "清空全部成绩")
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("排行榜", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(8.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                state = rememberLazyListState(
                    initialFirstVisibleItemIndex = filters.indexOf(initialDifficultyFilter).coerceAtLeast(0)
                ),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(filters, key = { it ?: 0 }) { difficulty ->
                    FilterChip(
                        selected = selectedFilter == difficulty,
                        onClick = { selectedFilter = difficulty },
                        label = { Text(difficulty?.let(::rankDifficultyLabel) ?: "全部") },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MonoPalette.PureWhite,
                            selectedContainerColor = MonoPalette.InkBlack,
                            selectedLabelColor = MonoPalette.PureWhite
                        ),
                        border = if (selectedFilter == difficulty) null else MonoBorder
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (records.isEmpty()) {
                EmptyLeaderboard(Modifier.fillMaxWidth())
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(records, key = { _, record -> record.id }) { index, record ->
                        RankRowCard(
                            rank = index + 1,
                            record = record,
                            onDelete = {
                                gradeDao.deleteGrade(record.id)
                                refresh()
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                    item { Spacer(Modifier.height(6.dp)) }
                }
            }
        }
    }

    if (showAddDialog) {
        AddRecordDialog(
            defaultDifficulty = selectedFilter ?: 2,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, score, difficulty ->
                val now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                gradeDao.addGrade(name, score, difficulty, now)
                showAddDialog = false
                refresh()
            }
        )
    }
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("清空排行榜？") },
            text = { Text("所有难度的本地成绩都会被删除。") },
            confirmButton = {
                Button(onClick = {
                    gradeDao.clearAll()
                    refresh()
                    showClearDialog = false
                }) { Text("清空成绩") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("取消") }
            }
        )
    }
}

private fun rankDifficultyLabel(level: Int): String =
    if (level == CustomGameConfig.RANK_DIFFICULTY) "自定义" else "LV.$level"

@Composable
private fun EmptyLeaderboard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        border = MonoBorder
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(52.dp).background(MonoPalette.SubtleGray, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null)
            }
            Text("暂无成绩", style = MaterialTheme.typography.titleMedium)
            Text(
                "完成一局游戏，或手动添加成绩。",
                color = MonoPalette.MutedGray,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RankRowCard(
    rank: Int,
    record: GradeRecord,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTop = rank == 1
    val mainColor = if (isTop) MonoPalette.PureWhite else MonoPalette.InkBlack
    val detailColor = if (isTop) MonoPalette.BorderGray else MonoPalette.MutedGray

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (isTop) MonoPalette.InkBlack else MonoPalette.PureWhite,
        contentColor = mainColor,
        border = if (isTop) null else MonoBorder
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 36.dp)
                    .background(
                        if (isTop) MonoPalette.Charcoal else MonoPalette.SubtleGray,
                        CircleShape
                    )
                    .padding(horizontal = 7.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(rank.toString(), style = MaterialTheme.typography.labelMedium)
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = record.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${rankDifficultyLabel(record.difficulty)} · ${record.time}",
                    color = detailColor,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Text(
                text = record.score.toString(),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "删除 ${record.name} 的成绩",
                    modifier = Modifier.size(18.dp),
                    tint = detailColor
                )
            }
        }
    }
}

@Composable
private fun AddRecordDialog(
    defaultDifficulty: Int,
    onDismiss: () -> Unit,
    onConfirm: (name: String, score: Int, difficulty: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var scoreText by remember { mutableStateOf("") }
    var difficultyText by remember { mutableStateOf(defaultDifficulty.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加成绩") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("飞行员代号") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = monoFieldColors()
                )
                OutlinedTextField(
                    value = scoreText,
                    onValueChange = { scoreText = it.filter(Char::isDigit) },
                    label = { Text("分数") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = monoFieldColors()
                )
                OutlinedTextField(
                    value = difficultyText,
                    onValueChange = { difficultyText = it.filter(Char::isDigit) },
                    label = { Text("难度（1–5，6 为自定义）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = monoFieldColors()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val score = scoreText.toIntOrNull() ?: 0
                val difficulty = (difficultyText.toIntOrNull() ?: defaultDifficulty)
                    .coerceIn(1, CustomGameConfig.RANK_DIFFICULTY)
                onConfirm(name.ifBlank { "Player" }, score, difficulty)
            }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
