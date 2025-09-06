package ui.screens.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import ui.screens.session.SessionViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    navController: NavController,
    vm: SessionViewModel = viewModel()
) {
    val sessions by vm.sessions.collectAsState()
    val history by vm.history.collectAsState(initial = emptyList())

    val dayFormatter = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }
    val dateTimeFormatter = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    val todayStart = remember { startOfDay(System.currentTimeMillis()) }

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = todayStart)
    val selectedDayMillis by remember {
        derivedStateOf { datePickerState.selectedDateMillis ?: todayStart }
    }

    val filteredHistory = remember(history, selectedDayMillis) {
        history.filter { isSameDay(it.date, selectedDayMillis) }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Training History — ${dayFormatter.format(Date(selectedDayMillis))}") }) }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .widthIn(max = 380.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        DatePicker(
                            state = datePickerState,
                            showModeToggle = true
                        )
                    }
                }
            }
            item {
                Text(
                    text = "Sessions on ${dayFormatter.format(Date(selectedDayMillis))}",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (filteredHistory.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillParentMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No trainings on ${dayFormatter.format(Date(selectedDayMillis))}")
                    }
                }
            } else {
                items(filteredHistory) { entry ->
                    val session = sessions.find { it.session.id == entry.sessionId }
                    val date = Date(entry.date)

                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            navController.navigate("historyDetail/${entry.sessionId}/${entry.date}")
                        }
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                text = session?.session?.title ?: "Unknown session",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text("Date: ${dateTimeFormatter.format(date)}")
                        }
                    }
                }
            }
        }
    }
}

private fun startOfDay(millis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun isSameDay(aMillis: Long, bMillis: Long): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = aMillis }
    val cb = Calendar.getInstance().apply { timeInMillis = bMillis }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}
