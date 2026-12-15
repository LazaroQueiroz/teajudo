package app.teajudo.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.teajudo.model.instant
import app.teajudo.ui.theme.ErrorRed
import app.teajudo.ui.theme.TealDark
import java.time.Duration
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.teajudo.model.Chat
import app.teajudo.model.ChatKind
import app.teajudo.model.ReportTarget
import app.teajudo.model.shortTime
import app.teajudo.ui.components.Avatar
import app.teajudo.ui.components.Chip
import app.teajudo.ui.components.ModerationDialogs
import app.teajudo.ui.components.ModerationViewModel
import app.teajudo.ui.components.MoreMenu
import app.teajudo.ui.components.NavyButton
import app.teajudo.ui.components.SearchField
import app.teajudo.ui.components.plural
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.PaddingValues
import app.teajudo.ui.components.Status
import app.teajudo.ui.theme.Blue
import app.teajudo.ui.theme.Bubble
import app.teajudo.ui.theme.MyBubble
import app.teajudo.ui.theme.Navy
import app.teajudo.ui.theme.TextGray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(vm: ChatsViewModel, modifier: Modifier, onOpen: (String) -> Unit) {
    val ui by vm.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var onlyDirect by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(query) { vm.onQuery(query) }
    LaunchedEffect(onlyDirect) { vm.onFilter(onlyDirect) }
    LifecycleResumeEffect(vm) { vm.refresh(); onPauseOrDispose { } }
    Column(modifier) {
        SearchField(query, { query = it }, "Buscar conversas")
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Todos", !onlyDirect) { onlyDirect = false }
            Chip("Específicos", onlyDirect) { onlyDirect = true }
        }
        val empty = ui.chats.isEmpty() && ui.professionals.isEmpty()
        // Com lista na tela quem indica o carregamento é o puxar para atualizar; sem lista, o Status.
        Status(ui.loading && empty, ui.error, empty, "Nenhuma conversa encontrada.", vm::refresh)
        PullToRefreshBox(isRefreshing = ui.loading && !empty, onRefresh = vm::refresh, modifier = Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ui.chats, key = { it.id }) { chat ->
                    ChatRow(chat, onJoin = { vm.join(chat.id, onOpen) }) { onOpen(chat.id) }
                }
                if (ui.professionals.isNotEmpty()) item {
                    Text("Profissionais verificados", color = Blue, fontWeight = FontWeight.Bold)
                }
                items(ui.professionals, key = { "pro-${it.id}" }) { pro ->
                    Row(
                        Modifier.fillMaxWidth().clickable(onClickLabel = "Conversar", role = Role.Button) { vm.openDirect(pro.id, onOpen) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(pro.name)
                        Column(Modifier.padding(horizontal = 10.dp)) {
                            Text(pro.name, color = Navy, fontWeight = FontWeight.Bold)
                            Text(pro.specialty, fontSize = 12.sp, color = TextGray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatRow(chat: Chat, onJoin: () -> Unit, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp))
        .clickable(onClickLabel = "Abrir conversa", role = Role.Button, onClick = onClick).padding(10.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    val last = chat.lastMessage
    Avatar(chat.name)
    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
        Text(chat.name, color = Navy, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (last != null) Text(
            "${if (last.mine) "Você" else last.sender.name.removePrefix("Dra. ").removePrefix("Dr. ").substringBefore(" ")}: ${last.text}",
            fontSize = 12.sp, color = TextGray, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
    if (!chat.joined && chat.kind == ChatKind.GROUP) TextButton(onJoin) { Text("Entrar") }
    else Column(horizontalAlignment = Alignment.End) {
        if (last != null) Text(shortTime(last.createdAt), fontSize = 12.sp, color = TextGray)
        if (chat.unreadCount > 0) Box(
            Modifier.background(TealDark, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp)
                .semantics { contentDescription = plural(chat.unreadCount, "não lida", "não lidas") },
        ) {
            Text("${chat.unreadCount}", color = Color.White, fontSize = 12.sp)
        }
    }
}

@Composable
fun ChatScreen(vm: ChatViewModel, moderation: ModerationViewModel, modifier: Modifier, onBack: () -> Unit, onProfile: (String) -> Unit) {
    val ui by vm.state.collectAsStateWithLifecycle()
    val chat = ui.chat
    val direct = chat?.kind == ChatKind.DIRECT
    val member = chat?.joined != false
    var text by rememberSaveable { mutableStateOf("") }
    val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val list = rememberLazyListState()
    LifecycleResumeEffect(vm) { vm.refresh(); onPauseOrDispose { } }
    var seen by remember { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    // Pela última mensagem, não pelo tamanho: carregar as anteriores não pode pular para o fim.
    // Só rola na primeira carga, se a mensagem é minha ou se a pessoa já estava no fim.
    LaunchedEffect(ui.messages.lastOrNull()?.id) {
        val last = ui.messages.lastOrNull() ?: return@LaunchedEffect
        val info = list.layoutInfo
        val atEnd = (info.visibleItemsInfo.lastOrNull()?.index ?: -1) >= info.totalItemsCount - 2
        if (seen == null || last.mine || atEnd) {
            list.scrollToItem(ui.messages.size + (if (ui.older != null) 1 else 0) - 1)
        }
        seen = last.id
    }
    ModerationDialogs(moderation) { if (direct) onBack() else vm.refresh() }
    Column(modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth()
                .clickable(enabled = chat?.professionalId != null, onClickLabel = "Ver perfil", role = Role.Button) { chat?.professionalId?.let(onProfile) }
                .padding(horizontal = 8.dp, vertical = if (landscape) 0.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Blue) }
            val name = chat?.name.orEmpty()
            Avatar(name)
            Text(
                name, color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = if (landscape) 1 else 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 10.dp),
            )
            Box {
                IconButton({ menu = true }) { Icon(Icons.Filled.MoreVert, "Mais opções da conversa", tint = TextGray) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Atualizar") }, { menu = false; vm.refresh() })
                    if (chat?.kind == ChatKind.GROUP && chat.joined) {
                        DropdownMenuItem({ Text("Sair do grupo") }, { menu = false; confirmLeave = true })
                    }
                }
            }
        }
        if (confirmLeave) AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Sair do grupo?") },
            text = { Text("Você deixa de ver e enviar mensagens neste grupo. Pode entrar de novo depois.") },
            confirmButton = { TextButton({ confirmLeave = false; vm.leave(onBack) }) { Text("Sair", color = ErrorRed) } },
            dismissButton = { TextButton({ confirmLeave = false }) { Text("Cancelar") } },
        )
        if (!landscape) HorizontalDivider()
        Status(ui.loading, ui.error, member && ui.messages.isEmpty(), "Nenhuma mensagem ainda.", vm::refresh)
        if (!member) Column(Modifier.weight(1f).fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Entre no grupo para ver e enviar mensagens.", color = TextGray)
            NavyButton("Entrar no grupo", onClick = vm::join)
        } else {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), state = list, contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ui.older != null) item { TextButton(vm::loadOlder, Modifier.fillMaxWidth()) { Text("Carregar anteriores") } }
                itemsIndexed(ui.messages, key = { _, m -> m.id }) { i, msg ->
                    val next = ui.messages.getOrNull(i + 1)
                    val gap = if (next == null) null else {
                        val t = instant(msg.createdAt)
                        val n = instant(next.createdAt)
                        if (t != null && n != null) Duration.between(t, n) else null
                    }
                    // Horário só no fim de uma sequência do mesmo remetente com menos de 5 min entre as mensagens.
                    val showTime = next == null || next.sender.id != msg.sender.id || gap == null || gap >= Duration.ofMinutes(5)
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.mine) Arrangement.End else Arrangement.Start) {
                            Column(
                                Modifier.widthIn(max = this@BoxWithConstraints.maxWidth * 0.8f)
                                    .background(if (msg.mine) MyBubble else Bubble, RoundedCornerShape(12.dp)).padding(10.dp)
                                    .clearAndSetSemantics {
                                        contentDescription = (if (msg.mine) "Você" else msg.sender.name) + ": ${msg.text}, ${shortTime(msg.createdAt)}"
                                    },
                            ) {
                                if (!msg.mine && !direct) Text(msg.sender.name, color = Navy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(msg.text, fontSize = 16.sp)
                                if (showTime) Text(shortTime(msg.createdAt), fontSize = 12.sp, color = TextGray, modifier = Modifier.align(Alignment.End))
                            }
                            if (!msg.mine) MoreMenu(moderation, ReportTarget.message, msg.id, msg.sender)
                        }
                    }
                }
            }
            ui.sendError?.let { error ->
                Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(error, color = ErrorRed, modifier = Modifier.weight(1f, fill = false).semantics { liveRegion = LiveRegionMode.Polite })
                    TextButton({ vm.send(text) { text = "" } }) { Text("Tentar de novo") }
                }
            }
            Row(Modifier.padding(horizontal = 8.dp, vertical = if (landscape) 2.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
                val canSend = text.isNotBlank() && !ui.sending
                OutlinedTextField(
                    text, { text = it.take(2000) }, Modifier.weight(1f),
                    placeholder = { Text("Digite uma mensagem...") }, shape = RoundedCornerShape(24.dp), maxLines = if (landscape) 1 else 4,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (canSend) vm.send(text) { text = "" } }),
                )
                IconButton({ vm.send(text) { text = "" } }, enabled = canSend) {
                    if (ui.sending) CircularProgressIndicator(Modifier.size(24.dp).semantics { contentDescription = "Enviando" }, strokeWidth = 2.dp)
                    else Icon(Icons.AutoMirrored.Filled.Send, "Enviar", tint = if (canSend) Blue else TextGray)
                }
            }
        }
    }
}
