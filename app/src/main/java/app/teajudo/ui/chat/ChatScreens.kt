package app.teajudo.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import app.teajudo.ui.components.Status
import app.teajudo.ui.theme.Blue
import app.teajudo.ui.theme.Bubble
import app.teajudo.ui.theme.MyBubble
import app.teajudo.ui.theme.Navy
import app.teajudo.ui.theme.Teal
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
        Text("Comunidades", color = Blue, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(16.dp, 8.dp))
        Status(ui.loading, ui.error, ui.chats.isEmpty() && ui.professionals.isEmpty(), "Nenhuma conversa encontrada.", vm::refresh)
        PullToRefreshBox(isRefreshing = false, onRefresh = vm::refresh, modifier = Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ui.chats, key = { it.id }) { chat ->
                    ChatRow(chat, onJoin = { vm.join(chat.id, onOpen) }) { onOpen(chat.id) }
                }
                if (ui.professionals.isNotEmpty()) item {
                    Text("Profissionais verificados", color = Blue, fontWeight = FontWeight.Bold)
                }
                items(ui.professionals, key = { "pro-${it.id}" }) { pro ->
                    Row(
                        Modifier.fillMaxWidth().clickable(onClickLabel = "Conversar") { vm.openDirect(pro.id, onOpen) }.padding(10.dp),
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
        .clickable(onClick = onClick).padding(10.dp),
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
        if (last != null) Text(shortTime(last.createdAt), fontSize = 11.sp, color = TextGray)
        if (chat.unreadCount > 0) Box(Modifier.background(Teal, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp)) {
            Text("${chat.unreadCount}", color = Color.White, fontSize = 11.sp)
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
    val list = rememberLazyListState()
    LifecycleResumeEffect(vm) { vm.refresh(); onPauseOrDispose { } }
    // A altura muda a cada quadro da animação: a última rolagem acontece com o teclado já aberto.
    val keyboard = WindowInsets.ime.getBottom(LocalDensity.current)
    // Pela última mensagem, não pelo tamanho: carregar as anteriores não pode pular para o fim.
    LaunchedEffect(ui.messages.lastOrNull()?.id, keyboard) {
        if (ui.messages.isNotEmpty()) list.scrollToItem(list.layoutInfo.totalItemsCount.coerceAtLeast(ui.messages.size))
    }
    ModerationDialogs(moderation) { if (direct) onBack() else vm.refresh() }
    Column(modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = chat?.professionalId != null) { chat?.professionalId?.let(onProfile) }.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Blue) }
            val name = chat?.name.orEmpty()
            Avatar(name)
            Text(name, color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
            TextButton(vm::refresh) { Text("Atualizar") }
            if (chat?.kind == ChatKind.GROUP && chat.joined) TextButton({ vm.leave(onBack) }) { Text("Sair do grupo") }
        }
        HorizontalDivider()
        Status(ui.loading, ui.error, member && ui.messages.isEmpty(), "Nenhuma mensagem ainda.", vm::refresh)
        if (!member) Column(Modifier.weight(1f).fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Entre no grupo para ver e enviar mensagens.", color = TextGray)
            NavyButton("Entrar no grupo", onClick = vm::join)
        } else {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), state = list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ui.older != null) item { TextButton(vm::loadOlder, Modifier.fillMaxWidth()) { Text("Carregar anteriores") } }
                items(ui.messages, key = { it.id }) { msg ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.mine) Arrangement.End else Arrangement.Start) {
                        Column(
                            Modifier.widthIn(max = 280.dp)
                                .background(if (msg.mine) MyBubble else Bubble, RoundedCornerShape(12.dp)).padding(10.dp),
                        ) {
                            if (!msg.mine && !direct) Text(msg.sender.name, color = Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(msg.text, fontSize = 14.sp)
                            Text(shortTime(msg.createdAt), fontSize = 10.sp, color = TextGray, modifier = Modifier.align(Alignment.End))
                        }
                        if (!msg.mine) MoreMenu(moderation, ReportTarget.message, msg.id, msg.sender)
                    }
                }
            }
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    text, { text = it.take(2000) }, Modifier.weight(1f),
                    placeholder = { Text("Digite uma mensagem...") }, shape = RoundedCornerShape(24.dp), maxLines = 4,
                )
                IconButton({ vm.send(text) { text = "" } }, enabled = !ui.sending) {
                    Icon(Icons.AutoMirrored.Filled.Send, "Enviar", tint = Blue)
                }
            }
        }
    }
}
