package ui.screens.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import data.local.UserProfile
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    onBack: (() -> Unit)? = null,
    onLogout: (() -> Unit)? = null
) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    val db = remember { FirebaseFirestore.getInstance() }
    val storage = remember { FirebaseStorage.getInstance() }

    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null || uid == null) return@rememberLauncherForActivityResult
        uploading = true
        val ref = storage.reference.child("users/$uid/profile.jpg")
        ref.putFile(uri)
            .addOnSuccessListener {
                ref.downloadUrl.addOnSuccessListener { dl ->
                    photoUrl = dl.toString()
                    db.collection("users").document(uid)
                        .update("photoUrl", photoUrl)
                        .addOnSuccessListener {
                            profile = profile?.copy(photoUrl = photoUrl)
                            scope.launch { snackbarHostState.showSnackbar("Profile photo updated") }
                            uploading = false
                        }
                        .addOnFailureListener { e ->
                            errorMsg = e.message
                            uploading = false
                        }
                }.addOnFailureListener { e ->
                    errorMsg = e.message
                    uploading = false
                }
            }
            .addOnFailureListener { e ->
                errorMsg = e.message
                uploading = false
            }
    }


    LaunchedEffect(uid) {
        if (uid == null) {
            loading = false
            return@LaunchedEffect
        }
        db.collection("users").document(uid)
            .get()
            .addOnSuccessListener { snap ->
                val p = snap.toObject(UserProfile::class.java)
                    ?: UserProfile(email = FirebaseAuth.getInstance().currentUser?.email.orEmpty())
                profile = p
                firstName = p.firstName
                lastName = p.lastName
                height = if (p.height > 0) p.height.toString() else ""
                weight = if (p.weight > 0) p.weight.toString() else ""
                photoUrl = p.photoUrl
                loading = false
            }
            .addOnFailureListener { e ->
                errorMsg = e.message
                loading = false
            }
    }

    if (loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (uid == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Not signed in.")
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit profile") },
                navigationIcon = {
                    onBack?.let {
                        IconButton(onClick = it) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    onLogout?.let {
                        IconButton(onClick = it) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    AsyncImage(
                        model = if (photoUrl.isNotBlank()) photoUrl else null,
                        contentDescription = "Profile photo",
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(Color.LightGray.copy(alpha = 0.3f)),
                    )
                    FilledTonalIconButton(
                        onClick = { imagePicker.launch("image/*") },
                        modifier = Modifier
                            .offset(x = 6.dp, y = 6.dp)
                            .size(36.dp),
                        enabled = !uploading
                    ) {
                        if (uploading) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Change photo")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = firstName,
                onValueChange = { firstName = it },
                label = { Text("First name") },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = lastName,
                onValueChange = { lastName = it },
                label = { Text("Last name") },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = height,
                    onValueChange = { if (it.length <= 3) height = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Height (cm)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = weight,
                    onValueChange = { if (it.length <= 3) weight = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { /* no-op */ }),
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    val h = height.toIntOrNull() ?: 0
                    val w = weight.toIntOrNull() ?: 0
                    val newProfile = profile?.copy(
                        firstName = firstName.trim(),
                        lastName = lastName.trim(),
                        height = h,
                        weight = w,
                        photoUrl = photoUrl
                    ) ?: UserProfile(
                        firstName = firstName.trim(),
                        lastName = lastName.trim(),
                        height = h,
                        weight = w,
                        email = FirebaseAuth.getInstance().currentUser?.email.orEmpty(),
                        photoUrl = photoUrl
                    )

                    saving = true
                    db.collection("users").document(uid)
                        .set(newProfile)
                        .addOnSuccessListener {
                            profile = newProfile
                            scope.launch { snackbarHostState.showSnackbar("Saved") }
                            saving = false
                        }
                        .addOnFailureListener { e ->
                            errorMsg = e.message
                            saving = false
                        }
                },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (saving) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Saving…")
                } else {
                    Text("Save changes")
                }
            }

            errorMsg?.let { msg ->
                LaunchedEffect(msg) {
                    snackbarHostState.showSnackbar(msg)
                    errorMsg = null
                }
            }
        }
    }
}
