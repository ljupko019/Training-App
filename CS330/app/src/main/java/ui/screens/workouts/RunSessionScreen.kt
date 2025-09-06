package ui.screens.workouts


import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import data.local.Exercise
import kotlinx.coroutines.launch
import ui.screens.session.SessionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunSessionScreen(
    navController: NavController,
    sessionId: Long,
    onDone: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    vm: SessionViewModel = viewModel()
) {
    var title by remember { mutableStateOf("Session $sessionId") }
    var exercises by remember { mutableStateOf<List<Exercise>>(emptyList()) }

    val session by vm.observeSession(sessionId).collectAsState(initial = null)

    if (session == null) {
        Text("Loading…")
    } else {
        title = session!!.session.title
        exercises = session!!.exercises
    }


    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                actions = {
                    IconButton(onClick = {
                        navController.navigate("editSession/$sessionId")
                    }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = {
                        vm.deleteSession(sessionId)
                        navController.popBackStack("workouts", inclusive = false)
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(onClick = {
                        navController.popBackStack("workouts", inclusive = false)
                    }) {
                        Text("Done")
                    }

                    Button(onClick = {
                        navController.navigate("startTraining/$sessionId")
                    }) {
                        Text("Start Training")
                    }
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp)) {
            if (exercises.isEmpty()) {
                Text("Učitavanje…")
            } else {
                Text("Exercises:", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(exercises) { ex ->
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(16.dp)) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(ex.imageUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(ex.name, style = MaterialTheme.typography.bodyLarge)
                                    Text(ex.muscleGroup.name, style = MaterialTheme.typography.bodySmall)
                                    Text("${ex.sets} x ${ex.reps}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

