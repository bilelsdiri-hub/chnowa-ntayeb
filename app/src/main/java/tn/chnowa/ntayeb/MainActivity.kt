package tn.chnowa.ntayeb

import android.content.Context
import android.os.Bundle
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
        val saved = prefs.getStringSet("selected", emptySet()).orEmpty().toSet()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(colorScheme = appColors) {
                    App(saved) { prefs.edit().putStringSet("selected", it).apply() }
                }
            }
        }
    }
}

@Composable
private fun App(saved: Set<String>, save: (Set<String>) -> Unit) {
    var selected by remember { mutableStateOf(saved) }
    var showResults by rememberSaveable { mutableStateOf(false) }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    var cuisine by rememberSaveable { mutableStateOf<String?>(null) }
    fun update(value: Set<String>) {
        selected = value
        save(value)
    }

    BackHandler(enabled = showResults || opened != null) {
        if (opened != null) opened = null else showResults = false
    }

    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.safeDrawingPadding()) {
            val recipe = recipes.firstOrNull { it.name == opened }
            when {
                recipe != null -> RecipeScreen(recipe, selected)
                showResults -> Results(selected, cuisine, { cuisine = it }) { opened = it }
                else -> Pantry(selected, ::update) { showResults = true }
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
private fun Pantry(selected: Set<String>, update: (Set<String>) -> Unit, search: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = categories.mapIndexed { index, category ->
        Triple(category, categoryColors[index % categoryColors.size],
            category.ingredients.filter { it.contains(query.trim()) })
    }.filter { it.third.isNotEmpty() }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Header("🍲 شنوة نطيّب؟", "اختار شنوة عندك في الدار. الماء والملح والزيت محسوبين.") }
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
                                val on = item in selected
                                val icon = ingredientIcons[item]?.let { "$it " }.orEmpty()
                                FilterChip(
                                    selected = on,
                                    onClick = { update(if (on) selected - item else selected + item) },
                                    label = { Text((if (on) "✓ " else "") + icon + item) },
                                )
                            }
                        }
                    }
                }
            }
        }
        Button(
            onClick = search,
            enabled = selected.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp),
        ) {
            Text("✨ اقترح عليّا (${selected.size})", fontSize = 18.sp)
        }
        if (selected.isNotEmpty()) {
            TextButton(onClick = { update(emptySet()) }, modifier = Modifier.fillMaxWidth()) {
                Text("فسّخ الاختيار")
            }
        }
    }
}

@Composable
private fun Results(
    selected: Set<String>,
    cuisine: String?,
    choose: (String?) -> Unit,
    open: (String) -> Unit,
) {
    val matches = findMatches(selected, recipes.filter { cuisine == null || it.cuisine == cuisine })
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Header("الماكلة المقترحة", "${matches.size} وصفة") }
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
                colors = CardDefaults.cardColors(containerColor = Color.White),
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
                        Text(
                            if (match.missing.isEmpty()) "✅ عندك كل شي"
                            else "ناقصك: ${match.missing.joinToString("، ")}",
                            color = if (match.missing.isEmpty()) Green else Color(0xFF8D4A00),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Red, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun RecipeScreen(recipe: Recipe, selected: Set<String>) {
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
            Section("🛒 المقادير") {
                recipe.needs.zip(recipe.quantities).forEach { (name, quantity) ->
                    Text("${if (name in selected) "✅" else "⬜"} $name: $quantity")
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
