package edu.hitsz.aircraftwar.network

import java.io.BufferedWriter
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

internal enum class BattleOutcome { WIN, LOSE, DRAW }

internal sealed interface BattleState {
    data object Connecting : BattleState
    data object Waiting : BattleState

    data class Match(
        val difficulty: Int,
        val yourScore: Int,
        val opponentName: String,
        val opponentScore: Int,
        val opponentDead: Boolean,
        val outcome: BattleOutcome? = null
    ) : BattleState

    data class Disconnected(val message: String) : BattleState
}

internal class BattleClient(private val endpoint: NetworkEndpoint, private val name: String) {
    private data class Progress(val score: Int, val dead: Boolean)

    private val socket = Socket()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val outgoing = Channel<Progress>(Channel.CONFLATED)
    private val mutableState = MutableStateFlow<BattleState>(BattleState.Connecting)
    val state = mutableState.asStateFlow()

    fun connect() {
        scope.launch {
            try {
                communicate()
                val status = mutableState.value
                if (status !is BattleState.Disconnected && (status as? BattleState.Match)?.outcome == null) {
                    mutableState.value = BattleState.Disconnected("与服务器断开连接。")
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val status = mutableState.value
                if (status !is BattleState.Disconnected && (status as? BattleState.Match)?.outcome == null) {
                    mutableState.value = BattleState.Disconnected(
                        if (status == BattleState.Connecting) "无法连接，请检查服务器地址和端口。"
                        else "对战连接中断。"
                    )
                }
            } finally {
                outgoing.close()
                closeSocket()
            }
        }
    }

    fun report(score: Int, dead: Boolean) {
        outgoing.trySend(Progress(score, dead))
    }

    fun close() {
        scope.cancel()
        outgoing.close()
        closeSocket()
    }

    private suspend fun communicate() = coroutineScope {
        socket.connect(InetSocketAddress(endpoint.host, endpoint.battlePort), 5_000)
        socket.keepAlive = true
        socket.tcpNoDelay = true
        socket.soTimeout = 7_000
        val writer = socket.getOutputStream().bufferedWriter(Charsets.UTF_8)
        val reader = socket.getInputStream().bufferedReader(Charsets.UTF_8)
        writer.send(JSONObject().put("type", "JOIN").put("name", networkName(name)))

        val sender = launch {
            for (progress in outgoing) {
                writer.send(
                    JSONObject().put("type", if (progress.dead) "DEAD" else "SCORE")
                        .put("score", progress.score)
                )
            }
        }
        try {
            while (true) {
                val frame = reader.readLine() ?: break
                val data = JSONObject(frame)
                when (val type = data.getString("type")) {
                    "WAIT" -> {
                        socket.soTimeout = 0
                        mutableState.value = BattleState.Waiting
                    }
                    "START", "UPDATE", "FINISH" -> {
                        socket.soTimeout = 0
                        mutableState.value = BattleState.Match(
                            difficulty = data.getInt("difficulty"),
                            yourScore = data.getInt("yourScore"),
                            opponentName = data.getString("opponentName"),
                            opponentScore = data.getInt("opponentScore"),
                            opponentDead = data.getBoolean("opponentDead"),
                            outcome = if (type == "FINISH") BattleOutcome.valueOf(data.getString("outcome")) else null
                        )
                        if (type == "FINISH") break
                    }
                    "CANCELLED" -> {
                        mutableState.value = BattleState.Disconnected("对手已离开，对战已取消。")
                        break
                    }
                }
            }
        } finally {
            sender.cancel()
            closeSocket()
        }
    }

    private fun closeSocket() {
        try {
            socket.close()
        } catch (_: IOException) {
            // A closed socket has no further events to deliver.
        }
    }

    private fun BufferedWriter.send(data: JSONObject) {
        write(data.toString())
        newLine()
        flush()
    }
}
