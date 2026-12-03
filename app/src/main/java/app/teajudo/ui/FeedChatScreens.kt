package app.teajudo.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.teajudo.data.Chat
import app.teajudo.data.Post
import app.teajudo.data.TeaRepository

@Composable
fun FeedScreen(repo: TeaRepository, modifier: Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    Column(modifier) {
        SearchField(query, { query = it }, "Pesquise por profissionais, temas, grupos...")
        LazyColumn {
            items(repo.searchPosts(query), key = { it.id }) { post ->
                PostCard(post, onLike = { repo.toggleLike(post.id) }, onSave = { repo.toggleSave(post.id) })
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun PostCard(post: Post, onLike: () -> Unit, onSave: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(post.author, 32.dp)
            Column(Modifier.padding(start = 8.dp)) {
                Text(post.author, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(post.authorRole, fontSize = 11.sp, color = Color.Gray)
            }
        }
        Text(post.title, color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
        Text(post.body, fontSize = 14.sp)
        ImagePlaceholder(post.title, Modifier.fillMaxWidth().height(160.dp).padding(top = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onLike) {
                Icon(
                    if (post.liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    if (post.liked) "Descurtir" else "Curtir", tint = if (post.liked) Red else Color.Gray,
                )
            }
            Text("${post.likes}", fontSize = 13.sp)
            IconButton({
                val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, "${post.title} — ${post.author}, no TEAjudo")
                context.startActivity(Intent.createChooser(send, "Compartilhar"))
            }) { Icon(Icons.Filled.Share, "Compartilhar", tint = Color.Gray) }
            IconButton(onSave) {
                Icon(Icons.Filled.Star, if (post.saved) "Remover dos salvos" else "Salvar", tint = if (post.saved) Yellow else Color.Gray)
            }
        }
    }
}

@Composable
fun ChatsScreen(repo: TeaRepository, modifier: Modifier, onOpen: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var especificos by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        SearchField(query, { query = it }, "Pesquise por profissionais, grupos...")
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Todos", !especificos) { especificos = false }
            Chip("Específicos", especificos) { especificos = true }
        }
        Text("Comunidades", color = Blue, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(16.dp, 8.dp))
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(repo.searchChats(query, especificos), key = { it.id }) { ChatRow(it) { onOpen(it.id) } }
        }
    }
}

@Composable
private fun ChatRow(chat: Chat, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp))
        .clickable(onClick = onClick).padding(10.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    val last = chat.messages.lastOrNull()
    Avatar(chat.name)
    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
        Text(chat.name, color = Navy, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (last != null) Text(
            "${if (last.mine) "Você" else last.author.substringBefore(" ")}: ${last.text}",
            fontSize = 12.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
    Column(horizontalAlignment = Alignment.End) {
        if (last != null) Text(last.time, fontSize = 11.sp, color = Color.Gray)
        if (chat.unread > 0) Box(Modifier.background(Teal, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp)) {
            Text("${chat.unread}", color = Color.White, fontSize = 11.sp)
        }
    }
}

@Composable
fun ChatScreen(repo: TeaRepository, chatId: Int, modifier: Modifier, onBack: () -> Unit, onProfile: (Int) -> Unit) {
    val chat = repo.chat(chatId) ?: return
    var text by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(chatId) { repo.openChat(chatId) }
    LaunchedEffect(chat.messages.size) { list.animateScrollToItem(chat.messages.lastIndex.coerceAtLeast(0)) }
    Column(modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = chat.professionalId != null) { chat.professionalId?.let(onProfile) }.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Blue) }
            Avatar(chat.name)
            Text(chat.name, color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(start = 10.dp))
        }
        HorizontalDivider()
        LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), state = list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(chat.messages) { msg ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.mine) Arrangement.End else Arrangement.Start) {
                    Column(
                        Modifier.widthIn(max = 280.dp)
                            .background(if (msg.mine) MyBubble else Bubble, RoundedCornerShape(12.dp)).padding(10.dp),
                    ) {
                        if (!msg.mine && !chat.especifico) Text(msg.author, color = Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(msg.text, fontSize = 14.sp)
                        Text(msg.time, fontSize = 10.sp, color = Color.Gray, modifier = Modifier.align(Alignment.End))
                    }
                }
            }
        }
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                text, { text = it }, Modifier.weight(1f),
                placeholder = { Text("Digite uma mensagem...") }, shape = RoundedCornerShape(24.dp), maxLines = 4,
            )
            IconButton({ if (repo.send(chatId, text)) text = "" }) { Icon(Icons.AutoMirrored.Filled.Send, "Enviar", tint = Blue) }
        }
    }
}
