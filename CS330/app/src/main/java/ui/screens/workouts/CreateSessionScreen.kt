package ui.screens.workouts

import android.annotation.SuppressLint
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import data.local.Exercise
import ui.screens.session.SessionViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.layout.positionInWindow
import kotlinx.coroutines.launch

@SuppressLint("MutableCollectionMutableState")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun CreateSessionScreen(
    navController: NavController,
    onGoToRun: (Long) -> Unit,
    vm: SessionViewModel = viewModel()
) {
    var title by rememberSaveable { mutableStateOf("") }
    var titleError by remember { mutableStateOf(false) }

    val selectedIds = remember { mutableStateListOf<Long>() }

    val savedStateHandle = navController.currentBackStackEntry?.savedStateHandle
    val picked by savedStateHandle
        ?.getStateFlow("selectedExercises", arrayListOf<Long>())
        ?.collectAsState()
        ?: remember { mutableStateOf(arrayListOf<Long>()) }

    val allExercises by vm.exercises.collectAsState()

    LaunchedEffect(picked) {
        if (picked.isNotEmpty()) {
            selectedIds.clear()
            picked.distinct().forEach { selectedIds.add(it) }
            savedStateHandle?.remove<ArrayList<Long>>("selectedExercises")
        }
    }

    val focus = androidx.compose.ui.platform.LocalFocusManager.current

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("New session") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (titleError && it.isNotBlank()) titleError = false
                },
                label = { Text("Session name") },
                modifier = Modifier.fillMaxWidth(),
                isError = titleError,
                supportingText = {
                    if (titleError) Text("Please enter a session name")
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() })
            )


            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        navController.currentBackStackEntry
                            ?.savedStateHandle
                            ?.set("preselectedExercises", ArrayList(selectedIds))
                        navController.navigate("exercisePicker")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (selectedIds.isEmpty()) "Choose Exercises"
                        else "Chosen: ${selectedIds.size}"
                    )
                }

                if (selectedIds.isNotEmpty()) {
                    OutlinedIconButton(onClick = { selectedIds.clear() }) {
                        Icon(Icons.Default.ClearAll, contentDescription = "Clear all")
                    }
                }
            }

            if (selectedIds.isNotEmpty()) {
                val selectedModelsShort = selectedIds.mapNotNull { id ->
                    allExercises.find { it.id == id }?.let { ex ->
                        Triple(id, ex.name, ex.muscleGroup)
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectedModelsShort.take(6).forEach { (_, name, _) ->
                        AssistChip(onClick = {}, enabled = false, label = { Text(name) })
                    }
                    if (selectedModelsShort.size > 6) {
                        AssistChip(onClick = {}, enabled = false, label = { Text("+${selectedModelsShort.size - 6}") })
                    }
                }

                HorizontalDivider(Modifier.padding(top = 4.dp))


                SelectedExercisesReorderableList(
                    selectedIds = selectedIds,
                    allExercises = allExercises,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Total exercises: ${selectedIds.size}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        enabled = title.trim().isNotBlank() && selectedIds.isNotEmpty(),
                        onClick = {
                            if (title.isBlank()) {
                                titleError = true
                                return@Button
                            }
                            vm.createSessionWithExercises(
                                exerciseIdsInOrder = selectedIds.toList(),
                                title = title.trim()
                            ) { newId ->
                                onGoToRun(newId)
                            }
                        }
                    ) {
                        Text("Create & Start")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SelectedExercisesReorderableList(
    selectedIds: SnapshotStateList<Long>,
    allExercises: List<Exercise>,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var listWindowY by remember { mutableStateOf(0f) }

    var draggingId by remember { mutableStateOf<Long?>(null) }

    val selectedModels = selectedIds.mapNotNull { id ->
        allExercises.find { it.id == id }?.let { ex ->
            Triple(id, ex.name, ex.muscleGroup)
        }
    }

    fun findTargetIndex(localY: Float): Int? {
        val layoutInfo = listState.layoutInfo
        val items = layoutInfo.visibleItemsInfo
        if (items.isEmpty()) return null
        val absoluteY = localY + layoutInfo.viewportStartOffset
        val target = items.minByOrNull { info ->
            val mid = (info.offset + info.size / 2).toFloat()
            kotlin.math.abs(mid - absoluteY)
        } ?: return null
        return target.index
    }

    fun moveItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        if (fromIndex !in selectedIds.indices || toIndex !in selectedIds.indices) return
        val id = selectedIds.removeAt(fromIndex)
        selectedIds.add(toIndex, id)
    }

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .heightIn(max = 380.dp)
            .onGloballyPositioned { coords ->
                listWindowY = coords.positionInWindow().y
            }
    ) {
        itemsIndexed(
            items = selectedModels,
            key = { _, item -> item.first }
        ) { index, (id, name, group) ->

            val isDragging = draggingId == id

            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItemPlacement(),
                colors = if (isDragging)
                    CardDefaults.elevatedCardColors() else CardDefaults.cardColors()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        AssistChip(onClick = {}, enabled = false, label = {
                            Text(group.name)
                        })
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        var handleWindowY by remember { mutableStateOf(0f) }

                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = "Reorder",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    handleWindowY = coords.positionInWindow().y
                                }
                                .pointerInput(selectedIds, listState) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggingId = id
                                        },
                                        onDragCancel = {
                                            draggingId = null
                                        },
                                        onDragEnd = {
                                            draggingId = null
                                        },
                                        onDrag = { change, _ ->

                                            val yInWindow = handleWindowY + change.position.y

                                            val localYInList = yInWindow - listWindowY

                                            val targetIndex = findTargetIndex(localYInList)
                                            val fromIndex = selectedIds.indexOf(id)
                                            if (targetIndex != null && targetIndex != fromIndex) {
                                                moveItem(fromIndex, targetIndex)
                                            }

                                            val edge = 60f
                                            val yInList = localYInList
                                            if (yInList < edge) {
                                                scope.launch { listState.scrollBy(-20f) }
                                            } else if ((listState.layoutInfo.viewportEndOffset - yInList) < edge) {
                                                scope.launch { listState.scrollBy(20f) }
                                            }

                                            change.consume()
                                        }
                                    )
                                }
                        )

                        Spacer(Modifier.width(4.dp))

                        IconButton(onClick = { selectedIds.remove(id) }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove")
                        }
                    }
                }
            }
        }
    }
}
