package com.checkpoint.games

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

private val Ink = Color(0xFF12151B)
private val Muted = Color(0xFF838A98)
private val Canvas = Color(0xFFF5F6F8)
private val Accent = Color(0xFF5E67F2)
private val Green = Color(0xFF2CB68A)

data class Game(val title: String, val genres: List<String>, val year: String, val image: String, val pitch: String)
data class Review(val game: Game, val score: Int, val text: String, val screenshots: List<String> = emptyList())

private val catalog = listOf(
    Game("Hades II", listOf("Рогалик", "Экшен"), "2024", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1145350/library_600x900_2x.jpg", "Каждый забег — новая легенда"),
    Game("Hollow Knight: Silksong", listOf("Метроидвания", "Приключение"), "2025", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1030300/library_600x900_2x.jpg", "Тонкий мир, большой вызов"),
    Game("Baldur’s Gate 3", listOf("RPG", "Тактика"), "2023", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1086940/library_600x900_2x.jpg", "История, которая отвечает на выбор"),
    Game("Elden Ring", listOf("Souls-like", "RPG"), "2022", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1245620/library_600x900_2x.jpg", "Большое приключение без указателей"),
    Game("Disco Elysium", listOf("RPG", "Детектив"), "2019", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/632470/library_600x900_2x.jpg", "Разговор с самим собой"),
    Game("Stardew Valley", listOf("Симулятор", "RPG"), "2016", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/413150/library_600x900_2x.jpg", "Маленькая ферма, большие планы"),
    Game("Cyberpunk 2077", listOf("RPG", "Экшен"), "2020", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1091500/library_600x900_2x.jpg", "Город будущего, в котором важен каждый выбор"),
    Game("Slay the Spire", listOf("Рогалик", "Стратегия"), "2019", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/646570/library_600x900_2x.jpg", "Ещё один забег — и точно спать")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { CheckpointApp() } }
}

@Composable
fun CheckpointApp() {
    val context = LocalContext.current
    val initial = remember { AppStore.load(context) }
    var tab by remember { mutableStateOf(0) }
    var likes by remember { mutableStateOf(initial.likes) }
    var skips by remember { mutableStateOf(initial.skips) }
    var reviews by remember { mutableStateOf(initial.reviews) }
    var showReview by remember { mutableStateOf(false) }
    var viewedReview by remember { mutableStateOf<Review?>(null) }
    MaterialTheme(colorScheme = lightColorScheme(primary = Accent, background = Canvas, surface = Color.White)) {
        Scaffold(containerColor = Canvas, bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                listOf("Обзор", "Бэклог", "Для тебя", "Профиль").forEachIndexed { i, label ->
                    val icon = listOf(Icons.Default.GridView, Icons.Default.SportsEsports, Icons.Default.AutoAwesome, Icons.Default.Person)[i]
                    NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(icon, null) }, label = { Text(label, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, indicatorColor = Accent.copy(alpha = .1f), selectedTextColor = Accent, unselectedTextColor = Muted))
                }
            }
        }, floatingActionButton = { if (tab == 0 || tab == 1) FloatingActionButton(onClick = { showReview = true }, containerColor = Accent, contentColor = Color.White, shape = CircleShape) { Icon(Icons.Default.Add, "Новый отзыв") } }) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when(tab) {
                    0 -> HomeScreen(reviews, likes.size, onAdd = { showReview = true }, onExplore = { tab = 2 }, onViewReview = { viewedReview = it })
                    1 -> BacklogScreen(likes, reviews)
                    2 -> DiscoverScreen(likes, skips, reviews, onLike = { likes = likes + it }, onSkip = { skips = skips + it }, onAdd = { showReview = true })
                    else -> ProfileScreen(reviews, likes.size)
                }
            }
        }
        if (showReview) ReviewDialog(onDismiss = { showReview = false }, onSave = { game, score, text, shots -> reviews = listOf(Review(game, score, text, shots)) + reviews; showReview = false })
        viewedReview?.let { ReviewDetailDialog(it, onDismiss = { viewedReview = null }) }
        SideEffect { AppStore.save(context, reviews, likes, skips) }
    }
}

@Composable private fun HomeScreen(reviews: List<Review>, favorites: Int, onAdd: () -> Unit, onExplore: () -> Unit, onViewReview: (Review) -> Unit) {
    val today = remember { java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM", java.util.Locale("ru"))).uppercase(java.util.Locale("ru")) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Column { Text(today, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp); Text("Привет, игрок", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink) }; Surface(shape = CircleShape, color = Color.White) { IconButton(onClick = {}) { Icon(Icons.Default.NotificationsNone, null, tint = Ink) } } } }
        item { Box(Modifier.fillMaxWidth().height(205.dp).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Color(0xFF22263F), Color(0xFF5656A7), Color(0xFFB278A7)))).padding(22.dp)) { Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.72f), verticalArrangement = Arrangement.spacedBy(9.dp)) { Text("ТВОЯ ИГРОВАЯ НЕДЕЛЯ", color = Color.White.copy(.68f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp); Text("Пора найти\nновую историю", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp); Text("7 игр подобраны под твой вкус", color = Color.White.copy(.8f), fontSize = 12.sp); Button(onClick = onExplore, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Ink), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp), modifier = Modifier.height(36.dp)) { Text("Смотреть", fontSize = 12.sp); Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(15.dp)) } }; Icon(Icons.Default.AutoAwesome, null, Modifier.align(Alignment.TopEnd).size(30.dp), tint = Color.White.copy(.85f)) } }
        item { SectionTitle("Твоя коллекция", "Все") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { StatTile("${reviews.size}", "отзывов", Modifier.weight(1f), Accent); StatTile("$favorites", "избранное", Modifier.weight(1f), Green); StatTile(if(reviews.isEmpty()) "—" else "%.1f".format(reviews.map { it.score }.average()), "средняя оценка", Modifier.weight(1f), Color(0xFFFFA45B)) } }
        item { SectionTitle("Недавно сыграно", "История") }
        items(reviews.take(3)) { ReviewRow(it, onClick = { onViewReview(it) }) }
        item { OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Icon(Icons.Default.EditNote, null); Spacer(Modifier.width(8.dp)); Text("Записать впечатление") } }
    }
}

@Composable private fun SectionTitle(title: String, action: String) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink); Text(action, fontSize = 12.sp, color = Accent, fontWeight = FontWeight.SemiBold) } }
@Composable private fun StatTile(value: String, label: String, modifier: Modifier, tint: Color) { Surface(modifier, shape = RoundedCornerShape(18.dp), color = Color.White) { Column(Modifier.padding(15.dp)) { Text(value, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = tint); Text(label, fontSize = 10.sp, color = Muted) } } }

@Composable private fun ReviewRow(review: Review, onClick: () -> Unit) { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).clickable(onClick = onClick).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { GameCover(review.game.image, Modifier.size(width = 54.dp, height = 68.dp)); Spacer(Modifier.width(13.dp)); Column(Modifier.weight(1f)) { Text(review.game.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Ink, maxLines = 1); Text(review.game.genres.joinToString(" · "), color = Muted, fontSize = 11.sp); Spacer(Modifier.height(5.dp)); Text(review.text, color = Color(0xFF525967), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis); if(review.screenshots.isNotEmpty()) Text("📷 ${review.screenshots.size} скриншотов", color = Accent, fontSize = 10.sp) }; ScoreBadge(review.score) } }
@Composable private fun ScoreBadge(score: Int) { Surface(color = Color(0xFFE9F8F2), shape = RoundedCornerShape(9.dp)) { Text("$score", modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), color = Color(0xFF15936A), fontSize = 13.sp, fontWeight = FontWeight.Bold) } }
@Composable private fun GameCover(url: String, modifier: Modifier = Modifier) { Box(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFE6E8F4)), contentAlignment = Alignment.Center) { if(url.isNotBlank()) AsyncImage(model = url, contentDescription = "Обложка игры", modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) else Icon(Icons.Default.SportsEsports, "Обложка не выбрана", tint = Accent) } }

@Composable private fun ReviewDetailDialog(review: Review, onDismiss: () -> Unit) { AlertDialog(onDismissRequest = onDismiss, containerColor = Color.White, shape = RoundedCornerShape(24.dp), title = { Text(review.game.title, color = Ink, fontWeight = FontWeight.Bold) }, text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { ScoreBadge(review.score); Spacer(Modifier.width(10.dp)); Text(review.game.genres.joinToString(" · "), color = Muted, fontSize = 12.sp) }; Text(review.text, color = Color(0xFF454B58), fontSize = 14.sp); if(review.screenshots.isNotEmpty()) { Text("Скриншоты · ${review.screenshots.size}", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { review.screenshots.take(5).forEach { GameCover(it, Modifier.size(68.dp)) } } } } }, confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } }) }

@Composable private fun BacklogScreen(likes: Set<String>, reviews: List<Review>) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 24.dp)) { Text("Твоя библиотека", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink); Text("Все игры, которые хочется помнить", color = Muted, fontSize = 13.sp); Spacer(Modifier.height(20.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Все", "В планах", "Пройдены", "Избранное").forEachIndexed { i, s -> Surface(color = if(i == 0) Ink else Color.White, shape = RoundedCornerShape(20.dp)) { Text(s, Modifier.padding(horizontal = 14.dp, vertical = 9.dp), color = if(i == 0) Color.White else Muted, fontSize = 11.sp) } } }; Spacer(Modifier.height(18.dp)); LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items((reviews.map { it.game } + catalog.filter { it.title in likes }).distinctBy { it.title }) { game -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(12.dp), verticalAlignment = Alignment.CenterVertically) { GameCover(game.image, Modifier.size(52.dp, 66.dp)); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(game.title, fontWeight = FontWeight.Bold, color = Ink); Text(game.genres.joinToString(" · "), fontSize = 11.sp, color = Muted); Text(game.year, fontSize = 11.sp, color = Muted) }; Icon(Icons.Default.MoreHoriz, null, tint = Muted) } } } }
}

@Composable private fun DiscoverScreen(likes: Set<String>, skips: Set<String>, reviews: List<Review>, onLike: (String) -> Unit, onSkip: (String) -> Unit, onAdd: () -> Unit) {
    val ranked = remember(likes, skips, reviews) {
        val unseen = catalog.filter { it.title !in likes && it.title !in skips && reviews.none { review -> review.game.title == it.title } }
        val examples = reviews.map { it.game to (it.score / 10f) } + likes.mapNotNull { title -> catalog.firstOrNull { it.title == title }?.let { it to 1f } } + skips.mapNotNull { title -> catalog.firstOrNull { it.title == title }?.let { it to 0f } }
        unseen.sortedByDescending { GenreRecommender.score(it, examples) }.take(7)
    }
    var index by remember(likes, skips, reviews) { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Column { Text("ТВОЯ НЕДЕЛЯ", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp); Text("Для тебя", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold) }; Surface(color = Color.White, shape = RoundedCornerShape(14.dp)) { Row(Modifier.padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.AutoAwesome, null, tint = Accent, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(5.dp)); Text("${(index + 1).coerceAtMost(ranked.size)} из ${ranked.size}", fontSize = 11.sp, color = Ink, fontWeight = FontWeight.SemiBold) } } }
        Spacer(Modifier.height(12.dp)); Text("Локальная нейросеть · работает офлайн", color = Muted, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start)); Spacer(Modifier.height(18.dp))
        val game = ranked.getOrNull(index)
        if (game != null) {
            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(0xFF1C2030)).pointerInput(game.title) { var drag = 0f; detectHorizontalDragGestures(onHorizontalDrag = { _, amount -> drag += amount }, onDragEnd = { if(drag < -70) { onLike(game.title); index = 0 } else if(drag > 70) { onSkip(game.title); index = 0 }; drag = 0f }) }) {
                GameCover(game.image, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Color(0xDD10131C)))))
                Column(Modifier.align(Alignment.BottomStart).padding(22.dp)) { Surface(color = Color.White.copy(.18f), shape = RoundedCornerShape(20.dp)) { Text("${game.year}  ·  ВЫБОР НЕДЕЛИ", Modifier.padding(horizontal = 12.dp, vertical = 7.dp), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp) }; Spacer(Modifier.height(12.dp)); Text(game.title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold); Text(game.pitch, color = Color.White.copy(.82f), fontSize = 13.sp); Spacer(Modifier.height(11.dp)); Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { game.genres.forEach { Surface(color = Color.White.copy(.18f), shape = RoundedCornerShape(20.dp)) { Text(it, Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = Color.White, fontSize = 10.sp) } } } }
                Text("Свайп ← в избранное    Свайп → пропустить", Modifier.align(Alignment.TopCenter).padding(top = 14.dp).clip(RoundedCornerShape(18.dp)).background(Color.Black.copy(.26f)).padding(horizontal = 13.dp, vertical = 8.dp), color = Color.White, fontSize = 10.sp)
            }
            Spacer(Modifier.height(17.dp)); Row(horizontalArrangement = Arrangement.spacedBy(25.dp), verticalAlignment = Alignment.CenterVertically) { RoundAction(Icons.Default.Close, Color(0xFFFF6678), "Не сейчас") { onSkip(game.title); index = 0 }; RoundAction(Icons.Default.Favorite, Green, "В избранное", large = true) { onLike(game.title); index = 0 }; RoundAction(Icons.Default.EditNote, Accent, "Мой отзыв") { onAdd() } }
        } else { Spacer(Modifier.weight(1f)); Icon(Icons.Default.Celebration, null, Modifier.size(48.dp), tint = Accent); Spacer(Modifier.height(12.dp)); Text("На сегодня всё", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink); Text("Новая подборка появится на следующей неделе", color = Muted, fontSize = 13.sp); Spacer(Modifier.height(12.dp)); Button(onClick = onAdd) { Text("Добавить отзыв") }; Spacer(Modifier.weight(1f)) }
    }
}
@Composable private fun RoundAction(icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, label: String, large: Boolean = false, onClick: () -> Unit) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Surface(onClick = onClick, shape = CircleShape, color = Color.White, shadowElevation = 4.dp, modifier = Modifier.size(if(large) 62.dp else 50.dp)) { Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = color, modifier = Modifier.size(if(large) 26.dp else 22.dp)) } }; Spacer(Modifier.height(5.dp)); Text(label, fontSize = 10.sp, color = Muted) } }

@Composable private fun ProfileScreen(reviews: List<Review>, favoriteCount: Int) { val avg = if(reviews.isEmpty()) "—" else "%.1f".format(reviews.map { it.score }.average()); Column(Modifier.fillMaxSize().padding(22.dp)) { Text("Профиль", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink); Spacer(Modifier.height(28.dp)); Box(Modifier.align(Alignment.CenterHorizontally).size(94.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Accent, Color(0xFFAC76D6)))), contentAlignment = Alignment.Center) { Text("И", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold) }; Spacer(Modifier.height(12.dp)); Text("Игрок", Modifier.align(Alignment.CenterHorizontally), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Ink); Text("Твоя игровая история · данные на устройстве", Modifier.align(Alignment.CenterHorizontally), color = Muted, fontSize = 12.sp); Spacer(Modifier.height(25.dp)); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { StatTile("${reviews.size}", "отзывов", Modifier.weight(1f), Accent); StatTile("$favoriteCount", "избранное", Modifier.weight(1f), Green); StatTile(avg, "средняя оценка", Modifier.weight(1f), Color(0xFFFFA45B)) }; Spacer(Modifier.height(22.dp)); Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(17.dp)) { Text("Всё остаётся на устройстве", fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp); Spacer(Modifier.height(5.dp)); Text("Отзывы, оценки, обложки и реакции доступны офлайн. Нейросеть обучается на твоих оценках прямо в приложении.", color = Muted, fontSize = 12.sp, lineHeight = 17.sp) } }; Spacer(Modifier.height(20.dp)); listOf("Экспортировать мои данные", "О приложении", "Открытый исходный код").forEach { Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(it, color = Ink, fontSize = 14.sp); Icon(Icons.Default.ChevronRight, null, tint = Muted) }; HorizontalDivider(color = Color(0xFFE8EAF0)) } } }

@Composable private fun ReviewDialog(onDismiss: () -> Unit, onSave: (Game, Int, String, List<String>) -> Unit) {
    var query by remember { mutableStateOf("") }; var selected by remember { mutableStateOf<Game?>(null) }; var score by remember { mutableIntStateOf(8) }; var reviewText by remember { mutableStateOf("") }; var customImage by remember { mutableStateOf<String?>(null) }; var screenshots by remember { mutableStateOf<List<String>>(emptyList()) }
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { runCatching { context.contentResolver.takePersistableUriPermission(it, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }; customImage = it.toString() } }
    val screenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> uris.forEach { runCatching { context.contentResolver.takePersistableUriPermission(it, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } }; screenshots = (screenshots + uris.map { it.toString() }).distinct() }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Color.White, shape = RoundedCornerShape(26.dp), title = { Text("Новый отзыв", fontWeight = FontWeight.Bold, color = Ink) }, text = {
        Column(Modifier.heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (selected == null) {
                Text("Найди игру — мы подставим обложку и жанры", color = Muted, fontSize = 12.sp)
                OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Название игры") }, leadingIcon = { Icon(Icons.Default.Search, null) }, shape = RoundedCornerShape(14.dp))
                LazyColumn(Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { items(catalog.filter { query.isBlank() || it.title.contains(query, true) }.take(6)) { game -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Canvas).clickable { selected = game }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) { GameCover(game.image, Modifier.size(42.dp, 54.dp)); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text(game.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Ink); Text(game.genres.joinToString(" · "), color = Muted, fontSize = 10.sp) }; Icon(Icons.Default.AddCircle, null, tint = Accent) } } }
                if(query.isNotBlank() && catalog.none { it.title.equals(query.trim(), true) }) OutlinedButton(onClick = { selected = Game(query.trim(), listOf("Другое"), "—", "", "Добавлено вручную") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Добавить «${query.trim()}» вручную") }
            } else {
                val game = selected!!
                Row(verticalAlignment = Alignment.CenterVertically) { GameCover(customImage ?: game.image, Modifier.size(70.dp, 90.dp)); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(game.title, fontWeight = FontWeight.Bold, color = Ink); Text("${game.year} · ${game.genres.joinToString(" · ")}", color = Muted, fontSize = 11.sp); TextButton(onClick = { picker.launch(arrayOf("image/*")) }) { Icon(Icons.Default.Image, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)); Text("Сменить обложку", fontSize = 11.sp) } }; IconButton(onClick = { selected = null }) { Icon(Icons.Default.Edit, null, tint = Accent) } }
                Text("Твоя оценка", fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically) { Slider(value = score.toFloat(), onValueChange = { score = it.toInt().coerceIn(1, 10) }, valueRange = 1f..10f, modifier = Modifier.weight(1f)); Text("$score", color = Accent, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp)) }
                OutlinedTextField(value = reviewText, onValueChange = { reviewText = it }, modifier = Modifier.fillMaxWidth().height(100.dp), label = { Text("Что запомнилось?") }, shape = RoundedCornerShape(14.dp), maxLines = 4)
                TextButton(onClick = { screenshotPicker.launch(arrayOf("image/*")) }) { Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(6.dp)); Text(if(screenshots.isEmpty()) "Добавить скриншоты" else "Скриншотов: ${screenshots.size}", fontSize = 12.sp) }
                if (screenshots.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { screenshots.take(4).forEach { GameCover(it, Modifier.size(48.dp, 48.dp)) } }
            }
        }
    }, confirmButton = { if(selected != null) Button(onClick = { val g = selected!!; onSave(if(customImage != null) g.copy(image = customImage!!) else g, score, reviewText.ifBlank { "Мои впечатления от игры." }, screenshots) }, shape = RoundedCornerShape(13.dp)) { Text("Сохранить отзыв") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена", color = Muted) } })
}
