package ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(
    vm: AuthViewModel,
    onRegisterClick: () -> Unit,
    onLoggedIn: () -> Unit
) {
    val state by vm.state.collectAsState()

    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }

    LaunchedEffect(state) {
        if (state is AuthState.Authenticated) onLoggedIn()
    }

    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.spacedBy(12.dp)) {
        Text("Login", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            pass, { pass = it }, label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { vm.signIn(email, pass) },
            enabled = email.isNotBlank() && pass.length >= 8,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (state is AuthState.Loading) "Loading..." else "Sign in") }

        TextButton(onClick = onRegisterClick, modifier = Modifier.fillMaxWidth()) {
            Text("Create account")
        }

        if (state is AuthState.Error) {
            Text((state as AuthState.Error).msg, color = MaterialTheme.colorScheme.error)
        }
    }
}
@Composable
fun RegisterScreen(
    vm: AuthViewModel,
    onBackToLogin: () -> Unit,
    onRegistered: () -> Unit
) {
    val state by vm.state.collectAsState()

    var firstName by remember { mutableStateOf("") }
    var lastName  by remember { mutableStateOf("") }
    var height    by remember { mutableStateOf("") }
    var weight    by remember { mutableStateOf("") }
    var email     by remember { mutableStateOf("") }
    var pass      by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state) {
        if (state is AuthState.Authenticated) onRegistered()
    }

    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.spacedBy(12.dp)) {
        Text("Create account", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(firstName, { firstName = it }, label = { Text("Ime") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(lastName,  { lastName  = it }, label = { Text("Prezime") }, modifier = Modifier.fillMaxWidth())


        OutlinedTextField(
            value = height,
            onValueChange = { input -> height = input.filter { it in '0'..'9' } },
            label = { Text("Height (cm)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                imeAction = androidx.compose.ui.text.input.ImeAction.Next
            )
        )

        OutlinedTextField(
            value = weight,
            onValueChange = { input -> weight = input.filter { it in '0'..'9' } },
            label = { Text("Weight (kg)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                imeAction = androidx.compose.ui.text.input.ImeAction.Next
            )
        )

        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            pass, { pass = it }, label = { Text("Password (min 8)") },
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
        )

        val formValid = firstName.isNotBlank() && lastName.isNotBlank() &&
                email.isNotBlank() && pass.length >= 8 &&
                height.isNotBlank() && weight.isNotBlank()

        Button(
            onClick = {
                formError = null
                val h = height.toIntOrNull()
                val w = weight.toIntOrNull()
                if (h == null) { formError = "Height must be number (0–9)"; return@Button }
                if (w == null) { formError = "Weight must be number (0–9)"; return@Button }

                vm.signUpWithProfile(
                    email = email,
                    pass = pass,
                    firstName = firstName.trim(),
                    lastName = lastName.trim(),
                    height = h,
                    weight = w
                )
            },
            enabled = formValid && state !is AuthState.Loading,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (state is AuthState.Loading) "Loading..." else "Create") }

        TextButton(onClick = onBackToLogin) { Text("I already have an account") }

        formError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (state is AuthState.Error) {
            Text((state as AuthState.Error).msg, color = MaterialTheme.colorScheme.error)
        }
    }
}
