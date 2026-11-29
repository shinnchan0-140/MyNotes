
package com.example.mynotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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

data class Notebook(
    val title: String,
    val template: String,
    val paper: Long,
    val line: Long,
    val cover: Int
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("mynotes", MODE_PRIVATE)

        setContent {
            var dark by remember { mutableStateOf(false) }

            var notebooks by remember {
                mutableStateOf(
                    loadNotebooks(
                        prefs.getString("notebooks", "[]") ?: "[]"
                    )
                )
            }

            var selected by remember {
                mutableStateOf<Notebook?>(null)
            }

            MaterialTheme(
                colorScheme = if (dark) darkColorScheme()
                else lightColorScheme()
            ) {
                if (selected == null) {
                    HomeScreen(
                        notebooks = notebooks,
                        dark = dark,
                        onDark = { dark = it },
                        onOpen = { selected = it },
                        onCreate = { title, template, paper, line, cover ->

                            val book = Notebook(
                                title,
                                template,
                                paper.value.toLong(),
                                line.value.toLong(),
                                cover
                            )

                            notebooks = notebooks + book

                            prefs.edit()
                                .putString(
                                    "notebooks",
                                    saveNotebooks(notebooks)
                                ).apply()

                            selected = book
                        }
                    )
                } else {
                    EditorScreen(
                        notebook = selected!!,
                        onBack = { selected = null },
                        onRename = { newTitle ->

                            val old = selected!!

                            notebooks = notebooks.map {
                                if (it == old) it.copy(title = newTitle)
                                else it
                            }

                            selected = old.copy(title = newTitle)

                            prefs.edit()
                                .putString(
                                    "notebooks",
                                    saveNotebooks(notebooks)
                                ).apply()
                        }
                    )
                }
            }
        }
    }
}

private fun loadNotebooks(raw: String): List<Notebook> {
    return try {
        val array = JSONArray(raw)

        (0 until array.length()).map {
            val obj = array.getJSONObject(it)

            Notebook(
                obj.optString("title", "My Notebook"),
                obj.optString("template", "Rule"),
                obj.optLong("paper", 0xFFFFFEFCL),
                obj.optLong("line", 0xFFCCCCCCL),
                obj.optInt("cover", 0)
            )
        }
    } catch (e: Exception) {
        emptyList()
    }
}

private fun saveNotebooks(items: List<Notebook>): String {
    val array = JSONArray()

    items.forEach {
        array.put(
            JSONObject()
                .put("title", it.title)
                .put("template", it.template)
                .put("paper", it.paper)
                .put("line", it.line)
                .put("cover", it.cover)
        )
    }

    return array.toString()
}

@Composable
fun HomeScreen(
    notebooks: List<Notebook>,
    dark: Boolean,
    onDark: (Boolean) -> Unit,
    onOpen: (Notebook) -> Unit,
    onCreate: (String, String, Color, Color, Int) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Row(
                Modifier.fillMaxWidth().height(60.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "MyNotes",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = { onDark(!dark) }) {
                    Icon(
                        if (dark) Icons.Default.LightMode
                        else Icons.Default.DarkMode,
                        "Theme"
                    )
                }

                IconButton(onClick = { showCreate = true }) {
                    Icon(Icons.Default.Add, "Create")
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = Blue
            ) {
                Icon(Icons.Default.Add, null, tint = Color.White)
            }
        }
    ) { padding ->

        Column(
            Modifier.fillMaxSize()
                .padding(padding)
                .padding(18.dp)
        ) {
            Text(
                "Your notebooks",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "${notebooks.size} notebooks",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(18.dp))

            if (notebooks.isEmpty()) {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.MenuBook,
                            null,
                            tint = Blue,
                            modifier = Modifier.size(55.dp)
                        )

                        Text("No notebooks yet")

                        Text("Tap + to create your first notebook.")
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(notebooks) { book ->

                        Card(
                            onClick = { onOpen(book) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(65.dp, 80.dp)
                                        .background(
                                            Color(book.paper),
                                            RoundedCornerShape(8.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("▤", fontSize = 30.sp)
                                }

                                Spacer(Modifier.width(14.dp))

                                Column(Modifier.weight(1f)) {
                                    Text(
                                        book.title,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "${book.template} paper",
                                        fontSize = 12.sp
                                    )
                                }

                                Icon(Icons.Default.ChevronRight, null)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateNotebookDialog(
            onDismiss = { showCreate = false },
            onCreate = { title, template, paper, line, cover ->
                onCreate(title, template, paper, line, cover)
                showCreate = false
            }
        )
    }
}

@Composable
fun CreateNotebookDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Color, Color, Int) -> Unit
) {
    var title by remember { mutableStateOf("Untitled Notebook 1") }
    var template by remember { mutableStateOf("Rule") }
    var paper by remember { mutableStateOf(Color.White) }
    var line by remember { mutableStateOf(Color.LightGray) }
    var cover by remember { mutableIntStateOf(1) }

    val templates = listOf("Plain", "Rule", "Grid", "Dot")

    val papers = listOf(
        Color.White,
        Color(0xFFFFFBE6),
        Color(0xFF202124),
        Color(0xFFEAF6FF)
    )

    val lines = listOf(
        Color.LightGray,
        Color(0xFF9CCCF4),
        Color.Red,
        Color(0xFFB8D9B8)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Notebook") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Notebook title") },
                    singleLine = true
                )

                Text("Cover", fontWeight = FontWeight.Bold)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val covers = listOf(
                        Color(0xFFBCA58B),
                        Color(0xFFB7E0F8),
                        Color(0xFFB6D4C2),
                        Color(0xFFEBC6D5)
                    )

                    covers.forEachIndexed { index, color ->
                        Box(
                            Modifier.weight(1f)
                                .height(55.dp)
                                .background(color, RoundedCornerShape(8.dp))
                                .border(
                                    if (cover == index) 2.dp else 0.dp,
                                    Blue,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { cover = index },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Cover ${index + 1}", fontSize = 10.sp)
                        }
                    }
                }

                Text("Paper template", fontWeight = FontWeight.Bold)

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    templates.forEach {
                        FilterChip(
                            selected = template == it,
                            onClick = { template = it },
                            label = { Text(it) }
                        )
                    }
                }

                Text("Paper color", fontWeight = FontWeight.Bold)

                ColorChoices(papers, paper) { paper = it }

                Text("Line color", fontWeight = FontWeight.Bold)

                ColorChoices(lines, line) { line = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        title.ifBlank { "Untitled Notebook" },
                        template,
                        paper,
                        line,
                        cover
                    )
                }
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ColorChoices(
    colors: List<Color>,
    selected: Color,
    onSelect: (Color) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        colors.forEach { color ->
            Box(
                Modifier.size(30.dp)
                    .background(color, RoundedCornerShape(50))
                    .border(
                        if (color == selected) 3.dp else 1.dp,
                        if (color == selected) Blue else Color.Gray,
                        RoundedCornerShape(50)
                    )
                    .clickable { onSelect(color) }
            )
        }
    }
}

data class InkStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float
)

@Composable
fun EditorScreen(
    notebook: Notebook,
    onBack: () -> Unit,
    onRename: (String) -> Unit
) {
    var tool by remember { mutableStateOf("Pen") }
    var penColor by remember { mutableStateOf(Color.Black) }
    var strokes by remember { mutableStateOf(listOf<InkStroke>()) }
    var current by remember { mutableStateOf(listOf<Offset>()) }
    var page by remember { mutableIntStateOf(1) }
    var spacing by remember { mutableFloatStateOf(42f) }
    var showRename by remember { mutableStateOf(false) }

    val paper = Color(notebook.paper)
    val line = Color(notebook.line)

    Column(Modifier.fillMaxSize()) {

        Row(
            Modifier.fillMaxWidth().height(54.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, "Back")
            }

            Text(
                notebook.title,
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Bold
            )

            IconButton(onClick = { showRename = true }) {
                Icon(Icons.Default.Edit, "Rename")
            }

            IconButton(
                onClick = {
                    if (strokes.isNotEmpty()) {
                        strokes = strokes.dropLast(1)
                    }
                }
            ) {
                Icon(Icons.Default.Undo, "Undo")
            }

            IconButton(onClick = { strokes = emptyList() }) {
                Icon(Icons.Default.DeleteOutline, "Clear")
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = tool == "Pen",
                onClick = { tool = "Pen" },
                label = { Text("Pen") }
            )

            Spacer(Modifier.width(5.dp))

            FilterChip(
                selected = tool == "Eraser",
                onClick = { tool = "Eraser" },
                label = { Text("Eraser") }
            )

            Spacer(Modifier.weight(1f))

            Text("$page / 3")

            IconButton(
                onClick = {
                    page = (page + 1).coerceAtMost(3)
                    strokes = emptyList()
                }
            ) {
                Icon(Icons.Default.ChevronRight, "Next page")
            }
        }

        Box(
            Modifier.weight(1f)
                .fillMaxWidth()
                .padding(8.dp)
                .background(paper)
                .border(1.dp, Color.LightGray)
        ) {
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(tool, penColor) {
                        detectDragGestures(
                            onDragStart = {
                                current = listOf(it)
                            },
                            onDrag = { change, _ ->
                                current = current + change.position
                                change.consume()
                            },
                            onDragEnd = {
                                if (current.size > 1) {
                                    strokes = strokes + InkStroke(
                                        current,
                                        if (tool == "Eraser") paper else penColor,
                                        if (tool == "Eraser") 22f else 3.5f
                                    )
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
                            drawLine(
                                line,
                                Offset(0f, y),
                                Offset(size.width, y),
                                1f
                            )
                            y += spacing
                        }
                    }

                    "Grid" -> {
                        var x = 0f
                        while (x < size.width) {
                            drawLine(
                                line,
                                Offset(x, 0f),
                                Offset(x, size.height),
                                0.7f
                            )
                            x += spacing
                        }

                        var y = 0f
                        while (y < size.height) {
                            drawLine(
                                line,
                                Offset(0f, y),
                                Offset(size.width, y),
                                0.7f
                            )
                            y += spacing
                        }
                    }

                    "Dot" -> {
                        var x = 12f
                        while (x < size.width) {
                            var y = 12f
                            while (y < size.height) {
                                drawCircle(line, 1.1f, Offset(x, y))
                                y += spacing
                            }
                            x += spacing
                        }
                    }
                }

                val allStrokes = strokes +
                    if (current.isNotEmpty()) {
                        listOf(InkStroke(current, penColor, 3.5f))
                    } else emptyList()

                allStrokes.forEach { stroke ->
                    if (stroke.points.size > 1) {
      
