package ui.screens.workouts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import ui.screens.session.SessionViewModel
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions

data class SessionUi(
    val id: Long,
    val title: String,
    val muscleGroups: List<String>,
    val exerciseCount: Int,
    val totalSets: Int,
    val totalReps: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutsScreen(
    navController: NavController,
    onCreateSession: () -> Unit,
    onEditSession: (Long) -> Unit,
    onStartSession: (Long) -> Unit,
    vm: SessionViewModel = viewModel()
) {
    val sessionsFromVm by vm.sessions.collectAsState(initial = emptyList())
    val sessions = remember(sessionsFromVm) {
        sessionsFromVm.map { s ->
            SessionUi(
                id = s.session.id,
                title = s.session.title,
                muscleGroups = s.exercises.map { it.muscleGroup.name },
                exerciseCount = s.exercises.size,
                totalSets = s.exercises.sumOf { it.sets },
                totalReps = s.exercises.sumOf { it.reps }
            )
        }
    }

    var query by remember { mutableStateOf("") }
    val allGroups = remember(sessions) {
        sessions.flatMap { it.muscleGroups }.map { it.trim() }.distinct().sorted()
    }
    var activeGroups by remember { mutableStateOf(setOf<String>()) }

    val filtered = sessions.filter { item ->
        val qOk = query.isBlank() ||
                item.title.contains(query, ignoreCase = true) ||
                item.muscleGroups.any { it.contains(query, ignoreCase = true) }

        val gOk = activeGroups.isEmpty() ||
                item.muscleGroups.any { it in activeGroups }

        qOk && gOk
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Workouts", fontWeight = FontWeight.SemiBold) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateSession, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Default.Add, contentDescription = "Create Session")
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
        ) {
            val focus = androidx.compose.ui.platform.LocalFocusManager.current
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search workouts…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.FitnessCenter, contentDescription = null) },
                trailingIcon = {
                    Row {
                        if (query.isNotBlank()) {
                            IconButton(onClick = {
                                query = ""
                                focus.clearFocus()
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                        IconButton(onClick = { focus.clearFocus() }) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions =KeyboardActions(
                    onDone = { focus.clearFocus() }
                )
            )

            if (allGroups.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { activeGroups = emptySet() },
                        label = { Text("All") },
                        colors = AssistChipDefaults.assistChipColors(
                            labelColor = if (activeGroups.isEmpty()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            containerColor = if (activeGroups.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        )
                    )

                    allGroups.take(5).forEach { group ->
                        val selected = group in activeGroups
                        AssistChip(
                            onClick = {
                                activeGroups =
                                    if (selected) activeGroups - group else activeGroups + group
                            },
                            label = { Text(group) },
                            colors = AssistChipDefaults.assistChipColors(
                                labelColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = filtered.isNotEmpty(),
                enter = fadeIn(spring()),
                exit = fadeOut()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filtered, key = { it.id }) { session ->
                        SessionCard(
                            data = session,
                            onStart = { onStartSession(session.id) },
                            onEdit = { onEditSession(session.id) }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = filtered.isEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                EmptyState(
                    onCreate = onCreateSession,
                    query = query,
                    hasFilters = activeGroups.isNotEmpty()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionCard(
    data: SessionUi,
    onStart: () -> Unit,
    onEdit: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val gradient = remember(primary, secondary) {
        Brush.linearGradient(
            listOf(
                primary.copy(alpha = 0.18f),
                secondary.copy(alpha = 0.14f)
            )
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(gradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
            }

            Column(Modifier.padding(16.dp)) {
                Text(
                    text = data.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    data.muscleGroups.take(4).forEach { g ->
                        AssistChip(
                            onClick = { },
                            label = { Text(g, fontSize = 12.sp) },
                            enabled = false
                        )
                    }
                    if (data.muscleGroups.size > 4) {
                        AssistChip(onClick = {}, label = { Text("+${data.muscleGroups.size - 4}") }, enabled = false)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "${data.exerciseCount} exercises • ${data.totalSets} sets • ${data.totalReps} reps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ElevatedButton(
                        onClick = onStart,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Start")
                    }
                    Spacer(Modifier.width(10.dp))
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Edit")
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(onCreate: () -> Unit, query: String, hasFilters: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (query.isBlank() && !hasFilters) "No workouts yet"
            else "No results",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = when {
                query.isNotBlank() -> "Try a different search term."
                hasFilters -> "Clear filters to see all workouts."
                else -> "Create your first training session."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onCreate) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("New Session")
        }
    }
}