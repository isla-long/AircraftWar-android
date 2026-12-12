package edu.hitsz.aircraftwar.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import edu.hitsz.aircraftwar.data.model.GradeRecord
import edu.hitsz.aircraftwar.network.BattleClient
import edu.hitsz.aircraftwar.network.BattleState
import edu.hitsz.aircraftwar.network.CloudRankClient
import edu.hitsz.aircraftwar.network.CloudSubmission
import edu.hitsz.aircraftwar.network.NetworkEndpoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import edu.hitsz.aircraftwar.ui.theme.MonoPalette

@Composable
internal fun OnlineLobbyScreen(
    endpoint: NetworkEndpoint,
    onBattle: (NetworkEndpoint) -> Unit,
    onCloudRank: (NetworkEndpoint) -> Unit,
    onBack: () -> Unit
) {
    var host by rememberSaveable { mutableStateOf(endpoint.host) }
    var battlePort by rememberSaveable { mutableStateOf(endpoint.battlePort.toString()) }
    var httpPort by rememberSaveable { mutableStateOf(endpoint.httpPort.toString()) }
    var invalid by rememberSaveable { mutableStateOf(false) }

    fun open(action: (NetworkEndpoint) -> Unit) {
        val address = NetworkEndpoint.parse(host, battlePort, httpPort)
        if (address == null) invalid = true else action(address)
    }

    OnlinePage("联机大厅", onBack) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(shape = MaterialTheme.shapes.large, color = MonoPalette.PureWhite, border = MonoBorder) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("服务器设置", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = host,
                        onValueChange = {
                            host = it
                            invalid = false
                        },
                        label = { Text("服务器地址") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        shape = MaterialTheme.shapes.medium,
                        colors = monoFieldColors()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PortField(battlePort, "对战端口", {
                            battlePort = it
                            invalid = false
                        }, Modifier.weight(1f))
                        PortField(httpPort, "云榜端口", {
                            httpPort = it
                            invalid = false
                        }, Modifier.weight(1f))
                    }
                    Text(
                        if (invalid) "请输入有效的地址与端口（1–65535）。"
                        else "模拟器可用 10.0.2.2，真机填写服务器的局域网 IP。",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (invalid) MonoPalette.InkBlack else MonoPalette.MutedGray
                    )
                }
            }

            MonoActionButton(
                onClick = { open(onBattle) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("开始双人匹配") }
            OutlinedButton(
                onClick = { open(onCloudRank) },
                modifier = Modifier.fillMaxWidth(),
                border = MonoBorder
            ) { Text("云排行榜") }
        }
    }
}

@Composable
private fun PortField(value: String, label: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(5)) },
        label = { Text(label) },
        singleLine = true,
        modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = MaterialTheme.shapes.medium,
        colors = monoFieldColors()
    )
}

@Composable
internal fun BattleSessionScreen(
    endpoint: NetworkEndpoint,
    name: String,
    onExit: () -> Unit,
    play: @Composable (BattleState.Match, (Int, Boolean) -> Unit) -> Unit
) {
    var attempt by remember { mutableIntStateOf(0) }
    val client = remember(endpoint, name, attempt) { BattleClient(endpoint, name) }
    val state by client.state.collectAsStateWithLifecycle()
    DisposableEffect(client) {
        client.connect()
        onDispose(client::close)
    }

    when (val status = state) {
        is BattleState.Match -> play(status, client::report)
        else -> {
            BackHandler(onBack = onExit)
            Box(
                modifier = Modifier.fillMaxSize().background(MonoPalette.InkBlack).safeDrawingPadding(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 430.dp).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (status !is BattleState.Disconnected) {
                        CircularProgressIndicator(color = MonoPalette.PureWhite)
                    }
                    val title = when (status) {
                        BattleState.Connecting -> "正在连接"
                        BattleState.Waiting -> "等待另一位玩家"
                        is BattleState.Disconnected -> status.message
                        else -> error("Unexpected battle state")
                    }
                    Text(
                        title,
                        color = MonoPalette.PureWhite,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    if (status is BattleState.Disconnected) {
                        GameAction("重新匹配") { attempt++ }
                    }
                    GameAction(if (status is BattleState.Disconnected) "返回联机大厅" else "取消匹配", onExit)
                }
            }
        }
    }
}

@Composable
internal fun CloudRankScreen(
    endpoint: NetworkEndpoint,
    submission: CloudSubmission?,
    onBack: () -> Unit
) {
    val client = remember(endpoint) { CloudRankClient(endpoint) }
    val scope = rememberCoroutineScope()
    var ranking by remember(client) { mutableStateOf<List<GradeRecord>>(emptyList()) }
    var refreshCount by remember(client) { mutableIntStateOf(0) }
    var loading by remember(client) { mutableStateOf(true) }
    var error by remember(client) { mutableStateOf<String?>(null) }
    var sending by remember(client, submission) { mutableStateOf(false) }
    var uploaded by rememberSaveable(submission?.id) { mutableStateOf(false) }
    var uploadError by remember(client, submission) { mutableStateOf(false) }

    LaunchedEffect(client, refreshCount) {
        loading = true
        error = null
        try {
            ranking = client.ranks()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            error = "无法加载云排行榜，请检查服务器地址与连接。"
        } finally {
            loading = false
        }
    }

    OnlinePage(
        title = "云排行榜",
        onBack = onBack,
        headerAction = {
            OutlinedIconButton(onClick = { refreshCount++ }, enabled = !loading, border = MonoBorder) {
                Icon(Icons.Default.Refresh, contentDescription = "刷新云排行榜")
            }
        }
    ) {
        if (submission != null) {
            Surface(shape = MaterialTheme.shapes.large, color = MonoPalette.PureWhite, border = MonoBorder) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (uploaded) "成绩已上传" else "${submission.name} · ${submission.score} 分",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (!uploaded) {
                        if (uploadError) Text("上传失败，可以重试。", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(
                            onClick = {
                                sending = true
                                uploadError = false
                                scope.launch {
                                    try {
                                        client.submit(submission)
                                        uploaded = true
                                        refreshCount++
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        uploadError = true
                                    } finally {
                                        sending = false
                                    }
                                }
                            },
                            enabled = !sending,
                            border = MonoBorder
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (sending) "正在上传" else "上传成绩")
                        }
                    }
                }
            }
        }

        when {
            error != null -> Text(error.orEmpty(), style = MaterialTheme.typography.bodyMedium)
            loading && ranking.isEmpty() -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            ranking.isEmpty() -> Text("云榜暂无成绩。", style = MaterialTheme.typography.bodyMedium)
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(ranking, key = { _, row -> row.id }) { index, row ->
                RankRowCard(index + 1, row)
            }
        }
    }
}

@Composable
private fun OnlinePage(
    title: String,
    onBack: () -> Unit,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(onBack = onBack)
    Box(
        modifier = Modifier.fillMaxSize().background(MonoPalette.PaperWhite).safeDrawingPadding().imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedIconButton(onClick = onBack, border = MonoBorder) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
                headerAction?.invoke()
            }
            Text(title, style = MaterialTheme.typography.headlineLarge)
            content()
        }
    }
}
