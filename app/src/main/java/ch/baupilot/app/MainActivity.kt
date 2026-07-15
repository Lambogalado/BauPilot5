package ch.baupilot.app

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.baupilot.app.ui.theme.BauPilotTheme
import org.json.JSONArray
import org.json.JSONObject

enum class TicketStatus(val label: String) { OPEN("Offen"), IN_PROGRESS("In Arbeit"), DONE("Erledigt") }
enum class Priority(val label: String) { LOW("Niedrig"), MEDIUM("Mittel"), HIGH("Hoch") }

data class Project(val id: Long, val name: String, val address: String)
data class Ticket(
    val id: Long,
    val projectId: Long,
    val title: String,
    val description: String,
    val location: String,
    val assignee: String,
    val dueDate: String,
    val priority: Priority,
    val status: TicketStatus,
    val pinX: Float,
    val pinY: Float,
    val photoUri: String? = null
)

data class AppData(val projects: List<Project>, val tickets: List<Ticket>)

private class LocalStore(context: Context) {
    private val prefs = context.getSharedPreferences("baupilot_data", Context.MODE_PRIVATE)

    fun load(): AppData {
        val raw = prefs.getString("data", null) ?: return demoData()
        return runCatching {
            val root = JSONObject(raw)
            val projectsJson = root.getJSONArray("projects")
            val ticketsJson = root.getJSONArray("tickets")
            val projects = (0 until projectsJson.length()).map { i ->
                val j = projectsJson.getJSONObject(i)
                Project(j.getLong("id"), j.getString("name"), j.getString("address"))
            }
            val tickets = (0 until ticketsJson.length()).map { i ->
                val j = ticketsJson.getJSONObject(i)
                Ticket(
                    id = j.getLong("id"), projectId = j.getLong("projectId"),
                    title = j.getString("title"), description = j.optString("description"),
                    location = j.optString("location"), assignee = j.optString("assignee"),
                    dueDate = j.optString("dueDate"),
                    priority = Priority.valueOf(j.getString("priority")),
                    status = TicketStatus.valueOf(j.getString("status")),
                    pinX = j.optDouble("pinX", .5).toFloat(), pinY = j.optDouble("pinY", .5).toFloat(),
                    photoUri = j.optString("photoUri").takeIf { it.isNotBlank() }
                )
            }
            AppData(projects, tickets)
        }.getOrElse { demoData() }
    }

    fun save(data: AppData) {
        val root = JSONObject()
        root.put("projects", JSONArray().apply { data.projects.forEach { p -> put(JSONObject().apply {
            put("id", p.id); put("name", p.name); put("address", p.address)
        }) } })
        root.put("tickets", JSONArray().apply { data.tickets.forEach { t -> put(JSONObject().apply {
            put("id", t.id); put("projectId", t.projectId); put("title", t.title)
            put("description", t.description); put("location", t.location); put("assignee", t.assignee)
            put("dueDate", t.dueDate); put("priority", t.priority.name); put("status", t.status.name)
            put("pinX", t.pinX); put("pinY", t.pinY); put("photoUri", t.photoUri ?: "")
        }) } })
        prefs.edit().putString("data", root.toString()).apply()
    }
}

private fun demoData() = AppData(
    projects = listOf(
        Project(1, "Wohnüberbauung Seeblick", "Seestrasse 18, Thun"),
        Project(2, "Schulhaus Nord", "Nordring 4, Bern")
    ),
    tickets = listOf(
        Ticket(101, 1, "Riss in Betonwand", "Riss prüfen und fachgerecht schliessen.", "EG · Raum 0.12", "M. Keller", "18.07.2026", Priority.HIGH, TicketStatus.OPEN, .28f, .34f),
        Ticket(102, 1, "Steckdose fehlt", "Position gemäss Elektroplan ergänzen.", "1. OG · Büro 1.08", "Elektro Meier", "21.07.2026", Priority.MEDIUM, TicketStatus.IN_PROGRESS, .68f, .55f),
        Ticket(103, 2, "Tür schliesst nicht", "Türblatt und Beschläge kontrollieren.", "2. OG · Korridor", "Schreinerei Roth", "24.07.2026", Priority.MEDIUM, TicketStatus.OPEN, .48f, .72f)
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BauPilotTheme { BauPilotApp(LocalStore(this)) } }
    }
}

@Composable
private fun BauPilotApp(store: LocalStore) {
    var data by remember { mutableStateOf(store.load()) }
    var selectedProjectId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showProjectDialog by remember { mutableStateOf(false) }
    var showTicketDialog by remember { mutableStateOf(false) }
    var selectedTicket by remember { mutableStateOf<Ticket?>(null) }

    fun update(next: AppData) { data = next; store.save(next) }
    val selectedProject = data.projects.firstOrNull { it.id == selectedProjectId }
    val projectTickets = data.tickets.filter { it.projectId == selectedProjectId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(selectedProject?.name ?: "BauPilot", fontWeight = FontWeight.Bold) },
                navigationIcon = { if (selectedProject != null) IconButton(onClick = { selectedProjectId = null; selectedTab = 0 }) {
                    Icon(Icons.Default.ArrowBack, "Zurück")
                } },
                actions = { IconButton(onClick = {}) { Icon(Icons.Default.Notifications, "Benachrichtigungen") } }
            )
        },
        bottomBar = {
            if (selectedProject != null) NavigationBar {
                listOf("Übersicht" to Icons.Default.Dashboard, "Plan" to Icons.Default.Map, "Mängel" to Icons.Default.Assignment).forEachIndexed { index, item ->
                    NavigationBarItem(selected = selectedTab == index, onClick = { selectedTab = index }, icon = { Icon(item.second, item.first) }, label = { Text(item.first) })
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { if (selectedProject == null) showProjectDialog = true else showTicketDialog = true }) {
                Icon(Icons.Default.Add, if (selectedProject == null) "Projekt" else "Mangel")
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            if (selectedProject == null) ProjectList(data) { selectedProjectId = it.id }
            else when (selectedTab) {
                0 -> Dashboard(selectedProject, projectTickets) { selectedTab = 2 }
                1 -> PlanScreen(projectTickets) { selectedTicket = it }
                else -> TicketList(projectTickets, onOpen = { selectedTicket = it }, onStatus = { ticket ->
                    update(data.copy(tickets = data.tickets.map { if (it.id == ticket.id) it.copy(status = nextStatus(it.status)) else it }))
                })
            }
        }
    }

    if (showProjectDialog) ProjectDialog(onDismiss = { showProjectDialog = false }) { name, address ->
        val p = Project(System.currentTimeMillis(), name, address)
        update(data.copy(projects = data.projects + p)); showProjectDialog = false
    }
    if (showTicketDialog && selectedProjectId != null) TicketDialog(selectedProjectId!!, onDismiss = { showTicketDialog = false }) { ticket ->
        update(data.copy(tickets = data.tickets + ticket)); showTicketDialog = false
    }
    selectedTicket?.let { ticket -> TicketDetails(ticket, onDismiss = { selectedTicket = null }, onDelete = {
        update(data.copy(tickets = data.tickets.filterNot { it.id == ticket.id })); selectedTicket = null
    }) }
}

private fun nextStatus(s: TicketStatus) = when (s) { TicketStatus.OPEN -> TicketStatus.IN_PROGRESS; TicketStatus.IN_PROGRESS -> TicketStatus.DONE; TicketStatus.DONE -> TicketStatus.OPEN }

@Composable
private fun ProjectList(data: AppData, onOpen: (Project) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Meine Projekte", fontSize = 28.sp, fontWeight = FontWeight.Bold); Text("Baustellen und offene Punkte im Überblick", color = Color.Gray) }
        items(data.projects, key = { it.id }) { p ->
            val open = data.tickets.count { it.projectId == p.id && it.status != TicketStatus.DONE }
            Card(Modifier.fillMaxWidth().clickable { onOpen(p) }, shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) { Icon(Icons.Default.Apartment, null) }
                    Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text(p.name, fontWeight = FontWeight.Bold); Text(p.address, color = Color.Gray, fontSize = 13.sp) }
                    Badge { Text(open.toString()) }
                }
            }
        }
        if (data.projects.isEmpty()) item { EmptyState("Noch keine Projekte", "Tippe auf +, um dein erstes Projekt anzulegen.") }
    }
}

@Composable
private fun Dashboard(project: Project, tickets: List<Ticket>, openTickets: () -> Unit) {
    val open = tickets.count { it.status == TicketStatus.OPEN }; val active = tickets.count { it.status == TicketStatus.IN_PROGRESS }; val done = tickets.count { it.status == TicketStatus.DONE }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text(project.address, color = Color.Gray); Spacer(Modifier.height(8.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Metric("Offen", open, Modifier.weight(1f)); Metric("In Arbeit", active, Modifier.weight(1f)); Metric("Erledigt", done, Modifier.weight(1f))
        } }
        item { Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(18.dp)) {
            Text("Projektfortschritt", fontWeight = FontWeight.Bold); Spacer(Modifier.height(10.dp)); LinearProgressIndicator({ if (tickets.isEmpty()) 0f else done.toFloat()/tickets.size }, Modifier.fillMaxWidth().height(10.dp).clip(CircleShape)); Spacer(Modifier.height(8.dp)); Text("$done von ${tickets.size} Mängeln erledigt", color = Color.Gray)
        } } }
        item { Button(openTickets, Modifier.fillMaxWidth()) { Icon(Icons.Default.Assignment, null); Spacer(Modifier.width(8.dp)); Text("Alle Mängel öffnen") } }
        item { Text("Hohe Priorität", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        items(tickets.filter { it.priority == Priority.HIGH && it.status != TicketStatus.DONE }) { TicketCard(it, {}, {}) }
        if (tickets.none { it.priority == Priority.HIGH && it.status != TicketStatus.DONE }) item { EmptyState("Alles im grünen Bereich", "Keine offenen Mängel mit hoher Priorität.") }
    }
}

@Composable private fun Metric(label: String, value: Int, modifier: Modifier) { Card(modifier, shape = RoundedCornerShape(16.dp)) { Column(Modifier.padding(12.dp)) { Text(value.toString(), fontSize = 26.sp, fontWeight = FontWeight.Bold); Text(label, fontSize = 12.sp, color = Color.Gray) } } }

@Composable
private fun TicketList(tickets: List<Ticket>, onOpen: (Ticket) -> Unit, onStatus: (Ticket) -> Unit) {
    var filter by remember { mutableStateOf<TicketStatus?>(null) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(filter == null, { filter = null }, { Text("Alle") }); TicketStatus.entries.forEach { s -> FilterChip(filter == s, { filter = s }, { Text(s.label) }) }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(tickets.filter { filter == null || it.status == filter }, key = { it.id }) { TicketCard(it, { onOpen(it) }, { onStatus(it) }) }
            if (tickets.isEmpty()) item { EmptyState("Keine Mängel", "Tippe auf +, um einen Mangel zu erfassen.") }
        }
    }
}

@Composable
private fun TicketCard(t: Ticket, onOpen: () -> Unit, onStatus: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onOpen), shape = RoundedCornerShape(16.dp)) { Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text(t.title, Modifier.weight(1f), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); PriorityBadge(t.priority) }
        Spacer(Modifier.height(6.dp)); Text(t.location, color = Color.Gray, fontSize = 13.sp); Text("${t.assignee} · ${t.dueDate}", color = Color.Gray, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp)); AssistChip(onStatus, { Text(t.status.label) }, leadingIcon = { Icon(Icons.Default.Sync, null, Modifier.size(16.dp)) })
    } }
}

@Composable private fun PriorityBadge(p: Priority) { val c = when(p) { Priority.HIGH -> MaterialTheme.colorScheme.errorContainer; Priority.MEDIUM -> MaterialTheme.colorScheme.tertiaryContainer; Priority.LOW -> MaterialTheme.colorScheme.secondaryContainer }; Surface(color = c, shape = CircleShape) { Text(p.label, Modifier.padding(horizontal = 9.dp, vertical = 4.dp), fontSize = 11.sp) } }

@Composable
private fun PlanScreen(tickets: List<Ticket>, onTicket: (Ticket) -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxSize().padding(16.dp).clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Canvas(Modifier.fillMaxSize().padding(18.dp)) {
            val wall = Color.Gray.copy(alpha = .65f)
            drawRect(wall, style = Stroke(width = 5f))
            drawLine(wall, Offset(size.width * .45f, 0f), Offset(size.width * .45f, size.height), 4f)
            drawLine(wall, Offset(0f, size.height * .48f), Offset(size.width, size.height * .48f), 4f)
            drawLine(wall, Offset(size.width * .72f, size.height * .48f), Offset(size.width * .72f, size.height), 4f)
        }
        tickets.forEach { t ->
            IconButton(
                onClick = { onTicket(t) },
                modifier = Modifier
                    .offset(x = maxWidth * t.pinX - 22.dp, y = maxHeight * t.pinY - 22.dp)
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            ) {
                Icon(Icons.Default.LocationOn, t.title, tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
        Text(
            "Schematischer Plan · Pins antippen",
            Modifier.align(Alignment.BottomCenter).padding(16.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = .9f), RoundedCornerShape(12.dp))
                .padding(10.dp),
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ProjectDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }; var address by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Projekt anlegen") }, text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(name, { name = it }, label = { Text("Projektname") }); OutlinedTextField(address, { address = it }, label = { Text("Adresse") })
    } }, confirmButton = { Button({ if(name.isNotBlank()) onSave(name.trim(), address.trim()) }, enabled = name.isNotBlank()) { Text("Speichern") } }, dismissButton = { TextButton(onDismiss) { Text("Abbrechen") } })
}

@Composable
private fun TicketDialog(projectId: Long, onDismiss: () -> Unit, onSave: (Ticket) -> Unit) {
    var title by remember { mutableStateOf("") }; var description by remember { mutableStateOf("") }; var location by remember { mutableStateOf("") }; var assignee by remember { mutableStateOf("") }; var due by remember { mutableStateOf("") }; var priority by remember { mutableStateOf(Priority.MEDIUM) }; var photo by remember { mutableStateOf<Uri?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> photo = uri }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Mangel erfassen") }, text = { LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { OutlinedTextField(title, { title=it }, label={Text("Titel*")}) }; item { OutlinedTextField(description, {description=it}, label={Text("Beschreibung")}) }; item { OutlinedTextField(location,{location=it},label={Text("Ort")}) }; item { OutlinedTextField(assignee,{assignee=it},label={Text("Verantwortlich")}) }; item { OutlinedTextField(due,{due=it},label={Text("Termin")}) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Priority.entries.forEach { FilterChip(priority==it,{priority=it},{Text(it.label)}) } } }
        item { OutlinedButton({ launcher.launch(arrayOf("image/*")) }) { Icon(Icons.Default.Photo, null); Spacer(Modifier.width(6.dp)); Text(if(photo==null) "Foto auswählen" else "Foto ausgewählt") } }
    } }, confirmButton = { Button({ onSave(Ticket(System.currentTimeMillis(), projectId, title.trim(), description.trim(), location.trim(), assignee.ifBlank{"Nicht zugewiesen"}, due.ifBlank{"Offen"}, priority, TicketStatus.OPEN, .2f + Math.random().toFloat()*.6f, .2f + Math.random().toFloat()*.6f, photo?.toString())) }, enabled=title.isNotBlank()) { Text("Speichern") } }, dismissButton = { TextButton(onDismiss) { Text("Abbrechen") } })
}

@Composable
private fun TicketDetails(t: Ticket, onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(onDismissRequest=onDismiss, title={Text(t.title)}, text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        PriorityBadge(t.priority); Text(t.description.ifBlank{"Keine Beschreibung"}); HorizontalDivider(); Text("Ort: ${t.location.ifBlank{"Nicht angegeben"}"); Text("Verantwortlich: ${t.assignee}"); Text("Termin: ${t.dueDate}"); Text("Status: ${t.status.label}"); if(t.photoUri != null) Text("Foto ist mit diesem Mangel verknüpft.", color=MaterialTheme.colorScheme.primary)
    }}, confirmButton={TextButton(onDismiss){Text("Schliessen")}}, dismissButton={TextButton(onDelete){Icon(Icons.Default.Delete,null); Text("Löschen")}})
}

@Composable private fun EmptyState(title: String, text: String) { Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment=Alignment.CenterHorizontally) { Icon(Icons.Default.Construction, null, Modifier.size(48.dp), tint=Color.Gray); Spacer(Modifier.height(10.dp)); Text(title, fontWeight=FontWeight.Bold); Text(text, color=Color.Gray) } }
