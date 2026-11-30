package tn.chnowa.ntayeb

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("frigo", Context.MODE_PRIVATE)
        val saved = prefs.getStringSet("selected", emptySet()).orEmpty().toSet()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFFB3261E))) {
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
    fun update(value: Set<String>) {
        selected = value
        save(value)
    }

    BackHandler(enabled = showResults || opened != null) {
        if (opened != null) opened = null else showResults = false
    }

    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.safeDrawingPadding().padding(16.dp)) {
            val recipe = recipes.firstOrNull { it.name == opened }
            when {
                recipe != null -> RecipeScreen(recipe, selected)
                showResults -> Results(selected) { opened = it }
                else -> Pantry(selected, ::update) { showResults = true }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Pantry(selected: Set<String>, update: (Set<String>) -> Unit, search: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("شنوة نطيّب؟", style = MaterialTheme.typography.headlineMedium)
        Text("🇹🇳 اختار شنوة عندك في الدار. الماء والملح والزيت محسوبين.")
        LazyColumn(Modifier.weight(1f)) {
            items(categories) { category ->
                Text(category.name, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    category.ingredients.forEach { item ->
                        val on = item in selected
                        FilterChip(
                            selected = on,
                            onClick = { update(if (on) selected - item else selected + item) },
                            label = { Text(item) },
                        )
                    }
                }
            }
        }
        Button(onClick = search, enabled = selected.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text("اقترح عليّا (${selected.size})")
        }
        TextButton(onClick = { update(emptySet()) }, modifier = Modifier.fillMaxWidth()) {
            Text("فسّخ الاختيار")
        }
    }
}

@Composable
private fun Results(selected: Set<String>, open: (String) -> Unit) {
    val matches = findMatches(selected, recipes)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("الماكلة المقترحة", style = MaterialTheme.typography.headlineSmall) }
        if (matches.isEmpty()) item { Text("ما لقينا حتى وصفة. زيد مكونات أخرى.") }
        items(matches) { match ->
            Card(Modifier.fillMaxWidth().clickable { open(match.recipe.name) }) {
                Column(Modifier.padding(16.dp)) {
                    Text(match.recipe.name, style = MaterialTheme.typography.titleLarge)
                    Text("⏱ ${match.recipe.minutes} دقيقة")
                    Text(
                        if (match.missing.isEmpty()) "✅ عندك كل شي"
                        else "ناقصك: ${match.missing.joinToString("، ")}"
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeScreen(recipe: Recipe, selected: Set<String>) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(recipe.name, style = MaterialTheme.typography.headlineSmall)
            Text("⏱ ${recipe.minutes} دقيقة · ${recipe.servings} أشخاص")
            Text("المقادير", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
        }
        items(recipe.needs.zip(recipe.quantities)) { (name, quantity) ->
            Text("${if (name in selected) "✅" else "❌"} $name: $quantity")
        }
        item { Text("طريقة التحضير", style = MaterialTheme.typography.titleMedium) }
        items(recipe.steps.withIndex().toList()) { (index, step) -> Text("${index + 1}. $step") }
    }
}
