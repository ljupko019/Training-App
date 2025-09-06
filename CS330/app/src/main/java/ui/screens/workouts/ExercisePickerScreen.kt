package ui.screens.workouts

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import data.local.Exercise
import data.local.MuscleGroup
import ui.screens.session.SessionViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExercisePickerScreen(
    navController: NavController,
    preselectedIds: List<Long> = emptyList(),
    onConfirm: (List<Long>) -> Unit,
    vm: SessionViewModel = viewModel()
) {
    val all by vm.exercises.collectAsState()
    val grouped: Map<MuscleGroup, List<Exercise>> = remember(all) {
        all.groupBy { it.muscleGroup }
    }
    val api by vm.apiExercises.collectAsState()

    LaunchedEffect(Unit) { vm.fetchExercisesFromApi() }

    LaunchedEffect(api) {
        if (api.isNotEmpty()) vm.syncExercisesToRoom(api)
    }
    val selected = remember(preselectedIds) {
        mutableStateMapOf<Long, Boolean>().also { map ->
            preselectedIds.forEach { map[it] = true }
        }
    }

    LaunchedEffect(Unit) {
        val pre: ArrayList<Long>? = navController.previousBackStackEntry
            ?.savedStateHandle
            ?.get<ArrayList<Long>>("preselectedExercises")
        selected.clear()
        pre?.forEach { id -> selected[id] = true }
    }

    val preselectedFromCaller: ArrayList<Long>? = remember {
        navController.previousBackStackEntry
            ?.savedStateHandle
            ?.get<ArrayList<Long>>("preselectedExercises")
    }
    val initialSelection: List<Long> = preselectedFromCaller ?: preselectedIds

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Choose Exercises") })
        },
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${selected.count { it.value }} selected")
                    Button(onClick = {
                        val result = ArrayList(selected.filter { it.value }.keys)
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("selectedExercises", result)
                        navController.popBackStack() }) {
                        Text("Confirm")
                    }
                }
            }
        }
    ) { pad ->
        if (all.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val order = listOf(
                MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.LEGS,
                MuscleGroup.SHOULDERS, MuscleGroup.ARMS
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
            ) {
                order.forEach { group ->
                    val list = grouped[group].orEmpty()
                    if (list.isNotEmpty()) {
                        stickyHeader {
                            Surface(color = MaterialTheme.colorScheme.surface) {
                                Text(
                                    text = group.name,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                        items(list, key = { it.id }) { ex ->
                            ExercisePickerRow(
                                exercise = ex,
                                checked = selected[ex.id] == true,
                                onCheckedChange = { selected[ex.id] = it }
                            )
                            HorizontalDivider()
                        }
                    }
                }
                item { Spacer(Modifier.height(88.dp)) }
            }
        }
    }
}

@Composable
private fun ExercisePickerRow(
    exercise: Exercise,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        headlineContent = { Text(exercise.name) },
        supportingContent = {
            Text("${exercise.muscleGroup.name} • ${exercise.sets} x ${exercise.reps}")
        },
        leadingContent = {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(exercise.imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
        },
        trailingContent = {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        }
    )
}
