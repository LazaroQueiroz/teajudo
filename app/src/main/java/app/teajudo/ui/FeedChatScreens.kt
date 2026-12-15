package app.teajudo.ui

import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import app.teajudo.R
import android.content.Intent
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.teajudo.data.Chat
import app.teajudo.data.Post
import app.teajudo.data.TeaRepository
import app.teajudo.data.fold

@Composable
fun FeedScreen(repo: TeaRepository, modifier: Modifier, onOpen: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    Column(modifier) {
        val list = rememberLazyListState()
        // Sem isso a lista segue o item que estava no topo e esconde o melhor resultado.
        SearchField(query, { query = it; list.requestScrollToItem(0) }, "Buscar temas e profissionais")
        val results = repo.searchPosts(query)
        if (query.isNotBlank()) Text(
            when (results.size) { 0 -> "Nada encontrado"; 1 -> "1 resultado"; else -> "${results.size} resultados" },
            fontSize = 12.sp, color = TextGray, modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyColumn(state = list) {
            items(results, key = { it.id }) { post ->
                PostCard(post, repo, query) { onOpen(post.id) }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun PostCard(post: Post, repo: TeaRepository, query: String, onOpen: () -> Unit) {
    Column(Modifier.clickable(onClickLabel = "Abrir publicação", onClick = onOpen).padding(16.dp)) {
        PostAuthor(post, query)
        Text(highlight(post.title, query), color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
        Text(highlight(post.body, query), fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        ImagePlaceholder(post.title, Modifier.fillMaxWidth().height(160.dp).padding(top = 8.dp))
        PostActions(post, repo, onOpen)
    }
}

/** A publicação aberta: texto inteiro, ações e comentários. */
@Composable
fun PostScreen(repo: TeaRepository, postId: Int, modifier: Modifier, onBack: () -> Unit) {
    val post = repo.post(postId) ?: return
    var text by rememberSaveable { mutableStateOf("") }
    Column(modifier.fillMaxSize().imePadding()) {
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            item {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Blue) }
                PostAuthor(post)
                Text(post.title, color = Blue, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
                Text(post.body, fontSize = 16.sp)
                ImagePlaceholder(post.title, Modifier.fillMaxWidth().height(200.dp).padding(top = 8.dp))
                PostActions(post, repo)
                HorizontalDivider()
                Text("Comentários (${post.comments.size})", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
            }
            items(post.comments) {
                Row(Modifier.padding(bottom = 10.dp)) {
                    Avatar(it.author, 32.dp)
                    Column(Modifier.padding(start = 8.dp).background(Bubble, RoundedCornerShape(12.dp)).padding(10.dp)) {
                        Text(it.author, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(it.text, fontSize = 14.sp)
                    }
                }
            }
        }
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                text, { text = it }, Modifier.weight(1f),
                placeholder = { Text("Escreva um comentário...") }, shape = RoundedCornerShape(24.dp), maxLines = 4,
            )
            IconButton({ if (repo.comment(postId, text)) text = "" }) { Icon(Icons.AutoMirrored.Filled.Send, "Comentar", tint = Blue) }
        }
    }
}

@Composable
private fun PostAuthor(post: Post, query: String = "") = Row(verticalAlignment = Alignment.CenterVertically) {
    Avatar(post.author, 32.dp)
    Column(Modifier.padding(start = 8.dp)) {
        Text(highlight(post.author, query), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(highlight(post.authorRole, query), fontSize = 11.sp, color = TextGray)
    }
}

@Composable
private fun PostActions(post: Post, repo: TeaRepository, onComments: (() -> Unit)? = null) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton({ repo.toggleLike(post.id) }) {
            Icon(
                if (post.liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                if (post.liked) "Descurtir" else "Curtir", tint = if (post.liked) Red else TextGray,
            )
        }
        Text("${post.likes}", fontSize = 13.sp)
        IconButton({
            val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "${post.title} — ${post.author}, no TEAjudo")
            context.startActivity(Intent.createChooser(send, "Compartilhar"))
        }) { Icon(Icons.Filled.Share, "Compartilhar", tint = TextGray) }
        IconButton({ repo.toggleSave(post.id) }) {
            Icon(
                if (post.saved) rememberVectorPainter(Icons.Filled.Star) else painterResource(R.drawable.ic_star_border),
                if (post.saved) "Remover dos salvos" else "Salvar", tint = if (post.saved) Navy else TextGray,
            )
        }
        if (onComments != null) TextButton(onComments) { Text(if (post.comments.size == 1) "1 comentário" else "${post.comments.size} comentários") }
    }
}

/** Marca de amarelo o trecho que bateu com a busca. */
private fun highlight(text: String, query: String) = buildAnnotatedString {
    append(text)
    val q = fold(query.trim())
    if (q.isEmpty()) return@buildAnnotatedString
    val folded = fold(text)
    var i = folded.indexOf(q)
    while (i >= 0) {
        addStyle(SpanStyle(background = Yellow.copy(alpha = 0.6f)), i, i + q.length)
        i = folded.indexOf(q, i + q.length)
    }
}

@Composable
fun ChatsScreen(repo: TeaRepository, modifier: Modifier, onOpen: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var especificos by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        SearchField(query, { query = it }, "Buscar conversas")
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
            "${if (last.mine) "Você" else last.author.removePrefix("Dra. ").removePrefix("Dr. ").substringBefore(" ")}: ${last.text}",
            fontSize = 12.sp, color = TextGray, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
    Column(horizontalAlignment = Alignment.End) {
        if (last != null) Text(last.time, fontSize = 11.sp, color = TextGray)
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
    // A altura muda a cada quadro da animação: a última rolagem acontece com o teclado já aberto.
    val keyboard = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(chat.messages.size, keyboard) { list.scrollToItem(chat.messages.lastIndex.coerceAtLeast(0)) }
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
                        Text(msg.time, fontSize = 10.sp, color = TextGray, modifier = Modifier.align(Alignment.End))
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
