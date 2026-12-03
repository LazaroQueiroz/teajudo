package app.teajudo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.teajudo.data.PREMIUM_PRICE
import app.teajudo.data.TeaRepository
import kotlinx.coroutines.launch

@Composable
private fun BlueHeader(onBack: () -> Unit, content: @Composable () -> Unit) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.fillMaxWidth().height(96.dp).background(Blue)) {
        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Color.White) }
    }
    Box(Modifier.padding(top = 0.dp)) { content() }
}

@Composable
fun UserProfileScreen(repo: TeaRepository, modifier: Modifier, onBack: () -> Unit, onOpenChat: (Int) -> Unit) {
    val user = repo.currentUser ?: return
    Column(modifier.verticalScroll(rememberScrollState())) {
        BlueHeader(onBack) { Avatar(user.name, 96.dp) }
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(user.name, color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("${user.funcao.ifBlank { user.role.label }} · ${user.email}", color = Color.Gray, fontSize = 13.sp)
            if (user.premium) Text("Assinante Premium", color = Navy, fontWeight = FontWeight.Bold)
        }
        Text("Grupos que faço parte", fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp, 0.dp))
        repo.chats.filter { !it.especifico }.forEach { chat ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpenChat(chat.id) }.padding(16.dp, 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(chat.name, 32.dp)
                Text(chat.name, color = Blue, modifier = Modifier.padding(start = 10.dp))
            }
        }
    }
}

@Composable
fun ProfessionalScreen(
    repo: TeaRepository, id: Int, modifier: Modifier,
    onBack: () -> Unit, onMessage: (Int) -> Unit, onProduct: (Int) -> Unit, onPosts: () -> Unit,
) {
    val pro = repo.professional(id) ?: return
    Column(modifier.verticalScroll(rememberScrollState())) {
        BlueHeader(onBack) { Avatar(pro.name, 96.dp) }
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(pro.name, color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                if (pro.verified) Icon(Icons.Filled.CheckCircle, "Profissional verificado", tint = Blue, modifier = Modifier.padding(start = 4.dp).size(18.dp))
            }
            Text(pro.specialty)
            Stars(pro.rating)
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                val chatId = repo.chats.firstOrNull { it.professionalId == pro.id }?.id
                RoundAction(Icons.Filled.Email, "Mensagem") { chatId?.let(onMessage) }
                RoundAction(Icons.AutoMirrored.Filled.List, "Publicações", onPosts)
            }
        }
        HorizontalDivider()
        Text("MarketPlace do Profissional", color = Color.Gray, modifier = Modifier.fillMaxWidth().padding(12.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (pro.products.isEmpty()) Text("Nenhum produto ainda.", Modifier.padding(16.dp), color = Color.Gray)
        pro.products.forEach { product ->
            Card(
                Modifier.fillMaxWidth().padding(16.dp, 6.dp).clickable { onProduct(product.id) },
                colors = CardDefaults.cardColors(containerColor = Bubble),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(product.title, color = Blue, fontWeight = FontWeight.Bold)
                        Text(product.description, fontSize = 12.sp, maxLines = 2)
                        Text(brl(product.price), fontWeight = FontWeight.Bold, color = Navy)
                    }
                    Text("Ver detalhes", color = Blue, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun RoundAction(icon: ImageVector, label: String, onClick: () -> Unit) =
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(Modifier.size(44.dp).background(Navy, RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White)
        }
        Text(label, fontSize = 12.sp)
    }

@Composable
fun ProductScreen(repo: TeaRepository, id: Int, snackbar: SnackbarHostState, modifier: Modifier, onBack: () -> Unit) {
    val product = repo.product(id) ?: return
    val scope = rememberCoroutineScope()
    fun say(msg: String) { scope.launch { snackbar.showSnackbar(msg) } }
    Column(modifier.verticalScroll(rememberScrollState())) {
        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", tint = Blue) }
        ImagePlaceholder(product.title, Modifier.fillMaxWidth().height(200.dp))
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(product.title, color = Blue, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(product.description, color = Color.Gray)
            Text("${brl(product.price)} à vista", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("3x de ${brl(product.price / 3)} sem juros", fontSize = 12.sp, color = Color.Gray)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NavyButton("Adicionar ao carrinho", Modifier.weight(1f)) {
                    repo.cart += product
                    say("Adicionado. Carrinho: ${repo.cart.size} item(ns)")
                }
                Button({ say("Pagamento ainda não disponível nesta versão") }, Modifier.weight(1f)) { Text("Comprar agora") }
            }
        }
    }
}

@Composable
fun PlansScreen(repo: TeaRepository, snackbar: SnackbarHostState, modifier: Modifier) {
    val premium = repo.currentUser?.premium == true
    val scope = rememberCoroutineScope()
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("PLANO ATUAL", color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        if (premium) PremiumCard(current = true, onBuy = {}) else FreeCard()
        Text("OUTROS PLANOS", color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        if (premium) FreeCard() else PremiumCard(current = false) {
            repo.subscribePremium()
            scope.launch { snackbar.showSnackbar("Plano Premium ativado (demonstração, sem cobrança)") }
        }
    }
}

@Composable
private fun FreeCard() = PlanCard(
    Color(0xFFD6E8FF), "Gratuito",
    listOf("Acesso às comunidades", "Mapa com rede de apoio", "Feed de publicações limitado"),
) { Text("GRATUITO", color = Navy, fontSize = 32.sp, fontWeight = FontWeight.Black) }

@Composable
private fun PremiumCard(current: Boolean, onBuy: () -> Unit) = PlanCard(
    Yellow, "Premium",
    listOf("Tudo do plano gratuito", "Publicações ilimitadas", "Chats exclusivos com profissionais", "Sem propagandas"),
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(brl(PREMIUM_PRICE), color = Navy, fontSize = 32.sp, fontWeight = FontWeight.Black)
        Text(" / mês", color = Navy)
    }
    if (!current) Button(onBuy, colors = ButtonDefaults.buttonColors(containerColor = Navy)) { Text("Comprar") }
}

@Composable
private fun PlanCard(color: Color, name: String, perks: List<String>, footer: @Composable () -> Unit) = Column(
    Modifier.fillMaxWidth().background(color, RoundedCornerShape(8.dp)).padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Text(name, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
    perks.forEach { Text("• $it", fontSize = 13.sp, modifier = Modifier.fillMaxWidth()) }
    footer()
}
