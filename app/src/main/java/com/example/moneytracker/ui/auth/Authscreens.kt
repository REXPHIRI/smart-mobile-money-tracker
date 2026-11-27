package com.example.moneytracker.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, label: String) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        singleLine = true, shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
            }
        }
    )
}

@Composable
private fun AuthLayout(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF4527A0), Color(0xFF283593))))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Brand header
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.AccountBalanceWallet, null, tint = Color.White,
                    modifier = Modifier.size(38.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text("Money Tracker", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Know where your money goes", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
            Spacer(Modifier.height(28.dp))

            // Form card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(subtitle, fontSize = 13.sp, color = Color.Gray)
                    content()
                }
            }
        }
    }
}

@Composable
fun LoginScreen(vm: AuthViewModel, onSuccess: () -> Unit, onGoToSignUp: () -> Unit) {
    val state by vm.state.collectAsState()
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    LaunchedEffect(state.success) { if (state.success) { vm.clearState(); onSuccess() } }

    AuthLayout("Welcome back", "Log in with your email or username") {
        OutlinedTextField(identifier, { identifier = it }, label = { Text("Email or username") },
            singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
        PasswordField(password, { password = it }, "Password")
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
        Button(onClick = { vm.login(identifier, password) }, enabled = !state.loading,
            modifier = Modifier.fillMaxWidth().height(50.dp)) {
            if (state.loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp,
                color = Color.White)
            else Text("Log in", fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = { vm.clearState(); onGoToSignUp() },
            modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("No account? Sign up")
        }
    }
}

@Composable
fun SignUpScreen(vm: AuthViewModel, onSuccess: () -> Unit, onGoToLogin: () -> Unit) {
    val state by vm.state.collectAsState()
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    LaunchedEffect(state.success) { if (state.success) { vm.clearState(); onSuccess() } }

    AuthLayout("Create account", "Sign up to start tracking your money") {
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth())
        OutlinedTextField(username, { username = it }, label = { Text("Username") },
            singleLine = true, shape = RoundedCornerShape(14.dp),
            supportingText = { Text("Letters, numbers, _ and . only") },
            modifier = Modifier.fillMaxWidth())
        PasswordField(password, { password = it }, "Password (6+ characters)")
        PasswordField(confirm, { confirm = it }, "Confirm password")
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
        Button(onClick = { vm.signUp(email, username, password, confirm) }, enabled = !state.loading,
            modifier = Modifier.fillMaxWidth().height(50.dp)) {
            if (state.loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp,
                color = Color.White)
            else Text("Sign up", fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = { vm.clearState(); onGoToLogin() },
            modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Already have an account? Log in")
        }
    }
}