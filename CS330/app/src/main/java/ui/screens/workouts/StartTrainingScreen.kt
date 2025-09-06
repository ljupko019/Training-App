package ui.screens.workouts

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import ui.screens.session.SessionViewModel
import androidx.compose.foundation.shape.RoundedCornerShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartTrainingScreen(
    navController: NavController,
    sessionId: Long,
    vm: SessionViewModel = viewModel()
) {
    val sessionWithExercises by vm.observeSession(sessionId).collectAsState(initial = null)
    var currentIndex by remember { mutableIntStateOf(0) }

    if (sessionWithExercises == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        val exercises = sessionWithExercises!!.exercises
        if (exercises.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("There is no exercises")
            }
        } else {
            val currentExercise = exercises[currentIndex]

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(sessionWithExercises!!.session.title) },
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                        }
                    )
                }
            ) { pad ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                )
                {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(currentExercise.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(24.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(16.dp))

                    LinearProgressIndicator(
                        progress = { (currentIndex + 1) / exercises.size.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(24.dp))

                    Text(
                        text = currentExercise.name,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${currentExercise.sets} sets x ${currentExercise.reps} reps",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Muscle group: ${currentExercise.muscleGroup.name}",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (currentIndex < exercises.size - 1) {
                                currentIndex++
                            } else {
                                vm.logTraining(sessionId);
                                navController.popBackStack("workouts", inclusive = false)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (currentIndex < exercises.size - 1) "Next" else "Finish")
                    }
                }
            }
        }
    }
}