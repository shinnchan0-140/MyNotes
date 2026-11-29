package com.example.mynotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Blue = Color(0xFF2878D0)
private val PaperWhite = Color(0xFFFFFEFC)

data class Notebook(val title: String, val template: String, val paper: Long, val line: Long, val cover: Int)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("mynotes", MODE_PRIVATE)
        setContent {
            var dark by remember { mutableStateOf(false) }
            var notebooks by remember {
                mutableStateOf(loadNotebooks(prefs.getString("notebooks", "[]") ?: "[]"))
            }
            var selected by remember { mutableStateOf<Notebook?>(null) }
            MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                if (selected == null) {
                    HomeScreen(
                        notebooks = notebooks,
                        dark = dark,
                        onDark = { dark = it },
                        onOpen = { selected = it },
                        onCreate = { title, template, paper, line, cover ->
                            val n = Notebook(title, template, paper.value.toLong(), line.value.toLong(), cover)
                            notebooks = notebooks + n
                            prefs.edit().putString("notebooks", saveNotebooks(notebooks)).apply()
                            selected = n
                        }
                    )
                } else {
                    EditorScreen(
                        notebook = selected!!,
                        onBack = { selected = null },
                        onRename = { newTitle ->
                            val old = selected!!
                            notebooks = notebooks.map { if (it == old) it.copy(title = newTitle) else it }
                            selected = selected!!.copy(title = newTitle)
                            prefs.edit().putString("notebooks", saveNotebooks(notebooks)).apply()
                        }
                    )
                }
            }
        }
    }
}

private fun loadNotebooks(raw: String): List<Notebook> = try {
    val a = JSONArray(raw)
    (0 until a.length()).map {
        val o = a.getJSONObject(it)
        Notebook(o.optString("title", "My notebook"), o.optString("template", "Rule"),
            o.optLong("paper", 0xFFFFFEFCL), o.optLong("line", 0xFFCCCCCCL), o.optInt("cover", 0))
    }
} catch (_: Exception) { emptyList() }

private fun saveNotebooks(items: List<Notebook>): String {
    val a = JSONArray()
    items.forEach {
        a.put(JSONObject().put("title", it.title).put("template", it.template)
            .put("paper", it.paper).put("line", it.line).put("cover", it.cover))
    }
    return a.toString()
}

@Composable
fun HomeScreen(
    notebooks: List<Notebook>, dark: Boolean, onDark: (Boolean) -> Unit,
    onOpen: (Notebook) -> Unit,
    onCreate: (String, String, Color, Color, Int) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBarSimple(
                title = "MyNotes",
                action = {
                    IconButton(onClick = { onDark(!dark) }) {
                        Icon(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode, "Theme")
                    }
                    IconButton(onClick = { showCreate = true }) { Icon(Icons.Default.Add, "Create notebook") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }, containerColor = Blue) {
                Icon(Icons.Default.Add, null, tint = Color.White)
            }
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(18.dp)) {
            Text("Your notebooks", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("${notebooks.size} notebooks", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            if (notebooks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.MenuBook, null, tint = Blue, modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("No notebooks yet", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Text("Tap + to create your first notebook.")
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(notebooks) { book ->
                        NotebookCard(book) { onOpen(book) }
                    }
                }
            }
        }
    }
    if (showCreate) CreateNotebookDialog(
        onDismiss = { showCreate = false },
        onCreate = { title, template, paper, line, cover ->
            onCreate(title, template, paper, line, cover)
            showCreate = false
        }
    )
}

@Composable
fun TopAppBarSimple(title: String, action: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(60.dp).background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        action()
    }
}

@Composable
fun NotebookCard(book: Notebook, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(width = 66.dp, height = 82.dp).background(Color(book.paper.toULong()), RoundedCornerShape(8.dp))
                    .border(1.dp, Color.LightGray, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("▤", fontSize = 30.sp, color = Color(book.line.toULong()))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(book.title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text("${book.template} paper", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
            Icon(Icons.Default.ChevronRight, null)
        }
    }
}

@Composable
fun CreateNotebookDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Color, Color, Int) -> Unit
) {
    var title by remember { mutableStateOf("Untitled Notebook 1") }
    var template by remember { mutableStateOf("Rule") }
    var paper by remember { mutableStateOf(Color(0xFFFFFEFC)) }
    var line by remember { mutableStateOf(Color(0xFFCCCCCC)) }
    var cover by remember { mutableIntStateOf(1) }
    val templates = listOf("Plain", "Rule", "Grid", "Dot")
    val papers = listOf(Color.White, Color(0xFFFFFBE6), Color(0xFF202124), Color(0xFFEAF6FF))
    val lines = listOf(Color(0xFFCCCCCC), Color(0xFF9CCCF4), Color(0xFFE34B4B), Color(0xFFB8D9B8))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Notebook", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Notebook title") }, singleLine = true)
                Text("Cover", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0..3).forEach { i ->
                        Box(
                            Modifier.weight(1f).height(55.dp)
                                .background(listOf(Color(0xFFBCA58B), Color(0xFFB7E0F8), Color(0xFFB6D4C2), Color(0xFFEBC6D5))[i], RoundedCornerShape(8.dp))
                                .border(if (cover == i) 2.dp else 0.dp, Blue, RoundedCornerShape(8.dp))
                                .clickable { cover = i }
                        ) {
                            Text("Cover ${i + 1}", modifier = Modifier.align(Alignment.Center), fontSize = 11.sp)
                        }
                    }
                }
                Text("Paper template", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    templates.forEach { item ->
                        FilterChip(selected = template == item, onClick = { template = item }, label = { Text(item) })
                    }
                }
                Text("Paper color", fontWeight = FontWeight.SemiBold)
                ColorChoices(papers, paper) { paper = it }
                Text("Line color", fontWeight = FontWeight.SemiBold)
                ColorChoices(lines, line) { line = it }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(title.ifBlank { "Untitled Notebook" }, template, paper, line, cover) }) {
                Text("Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ColorChoices(colors: List<Color>, selected: Color, onSelect: (Color) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        colors.forEach { c ->
            Box(
                Modifier.size(30.dp).background(c, RoundedCornerShape(50))
                    .border(if (c == selected) 3.dp else 1.dp, if (c == selected) Blue else Color.LightGray, RoundedCornerShape(50))
                    .clickable { onSelect(c) }
            )
        }
    }
}

data class InkStroke(val points: List<Offset>, val color: Color, val width: Float)

@Composable
fun EditorScreen(notebook: Notebook, onBack: () -> Unit, onRename: (String) -> Unit) {
    var tool by remember { mutableStateOf("Pen") }
    var penColor by remember { mutableStateOf(Color(0xFF202124)) }
    var strokes by remember { mutableStateOf(listOf<InkStroke>()) }
    var current by remember { mutableStateOf(listOf<Offset>()) }
    var page by remember { mutableIntStateOf(1) }
    var spacing by remember { mutableFloatStateOf(42f) }
    var showRename by remember { mutableStateOf(false) }
    val paper = Color(notebook.paper.toULong())
    val line = Color(notebook.line)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
            Text(notebook.title, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { showRename = true }) { Icon(Icons.Default.Edit, "Rename") }
            IconButton(onClick = { if (strokes.isNotEmpty()) strokes = strokes.dropLast(1) }) { Icon(Icons.Default.Undo, "Undo") }
            IconButton(onClick = { strokes = emptyList() }) { Icon(Icons.Default.DeleteOutline, "Clear page") }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Pen", "Eraser").forEach {
                FilterChip(selected = tool == it, onClick = { tool = it }, label = { Text(it) })
            }
            listOf(Color.Black, Color(0xFF2457C5), Color(0xFFD32F2F), Color(0xFF16834A)).forEach { c ->
                Box(Modifier.size(23.dp).background(c, RoundedCornerShape(50))
                    .border(if (penColor == c) 3.dp else 0.dp, Blue, RoundedCornerShape(50))
                    .clickable { penColor = c }) {
                    }
            }
            Spacer(Modifier.weight(1f))
            Text("$page / 3", fontSize = 12.sp)
            IconButton(onClick = { page = (page + 1).coerceAtMost(3); strokes = emptyList() }) {
                Icon(Icons.Default.ChevronRight, "Next page")
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
            .background(paper).border(1.dp, Color.LightGray)) {
            Canvas(
                Modifier.fillMaxSize().pointerInput(tool, penColor, strokes) {
                    detectDragGestures(
                        onDragStart = { current = listOf(it) },
                        onDrag = { change, _ ->
                            current = current + change.position
                            change.consume()
                        },
                        onDragEnd = {
                            if (current.size > 1) {
                                strokes = strokes + InkStroke(current, if (tool == "Eraser") paper else penColor, if (tool == "Eraser") 22f else 3.5f)
                            }
                            current = emptyList()
                        }
                    )
                }
            ) {
                when (notebook.template) {
                    "Rule" -> {
                        var y = 30f
                        while (y < size.height) {
                            drawLine(line, Offset(0f, y), Offset(size.width, y), 1f)
                            y += spacing
                        }
                    }
                    "Grid" -> {
                        var x = 0f
                        while (x < size.width) { drawLine(line, Offset(x, 0f), Offset(x, size.height), .7f); x += spacing }
                        var y = 0f
                        while (y < size.height) { drawLine(line, Offset(0f, y), Offset(size.width, y), .7f); y += spacing }
                    }
                    "Dot" -> {
                        var x = 12f
                        while (x < size.width) {
                            var y = 12f
                            while (y < size.height) { drawCircle(line, 1.1f, Offset(x, y)); y += spacing }
                            x += spacing
                        }
                    }
                }
                (strokes + listOfNotNull(if (current.isNotEmpty()) InkStroke(current, penColor, 3.5f) else null)).forEach { stroke ->
                    if (stroke.points.size > 1) {
                        val path = Path().apply {
                            moveTo(stroke.points.first().x, stroke.points.first().y)
                            stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(path, stroke.color, style = Stroke(width = stroke.width, cap = StrokeCap.Round))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Line spacing", fontSize = 12.sp)
            Slider(value = spacing, onValueChange = { spacing = it }, valueRange = 24f..70f, modifier = Modifier.weight(1f))
        }
    }
    if (showRename) {
        var name by remember { mutableStateOf(notebook.title) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename notebook") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { onRename(name); showRename = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } }
        )
    }
}
