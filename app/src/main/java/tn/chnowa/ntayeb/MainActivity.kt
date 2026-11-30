package tn.chnowa.ntayeb

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Red = Color(0xFFC0392B)
private val Orange = Color(0xFFE67E22)
private val Cream = Color(0xFFFFF8F0)
private val Green = Color(0xFF2E7D32)
private val darkColors = darkColorScheme(
    primary = Color(0xFFFF8A75),
    onPrimary = Color(0xFF4A0A00),
    secondaryContainer = Color(0xFF6B3A12),
    onSecondaryContainer = Color(0xFFFFDCC2),
)

private val darkCategoryColors = listOf(
    Color(0xFF1E3320), Color(0xFF36320F), Color(0xFF3B2023),
    Color(0xFF17293A), Color(0xFF3A2A14), Color(0xFF2D1F33),
)

private val categoryColors = listOf(
    Color(0xFFE8F5E9), Color(0xFFFFF9C4), Color(0xFFFFEBEE),
    Color(0xFFE3F2FD), Color(0xFFFFF3E0), Color(0xFFF3E5F5),
)

private val appColors = lightColorScheme(
    primary = Red,
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFFFD8B5),
    onSecondaryContainer = Color(0xFF4A2000),
    background = Cream,
    surface = Cream,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("frigo", Context.MODE_PRIVATE)
        fun load(key: String) = prefs.getStringSet(key, emptySet()).orEmpty().toSet()
        fun store(key: String, value: Set<String>) = prefs.edit().putStringSet(key, value).apply()
        setContent {
            val dark = isSystemInDarkTheme()
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(colorScheme = if (dark) darkColors else appColors) {
                    App(::load, ::store, dark)
                }
            }
        }
    }
}

@Composable
private fun App(load: (String) -> Set<String>, store: (String, Set<String>) -> Unit, dark: Boolean) {
    var selected by remember { mutableStateOf(load("selected")) }
    var favorites by remember { mutableStateOf(load("favorites")) }
    var shopping by remember { mutableStateOf(load("shopping")) }
    var inventory by remember { mutableStateOf(load("inventory")) }
    var basket by remember { mutableStateOf(load("basket")) }
    var cooking by rememberSaveable { mutableStateOf(false) }
    var screen by rememberSaveable { mutableStateOf("kitchen") }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    var cuisine by rememberSaveable { mutableStateOf<String?>(null) }
    var appliance by rememberSaveable { mutableStateOf<String?>(null) }
    var resets by remember { mutableStateOf(0) }
    fun update(value: Set<String>) {
        selected = value
        store("selected", value)
    }
    fun updateShopping(value: Set<String>) {
        shopping = value
        store("shopping", value)
    }
    fun updateBasket(value: Set<String>) {
        basket = value
        store("basket", value)
    }
    fun updateInventory(value: Set<String>) {
        inventory = value
        store("inventory", value)
    }
    fun suggest(kind: String?) {
        appliance = kind
        cuisine = null
        screen = "results"
    }

    BackHandler(enabled = screen != "kitchen" || opened != null) {
        when {
            cooking -> cooking = false
            opened != null -> opened = null
            else -> screen = "kitchen"
        }
    }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding()) {
            Box(Modifier.weight(1f)) {
                val recipe = recipes.firstOrNull { it.name == opened }
                when {
                    recipe != null && cooking -> Cooking(recipe, dark)
                    recipe != null -> RecipeScreen(
                        recipe, selected,
                        favorite = recipe.name in favorites,
                        toggleFavorite = {
                            favorites = if (recipe.name in favorites) favorites - recipe.name else favorites + recipe.name
                            store("favorites", favorites)
                        },
                        shopping = shopping,
                        addToShopping = { updateShopping(shopping + it) },
                        cook = { cooking = true },
                    )
                    screen == "market" -> Market(
                        inventory, basket, shopping, dark,
                        updateBasket = ::updateBasket,
                        putAway = {
                            updateInventory(inventory + basket)
                            updateShopping(shopping - basket)
                            updateBasket(emptySet())
                            screen = "kitchen"
                        },
                        emptyHome = {
                            updateInventory(emptySet())
                            update(emptySet())
                        },
                    )
                    screen == "results" -> Results(selected, cuisine, appliance, { cuisine = it }) { opened = it }
                    screen == "favorites" -> Favorites(favorites) { opened = it }
                    screen == "shopping" -> Shopping(shopping) { updateShopping(it) }
                    else -> Column {
                        Kitchen(inventory, selected, dark, resets, ::update, ::suggest, Modifier.weight(1f))
                        Button(
                            onClick = { suggest(null) },
                            enabled = selected.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        ) { Text("✨ اقترح عليّا (${selected.size})") }
                        if (selected.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    update(emptySet())
                                    resets++
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("فرّغ الطاولة")
                            }
                        }
                    }
                }
            }
            NavigationBar {
                listOf(
                    Triple("kitchen", "🍳", "الكوجينة"),
                    Triple("market", "🧺", "المارشي"),
                    Triple("favorites", "⭐", "المفضّلة"),
                    Triple("shopping", "🛒", "القضية"),
                ).forEach { (key, icon, label) ->
                    NavigationBarItem(
                        selected = screen == key,
                        onClick = {
                            screen = key
                            opened = null
                            cooking = false
                        },
                        icon = { Text(icon, fontSize = 20.sp) },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}

/** الكوجينة 3D: صفحة محلية داخل التطبيق، بلا إنترنت. */
@Composable
private fun Kitchen(
    inventory: Set<String>,
    selected: Set<String>,
    dark: Boolean,
    resets: Int,
    update: (Set<String>) -> Unit,
    cook: (String) -> Unit,
    modifier: Modifier,
) {
    val bridge = remember { KitchenBridge() }
    bridge.json = JSONObject()
        .put("fridge", JSONArray(fridgeItems.filter { it in inventory }))
        .put("cupboard", JSONArray(cupboardItems.filter { it in inventory }))
        .put("icons", JSONObject(ingredientIcons))
        .put("selected", JSONArray(selected.toList()))
        .put("dark", dark)
        .toString()
    bridge.onToggle = { update(if (it in selected) selected - it else selected + it) }
    bridge.onCook = cook
    // كي تتفرّغ الطاولة من برّا الصفحة، نعاودو نحمّلوها
    key(resets, dark) { Page("kitchen.html", bridge, modifier) }
}

/** صفحة محلية من التطبيق، بلا إنترنت. */
@Composable
private fun Page(file: String, bridge: KitchenBridge, modifier: Modifier) {
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            WebView(context).apply {
                // بلا هذا، الصفحة تاخو ارتفاع صفر وما يظهر شي
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                settings.javaScriptEnabled = true
                settings.textZoom = 100
                addJavascriptInterface(bridge, "Android")
                loadUrl("file:///android_asset/$file")
            }
        },
        onRelease = { it.destroy() },
    )
}

@Composable
private fun Cooking(recipe: Recipe, dark: Boolean) {
    val bridge = remember(recipe) {
        KitchenBridge().apply {
            json = JSONObject()
                .put("name", recipe.name)
                .put("appliance", applianceOf(recipe))
                .put("icons", JSONArray(recipe.needs.map { ingredientIcons[it] ?: "🥄" }))
                .put("steps", JSONArray(recipe.steps))
                .put("dark", dark)
                .toString()
        }
    }
    key(recipe.name, dark) { Page("cook.html", bridge, Modifier.fillMaxSize()) }
}

private class KitchenBridge {
    @Volatile var json = "{}"
    var onToggle: (String) -> Unit = {}
    var onCook: (String) -> Unit = {}
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface fun data(): String = json
    @JavascriptInterface fun toggle(name: String) { main.post { onToggle(name) } }
    @JavascriptInterface fun cook(kind: String) { main.post { onCook(kind) } }
}

@Composable
private fun Favorites(favorites: Set<String>, open: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Header("⭐ المفضّلة", "${favorites.size} وصفة") }
        if (favorites.isEmpty()) item { Text("حل وصفة وانزل على النجمة باش تزيدها هنا.") }
        items(recipes.filter { it.name in favorites }) { recipe ->
            Card(onClick = { open(recipe.name) }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "${cuisineFlags[recipe.cuisine].orEmpty()}  ${recipe.name}",
                    Modifier.padding(18.dp),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
}

@Composable
private fun Shopping(shopping: Set<String>, update: (Set<String>) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Header("🛒 القضية", "انزل على الحاجة كي تشريها") }
        if (shopping.isEmpty()) item { Text("القايمة فارغة.") }
        items(shopping.sorted()) { name ->
            Card(onClick = { update(shopping - name) }, modifier = Modifier.fillMaxWidth()) {
                Text("⬜  ${ingredientIcons[name].orEmpty()} $name", Modifier.padding(16.dp))
            }
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(Red, Orange)),
                RoundedCornerShape(24.dp),
            )
            .padding(20.dp),
    ) {
        Text(title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Color.White)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Market(
    inventory: Set<String>,
    basket: Set<String>,
    shopping: Set<String>,
    dark: Boolean,
    updateBasket: (Set<String>) -> Unit,
    putAway: () -> Unit,
    emptyHome: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = categories.mapIndexed { index, category ->
        Triple(category, (if (dark) darkCategoryColors else categoryColors)[index % categoryColors.size],
            category.ingredients.filter { it.contains(query.trim()) })
    }.filter { it.third.isNotEmpty() }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Header("🧺 المارشي", "اختار شنوة تشري، وبعد خبّيه في الدار. 🏠 = عندك، 📝 = في القضية.") }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("🔎 لوّج على مكوّن") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (shown.isEmpty()) item { Text("ما لقينا حتى مكوّن بالاسم هذا.") }
            items(shown) { (category, color, ingredients) ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = color),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(category.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ingredients.forEach { item ->
                                val on = item in basket
                                val icon = ingredientIcons[item]?.let { "$it " }.orEmpty()
                                val mark = when {
                                    on -> "✓ "
                                    item in inventory -> "🏠 "
                                    item in shopping -> "📝 "
                                    else -> ""
                                }
                                FilterChip(
                                    selected = on,
                                    enabled = item !in inventory,
                                    onClick = { updateBasket(if (on) basket - item else basket + item) },
                                    label = { Text(mark + icon + item) },
                                )
                            }
                        }
                    }
                }
            }
            if (inventory.isNotEmpty()) item {
                TextButton(onClick = emptyHome, modifier = Modifier.fillMaxWidth()) {
                    Text("فرّغ الثلاجة والخزانة")
                }
            }
        }
        if (basket.isNotEmpty()) {
            Text(
                "🧺 القفة: " + basket.joinToString(" ") { ingredientIcons[it] ?: it },
                Modifier.padding(top = 8.dp),
                maxLines = 2,
            )
        }
        Button(
            onClick = putAway,
            enabled = basket.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp),
        ) {
            Text("🏠 خبّيهم في الدار (${basket.size})", fontSize = 18.sp)
        }
    }
}

@Composable
private fun Results(
    selected: Set<String>,
    cuisine: String?,
    appliance: String?,
    choose: (String?) -> Unit,
    open: (String) -> Unit,
) {
    val matches = findMatches(selected, recipes.filter {
        (cuisine == null || it.cuisine == cuisine) && (appliance == null || applianceOf(it) == appliance)
    })
    val title = when (appliance) {
        "stove" -> "🔥 على الڨاز"
        "oven" -> "♨️ في الفور"
        "micro" -> "📻 في الميكروويف"
        else -> "الماكلة المقترحة"
    }
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Header(title, "${matches.size} وصفة") }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(cuisine == null, { choose(null) }, { Text("🌍 الكل") })
                cuisineFlags.forEach { (name, flag) ->
                    FilterChip(cuisine == name, { choose(name) }, { Text("$flag $name") })
                }
            }
        }
        if (matches.isEmpty()) item { Text("ما لقينا حتى وصفة. بدّل البلاد ولا زيد مكونات.") }
        items(matches) { match ->
            val recipe = match.recipe
            val have = recipe.needs.size - match.missing.size
            Card(
                onClick = { open(recipe.name) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(cuisineFlags[recipe.cuisine].orEmpty(), fontSize = 36.sp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(recipe.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("⏱ ${recipe.minutes} دقيقة · 👥 ${recipe.servings}")
                        LinearProgressIndicator(
                            progress = { have.toFloat() / recipe.needs.size },
                            color = if (match.missing.isEmpty()) Green else Orange,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        )
                        Text(if (match.missing.isEmpty()) "✅ عندك كل شي" else "ناقصك ${match.missing.size}")
                        Ingredients(recipe.needs, selected)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Ingredients(needs: List<String>, selected: Set<String>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        needs.forEach { name ->
            val on = name in selected
            Text(
                name,
                color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                modifier = Modifier
                    .background(if (on) Green else Color(0x22888888), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun RecipeScreen(
    recipe: Recipe,
    selected: Set<String>,
    favorite: Boolean,
    toggleFavorite: () -> Unit,
    shopping: Set<String>,
    addToShopping: (List<String>) -> Unit,
    cook: () -> Unit,
) {
    val missing = recipe.needs.filterNot { it in selected }
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Header(
                recipe.name,
                "${cuisineFlags[recipe.cuisine].orEmpty()} ${recipe.cuisine} · ⏱ ${recipe.minutes} دقيقة · 👥 ${recipe.servings}",
            )
        }
        item {
            Button(onClick = cook, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("👩‍🍳 طيّبها (محاكاة)", fontSize = 18.sp)
            }
        }
        item {
            OutlinedButton(onClick = toggleFavorite, modifier = Modifier.fillMaxWidth()) {
                Text(if (favorite) "★ في المفضّلة" else "☆ زيدها للمفضّلة")
            }
        }
        item {
            Section("🛒 المقادير") {
                recipe.needs.zip(recipe.quantities).forEach { (name, quantity) ->
                    Text(
                        "${if (name in selected) "✅" else "⬜"} $name: $quantity",
                        color = if (name in selected) Green else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (name in selected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
                if (missing.isNotEmpty()) {
                    val added = shopping.containsAll(missing)
                    Button(onClick = { addToShopping(missing) }, enabled = !added) {
                        Text(if (added) "✓ تزادو للقضية" else "🛒 زيد الناقص للقضية")
                    }
                }
            }
        }
        item {
            Section("👩‍🍳 طريقة التحضير") {
                recipe.steps.forEachIndexed { index, step -> Text("${index + 1}. $step") }
            }
        }
    }
}
