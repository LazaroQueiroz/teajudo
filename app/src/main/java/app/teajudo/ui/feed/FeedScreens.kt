package app.teajudo.ui.feed

import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import android.content.res.Configuration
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.teajudo.R
import app.teajudo.ui.components.Avatar
import app.teajudo.ui.components.plural
import app.teajudo.ui.components.Status
import app.teajudo.ui.theme.Blue
import app.teajudo.ui.theme.Bubble
import app.teajudo.ui.theme.Navy
import app.teajudo.ui.theme.ErrorRed
import app.teajudo.ui.theme.TextGray
import app.teajudo.ui.theme.Yellow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import app.teajudo.model.Author
import app.teajudo.model.Post
import app.teajudo.model.ReportTarget
import app.teajudo.model.fold
import app.teajudo.ui.components.ModerationDialogs
import app.teajudo.ui.components.ModerationViewModel
import app.teajudo.ui.components.MoreMenu
import app.teajudo.ui.components.NavyButton
import androidx.compose.foundation.lazy.LazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(vm: FeedViewModel, modifier: Modifier, onOpen: (String) -> Unit, onProfessional: (String) -> Unit, onPublish: () -> Unit) {
    val ui by vm.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query) { vm.onQuery(query) }
    LifecycleResumeEffect(vm) { vm.resume(); onPauseOrDispose { } }
    Column(modifier) {
        val list = rememberLazyListState()
        // Sem isso a lista segue o item que estava no topo e esconde o melhor resultado.
        FeedSearchField(query, { query = it; list.requestScrollToItem(0) })
        if (ui.canPublish) NavyButton("Publicar", Modifier.padding(horizontal = 16.dp), onClick = onPublish)
        if (query.isNotBlank() && ui.posts.isNotEmpty() && !ui.loading && ui.error == null) Text(
            if (ui.posts.size == 1) "1 resultado" else "${ui.posts.size}${if (ui.hasMore) "+" else ""} resultados",
            fontSize = 12.sp, color = TextGray, modifier = Modifier.padding(horizontal = 16.dp),
        )
        // Atualização falhou mas há feed salvo: avisa sem esconder a lista.
        val stale = ui.error != null && !ui.moreFailed && ui.posts.isNotEmpty() && query.isBlank()
        if (stale) Notice("Sem conexão — mostrando o que foi salvo.", "Tentar de novo") { vm.refresh() }
        ui.actionError?.let { Notice(it, "Fechar", vm::dismissActionError) }
        PullToRefreshBox(isRefreshing = ui.refreshing, onRefresh = { vm.refresh(true) }, modifier = Modifier.weight(1f)) {
            PostList(
                ui.posts, list, ui.hasMore, ListStatus(ui.loading && !ui.refreshing, ui.error.takeUnless { stale }, ui.moreFailed, if (query.isBlank()) "Nenhuma publicação ainda." else "Nada encontrado para “${query.trim()}”.", vm::refresh),
                query, vm, vm::loadMore, onOpen, onProfessional,
            ) { query = ""; list.requestScrollToItem(0) }
        }
    }
}

@Composable
fun SavedScreen(vm: SavedViewModel, modifier: Modifier, onBack: () -> Unit, onOpen: (String) -> Unit, onProfessional: (String) -> Unit) {
    val ui by vm.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(vm) { vm.refresh(); onPauseOrDispose { } }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Blue) }
            Text("Publicações salvas", color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        PostList(
            ui.posts, rememberLazyListState(), ui.next != null, ListStatus(ui.loading, ui.error, ui.moreFailed, "Você ainda não salvou nenhuma publicação.", vm::refresh),
            "", vm, vm::loadMore, onOpen, onProfessional, null,
        )
    }
}

@Composable
private fun Notice(text: String, action: String?, onAction: (() -> Unit)?) = Row(
    Modifier.fillMaxWidth().background(Bubble).padding(start = 16.dp, end = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(text, Modifier.weight(1f).padding(vertical = 8.dp), color = Navy, fontSize = 14.sp)
    if (action != null && onAction != null) TextButton(onAction) { Text(action) }
}

/** Como o SearchField de Components, com "limpar" e reticências (Components não é desta tela). */
@Composable
private fun FeedSearchField(value: String, onChange: (String) -> Unit) = OutlinedTextField(
    value, onChange,
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    placeholder = { Text("Buscar publicações", maxLines = 1, overflow = TextOverflow.Ellipsis) },
    leadingIcon = { Icon(Icons.Filled.Search, null) },
    trailingIcon = { if (value.isNotEmpty()) IconButton({ onChange("") }) { Icon(Icons.Filled.Close, "Limpar busca") } },
    singleLine = true,
    shape = RoundedCornerShape(24.dp),
)

private class ListStatus(val loading: Boolean, val error: String?, val moreFailed: Boolean, val emptyText: String, val onRetry: () -> Unit)

@Composable
private fun PostList(
    posts: List<Post>, state: LazyListState, hasMore: Boolean, status: ListStatus, query: String, actions: PostActionsViewModel,
    onMore: () -> Unit, onOpen: (String) -> Unit, onProfessional: (String) -> Unit, onClearSearch: (() -> Unit)?,
) = LazyColumn(Modifier.fillMaxSize(), state = state) {
    items(posts, key = { it.id }, contentType = { "post" }) { post ->
        PostCard(post, actions, query, onProfessional) { onOpen(post.id) }
        HorizontalDivider()
    }
    item {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (status.loading) CircularProgressIndicator()
            else if (status.error != null) {
                Text(status.error, color = ErrorRed, fontSize = 14.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                // Com posts na tela e mais páginas, o erro veio do "carregar mais".
                TextButton(if (status.moreFailed) onMore else status.onRetry) { Text("Tentar de novo") }
            } else if (posts.isEmpty()) {
                Text(status.emptyText, color = TextGray, fontSize = 16.sp, textAlign = TextAlign.Center)
                if (query.isNotBlank() && onClearSearch != null) TextButton(onClearSearch) { Text("Limpar busca") }
            } else if (hasMore) TextButton(onMore, Modifier.fillMaxWidth()) { Text("Carregar mais") }
        }
    }
}

@Composable
private fun PostCard(post: Post, actions: PostActionsViewModel, query: String, onProfessional: (String) -> Unit, onOpen: () -> Unit) {
    Column(Modifier.clickable(onClickLabel = "Abrir publicação", onClick = onOpen).padding(16.dp)) {
        PostAuthor(post.author, query, onProfessional)
        Text(highlight(post.title, query), color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
        Text(highlight(post.body, query), fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        PostActions(post, actions, onOpen)
    }
}

/** A publicação aberta: texto inteiro, ações e comentários. */
@Composable
fun PostScreen(vm: PostViewModel, moderation: ModerationViewModel, modifier: Modifier, onBack: () -> Unit, onProfessional: (String) -> Unit) {
    val ui by vm.state.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf("") }
    ModerationDialogs(moderation) { blocked -> if (blocked == ui.post?.author?.id) onBack() else vm.refresh() }
    // Paisagem ou fonte grande: o campo vai para o fim da lista, senão sobra pouca área para ler.
    val config = LocalConfiguration.current
    val compact = config.orientation == Configuration.ORIENTATION_LANDSCAPE || config.fontScale >= 1.3f
    val composer: @Composable () -> Unit = {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                text, { text = it.take(500); vm.clearError() }, Modifier.weight(1f),
                placeholder = { Text("Escreva um comentário...") }, shape = RoundedCornerShape(24.dp), maxLines = 4,
                isError = ui.error != null,
                supportingText = { if (ui.error != null) Text(ui.error!!, color = ErrorRed) else Text("${text.length}/500") },
            )
            val canSend = text.isNotBlank() && !ui.sending
            IconButton({ vm.comment(text.trim()) { text = "" } }, Modifier.semantics { role = Role.Button; if (!canSend) disabled() }, enabled = canSend) {
                Icon(Icons.AutoMirrored.Filled.Send, "Comentar", tint = if (canSend) Blue else TextGray)
            }
        }
    }
    Column(modifier.fillMaxSize().imePadding()) {
        IconButton(onBack, Modifier.padding(start = 8.dp)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Blue) }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            item {
                Status(ui.loading && ui.post == null, ui.error.takeIf { ui.post == null }, false, "", vm::refresh)
            }
            val post = ui.post ?: return@LazyColumn
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PostAuthor(post.author, "", onProfessional)
                    Spacer(Modifier.weight(1f))
                    if (post.author.id != ui.myId) MoreMenu(moderation, ReportTarget.post, post.id, post.author)
                }
                Text(post.title, color = Blue, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
                Text(post.body, fontSize = 16.sp)
                PostActions(post, vm)
                HorizontalDivider()
                Text("Comentários (${post.commentCount})", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
                Status(ui.loading, null, ui.comments.isEmpty(), "Seja o primeiro a comentar.", null)
            }
            items(ui.comments, key = { it.id }) {
                Row(Modifier.padding(bottom = 10.dp)) {
                    Avatar(it.author.name, 32.dp)
                    Column(Modifier.weight(1f, fill = false).padding(start = 8.dp).background(Bubble, RoundedCornerShape(12.dp)).padding(10.dp)) {
                        Text(it.author.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(it.text, fontSize = 14.sp)
                    }
                    if (it.author.id != ui.myId) MoreMenu(moderation, ReportTarget.comment, it.id, it.author)
                }
            }
            if (ui.next != null) item {
                if (ui.loading) CircularProgressIndicator(Modifier.fillMaxWidth().wrapContentWidth().padding(8.dp))
                else TextButton(vm::loadMore, Modifier.fillMaxWidth()) { Text("Carregar mais") }
            }
            if (compact) item { composer() }
        }
        if (!compact && ui.post != null) composer()
    }
}

/** Só profissional verificado chega aqui. */
@Composable
fun PublishScreen(vm: PublishViewModel, modifier: Modifier, onDone: () -> Unit) {
    val ui by vm.state.collectAsStateWithLifecycle()
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    Column(modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Blue) }
        Text("Nova publicação", color = Navy, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        OutlinedTextField(
            title, { title = it.take(120); vm.clearError() }, Modifier.fillMaxWidth(), label = { Text("Título") },
            supportingText = { Text("${title.length}/120") },
        )
        OutlinedTextField(
            body, { body = it.take(5000); vm.clearError() }, Modifier.fillMaxWidth(), label = { Text("Texto") }, minLines = 6,
            supportingText = { Text("${body.length}/5000") },
        )
        ui.error?.let { Text(it, color = ErrorRed, fontSize = 14.sp) }
        NavyButton(if (ui.loading) "Publicando..." else "Publicar", enabled = !ui.loading && title.isNotBlank() && body.isNotBlank()) {
            vm.publish(title.trim(), body.trim(), onDone)
        }
    }
}

/** Autor verificado leva ao perfil profissional. */
@Composable
private fun PostAuthor(author: Author, query: String, onProfessional: (String) -> Unit) = Row(
    (if (author.verified) Modifier.clickable(onClickLabel = "Ver perfil profissional") { onProfessional(author.id) } else Modifier)
        .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Avatar(author.name, 32.dp)
    Column(Modifier.padding(start = 8.dp)) {
        Text(highlight(author.name, query), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(highlight(author.occupation, query), fontSize = 12.sp, color = TextGray)
    }
}

@Composable
private fun PostActions(post: Post, actions: PostActionsViewModel, onComments: (() -> Unit)? = null) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                .clickable(role = Role.Button) { actions.toggleLike(post) }
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = "${if (post.liked) "Descurtir" else "Curtir"}, ${plural(post.likeCount, "curtida", "curtidas")}"
                },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
        ) {
            Icon(if (post.liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null, tint = if (post.liked) ErrorRed else TextGray)
            Text("${post.likeCount}", fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp, end = 8.dp))
        }
        IconButton({
            val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "${post.title} — ${post.author.name}, no TEAjudo")
            context.startActivity(Intent.createChooser(send, "Compartilhar"))
        }, Modifier.semantics { role = Role.Button }) { Icon(Icons.Filled.Share, "Compartilhar", tint = TextGray) }
        IconButton({ actions.toggleSave(post) }, Modifier.semantics { role = Role.Button }) {
            Icon(
                if (post.saved) rememberVectorPainter(Icons.Filled.Star) else painterResource(R.drawable.ic_star_border),
                if (post.saved) "Remover dos salvos" else "Salvar", tint = if (post.saved) Navy else TextGray,
            )
        }
        if (onComments != null) TextButton(onComments, Modifier.semantics { role = Role.Button }) { Text(plural(post.commentCount, "comentário", "comentários")) }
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

