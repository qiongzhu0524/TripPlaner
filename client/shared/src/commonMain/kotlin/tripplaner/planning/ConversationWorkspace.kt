package tripplaner.planning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class ConversationMessage(val role: String, val content: String)

@Composable
internal fun ConversationWorkspace(baseUrl: String) {
    val api = remember(baseUrl) { ConversationApi(baseUrl) }
    DisposableEffect(api) { onDispose { api.close() } }

    val messages = remember { mutableStateListOf<ConversationMessage>() }
    var input by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var failure by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    fun submit(text: String, deepResearch: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty() || sending) return
        val history = messages.filter { it.content.isNotBlank() }
            .map { ConversationTurn(it.role, it.content) }
        messages.add(ConversationMessage("user", clean))
        val assistantIndex = messages.size
        messages.add(ConversationMessage("assistant", ""))
        input = ""
        failure = null
        sending = true
        scope.launch {
            try {
                api.send(
                    message = clean,
                    history = history,
                    deepResearch = deepResearch,
                    onText = { delta ->
                        if (assistantIndex < messages.size) {
                            messages[assistantIndex] = messages[assistantIndex].copy(
                                content = messages[assistantIndex].content + delta,
                            )
                        }
                    },
                    onStatus = { status = it },
                )
            } catch (e: ConversationFailure) {
                failure = e.message ?: "发送失败，请重试。"
            } finally {
                if (assistantIndex < messages.size && messages[assistantIndex].content.isBlank()) {
                    messages.removeAt(assistantIndex)
                }
                sending = false
                status = null
            }
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length, status) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 20.dp)) {
            Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Text("TripPlaner", style = MaterialTheme.typography.titleLarge)
                Text("先聊聊想怎么出去玩", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (messages.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Text("这次想怎么出去走走？", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "可以只说一个大概想法。我们先一起找方向，等你对某个方向感兴趣，再查具体地点。",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Suggestion("我和女朋友周末想出去玩") { submit(it) }
                            Suggestion("最近有点累，想找个轻松的地方") { submit(it) }
                            Suggestion("帮我找杭州周边适合散心的地方") { submit(it, true) }
                        }
                    }
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    itemsIndexed(messages) { _, message ->
                        MessageBubble(message, isStreaming = sending && message == messages.lastOrNull() && message.role == "assistant")
                    }
                    if (status != null) {
                        item {
                            Text(status!!, Modifier.widthIn(max = 720.dp).fillMaxWidth(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            failure?.let {
                Text(it, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error)
            }

            if (messages.isNotEmpty() && !sending) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = { submit("这个方向不错，沿着它继续聊。") }) {
                        Text("沿这个方向")
                    }
                    OutlinedButton(onClick = { submit("换一批不同的旅行方向。") }) {
                        Text("换一批")
                    }
                    OutlinedButton(onClick = {
                        submit("请结合刚才的对话，深入搜索具体地点，并核实可确认的信息。", true)
                    }) {
                        Text("深入搜索")
                    }
                }
            }

            Composer(
                value = input,
                onValueChange = { input = it },
                enabled = !sending,
                onSend = { submit(input) },
                onDeepSearch = { submit(input.ifBlank { "请结合我们刚才的对话，深入搜索具体地点，并核实地点信息。" }, true) },
            )
            Text(
                "原型会话暂存在当前窗口；关闭窗口后不会保留。具体地点查询使用现有地图服务。",
                Modifier.align(Alignment.CenterHorizontally).padding(top = 7.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Suggestion(label: String, onClick: (String) -> Unit) {
    OutlinedButton(onClick = { onClick(label) }, modifier = Modifier.fillMaxWidth()) {
        Text(label, Modifier.fillMaxWidth())
    }
}

@Composable
private fun MessageBubble(message: ConversationMessage, isStreaming: Boolean) {
    val isUser = message.role == "user"
    Row(
        Modifier.widthIn(max = 760.dp).fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Card(
            modifier = Modifier.widthIn(max = 660.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        ) {
            Text(
                text = message.content.ifBlank { if (isStreaming) "…" else "" },
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun Composer(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    onSend: () -> Unit,
    onDeepSearch: () -> Unit,
) {
    Card(
        Modifier.fillMaxWidth().widthIn(max = 800.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().height(74.dp).padding(8.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) Text("说说你的想法，也可以补充预算、出发地或偏好…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        inner()
                    }
                },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onDeepSearch, enabled = enabled) { Text("深入搜索") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = onSend, enabled = enabled && value.isNotBlank()) { Text("发送") }
            }
        }
    }
}
