package ui.screens.workouts


import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import ui.screens.session.SessionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSessionScreen(
    sessionId: Long,
    navController: NavController,
    vm: SessionViewModel = viewModel()
) {
    val allExercises by vm.exercises.collectAsState()
    var title by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    LaunchedEffect(sessionId) {
        val s = vm.getSession(sessionId)
        title = s.session.title
        selectedIds = s.exercises.map { it.id }.toSet()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Training") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Training title") },
                modifier = Modifier.fillMaxWidth()
            )


            Spacer(Modifier.height(16.dp))
            Text("Exercises:", style = MaterialTheme.typography.titleMedium)

            LazyColumn {
                items(allExercises) { ex ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp)
                            .clickable {
                                selectedIds = if (selectedIds.contains(ex.id)) {
                                    selectedIds - ex.id
                                } else {
                                    selectedIds + ex.id
                                }
                            }
                    ) {
                        Checkbox(
                            checked = selectedIds.contains(ex.id),
                            onCheckedChange = { checked ->
                                selectedIds = if (checked) selectedIds + ex.id else selectedIds - ex.id
                            }
                        )
                        Text(ex.name)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    vm.updateSession(sessionId, title, selectedIds.toList())
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
            }
        }
    }
}

