package com.example.campesa

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

// ── Validaciones ──────────────────────────────────────────────────────────────

fun validarTelefono(tel: String): String {
    if (tel.isEmpty()) return "El teléfono es obligatorio"
    if (!tel.startsWith("9")) return "El teléfono debe empezar con 9"
    if (tel.length != 9) return "El teléfono debe tener exactamente 9 dígitos"
    return ""
}

fun validarDocumento(tipo: String, numero: String): String {
    if (numero.isEmpty()) return "El número de documento es obligatorio"
    val limite = if (tipo == "DNI") 8 else 12
    if (numero.length != limite) return "El $tipo debe tener $limite dígitos"
    return ""
}

fun validarEmail(email: String): String {
    if (email.isEmpty()) return "El correo es obligatorio"
    val regex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    if (!regex.matches(email.trim())) return "Ingresa un correo válido (ejemplo@correo.com)"
    return ""
}

fun validarPassword(pass: String): List<String> {
    val errores = mutableListOf<String>()
    if (pass.length < 7)
        errores.add("• Mínimo 7 caracteres")
    if (!pass.any { it in 'A'..'Z' })
        errores.add("• Al menos una mayúscula (A-Z)")
    if (!pass.any { it in 'a'..'z' })
        errores.add("• Al menos una minúscula (a-z)")
    if (!pass.any { it in '0'..'9' })
        errores.add("• Al menos un número (0-9)")
    if (!pass.any { "!@#\$%^&*()_+-=[]{}|;':\",./<>?".contains(it) })
        errores.add("• Al menos un carácter especial (!@#\$...)")
    return errores
}

// ── Pantalla principal ────────────────────────────────────────────────────────

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onRegisterSuccess: (role: String) -> Unit,
    onLoginClick: () -> Unit
) {
    val mAuth        = remember { FirebaseAuth.getInstance() }
    val db           = remember { FirebaseDatabase.getInstance().reference }
    val focusManager = LocalFocusManager.current

    var selectedRole    by remember { mutableStateOf("cliente") }
    var nombre          by remember { mutableStateOf("") }
    var apellidos       by remember { mutableStateOf("") }
    var tipoDoc         by remember { mutableStateOf("DNI") }
    var numeroDoc       by remember { mutableStateOf("") }
    var dropdownOpen    by remember { mutableStateOf(false) }
    var direccion       by remember { mutableStateOf("") }
    var telefono        by remember { mutableStateOf("") }
    var email           by remember { mutableStateOf("") }
    var password        by remember { mutableStateOf("") }
    var showPass        by remember { mutableStateOf(false) }
    var isLoading       by remember { mutableStateOf(false) }
    var errorMsg        by remember { mutableStateOf("") }
    var showSuccess     by remember { mutableStateOf(false) }
    var intentoRegistro by remember { mutableStateOf(false) }

    val limiteDoc   = if (tipoDoc == "DNI") 8 else 12
    val passErrores = validarPassword(password)
    val passOk      = passErrores.isEmpty()
    val emailError  = if (intentoRegistro) validarEmail(email) else ""

    // Diálogo de éxito → redirige a WelcomeScreen
    if (showSuccess) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("✅ ¡Cuenta creada!") },
            text  = {
                Text("Tu cuenta fue registrada exitosamente como ${selectedRole.replaceFirstChar { it.uppercase() }}.\n\nAhora inicia sesión con tus datos.")
            },
            confirmButton = {
                Button(
                    onClick = { onRegisterSuccess(selectedRole) },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn)
                ) {
                    Text("Ir a inicio de sesión", color = Color.White)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(colors = listOf(GreenDark, GreenMid, GreenDark)))
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.padding(16.dp).statusBarsPadding().align(Alignment.TopStart)
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            Text("Crear cuenta", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Únete a Campesa 🌱", color = WhiteAlpha, fontSize = 14.sp)

            Spacer(modifier = Modifier.height(24.dp))

            // ── Selector de rol ──────────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("cliente" to "🛒 Cliente", "agricultor" to "👨‍🌾 Agricultor").forEach { (rol, label) ->
                    Button(
                        onClick = { selectedRole = rol },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedRole == rol) GoldenBtn else Color.Transparent
                        ),
                        border = BorderStroke(2.dp, if (selectedRole == rol) GoldenBtn else Color.White)
                    ) {
                        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Nombre ───────────────────────────────────────────────────────
            CampoTexto(
                valor = nombre,
                placeholder = "Nombre",
                error = if (intentoRegistro && nombre.isBlank()) "El nombre es obligatorio" else "",
                imeAction = ImeAction.Next,
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                onValorChange = { nombre = it }
            )

            // ── Apellidos ────────────────────────────────────────────────────
            CampoTexto(
                valor = apellidos,
                placeholder = "Apellidos",
                error = if (intentoRegistro && apellidos.isBlank()) "Los apellidos son obligatorios" else "",
                imeAction = ImeAction.Next,
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                onValorChange = { apellidos = it }
            )

            // ── Tipo de documento ────────────────────────────────────────────
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = tipoDoc,
                    onValueChange = {},
                    readOnly = true,
                    placeholder = { Text("Tipo de documento") },
                    trailingIcon = {
                        IconButton(onClick = { dropdownOpen = true }) {
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = GreenDark)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor      = GoldenBtn,
                        unfocusedBorderColor    = Color.Transparent,
                        focusedContainerColor   = Color(0xFFF0EDE4),
                        unfocusedContainerColor = Color(0xFFF0EDE4)
                    )
                )
                DropdownMenu(
                    expanded = dropdownOpen,
                    onDismissRequest = { dropdownOpen = false }
                ) {
                    listOf("DNI", "Carnet de extranjería").forEach { tipo ->
                        DropdownMenuItem(
                            text = { Text(tipo) },
                            onClick = { tipoDoc = tipo; numeroDoc = ""; dropdownOpen = false }
                        )
                    }
                }
            }

            // ── Número de documento ──────────────────────────────────────────
            Spacer(modifier = Modifier.height(8.dp))
            val docError = if (intentoRegistro) validarDocumento(tipoDoc, numeroDoc) else ""
            OutlinedTextField(
                value = numeroDoc,
                onValueChange = { if (it.length <= limiteDoc && it.all { c -> c.isDigit() }) numeroDoc = it },
                placeholder = { Text(if (tipoDoc == "DNI") "8 dígitos" else "12 dígitos") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                isError = docError.isNotEmpty(),
                supportingText = if (docError.isNotEmpty()) {
                    { Text(docError, color = Color(0xFFFF6B6B)) }
                } else {
                    { Text("${numeroDoc.length}/$limiteDoc dígitos", color = Color.Gray, fontSize = 11.sp) }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor      = GoldenBtn,
                    unfocusedBorderColor    = Color.Transparent,
                    focusedContainerColor   = Color(0xFFF0EDE4),
                    unfocusedContainerColor = Color(0xFFF0EDE4)
                ),
                singleLine = true
            )

            // ── Dirección ────────────────────────────────────────────────────
            CampoTexto(
                valor = direccion,
                placeholder = "Dirección",
                error = if (intentoRegistro && direccion.isBlank()) "La dirección es obligatoria" else "",
                imeAction = ImeAction.Next,
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                onValorChange = { direccion = it }
            )

            // ── Teléfono ─────────────────────────────────────────────────────
            Spacer(modifier = Modifier.height(8.dp))
            val telError = if (intentoRegistro) validarTelefono(telefono) else ""
            OutlinedTextField(
                value = telefono,
                onValueChange = { if (it.length <= 9 && it.all { c -> c.isDigit() }) telefono = it },
                placeholder = { Text("Teléfono (9 dígitos, empieza con 9)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                isError = telError.isNotEmpty(),
                supportingText = if (telError.isNotEmpty()) {
                    { Text(telError, color = Color(0xFFFF6B6B)) }
                } else null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor      = GoldenBtn,
                    unfocusedBorderColor    = Color.Transparent,
                    focusedContainerColor   = Color(0xFFF0EDE4),
                    unfocusedContainerColor = Color(0xFFF0EDE4)
                ),
                singleLine = true
            )

            // ── Correo ───────────────────────────────────────────────────────
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = { Text("Correo electrónico", color = Color.Gray) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                isError = emailError.isNotEmpty(),
                supportingText = if (emailError.isNotEmpty()) {
                    { Text(emailError, color = Color(0xFFFF6B6B)) }
                } else null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor      = GoldenBtn,
                    unfocusedBorderColor    = Color.Transparent,
                    focusedContainerColor   = Color(0xFFF0EDE4),
                    unfocusedContainerColor = Color(0xFFF0EDE4)
                ),
                singleLine = true
            )

            // ── Contraseña ───────────────────────────────────────────────────
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text("Contraseña") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                trailingIcon = {
                    IconButton(onClick = { showPass = !showPass }) {
                        Icon(
                            imageVector = if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                            tint = GreenDark
                        )
                    }
                },
                isError = intentoRegistro && !passOk,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor      = GoldenBtn,
                    unfocusedBorderColor    = Color.Transparent,
                    focusedContainerColor   = Color(0xFFF0EDE4),
                    unfocusedContainerColor = Color(0xFFF0EDE4)
                ),
                singleLine = true
            )

            // Indicaciones de contraseña
            if (password.isNotEmpty() && !passOk) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x22FF0000), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text("La contraseña necesita:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    passErrores.forEach { hint ->
                        Text(hint, color = Color(0xFFFFCCCC), fontSize = 12.sp)
                    }
                }
            } else if (password.isNotEmpty() && passOk) {
                Spacer(modifier = Modifier.height(6.dp))
                Text("✅ Contraseña segura", color = Color(0xFF90EE90), fontSize = 12.sp)
            }

            // ── Error general ────────────────────────────────────────────────
            if (errorMsg.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorMsg, color = Color(0xFFFF6B6B), fontSize = 13.sp, textAlign = TextAlign.Center)
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Botón Registrar ──────────────────────────────────────────────
            Button(
                onClick = {
                    focusManager.clearFocus()
                    intentoRegistro = true
                    val telErr   = validarTelefono(telefono)
                    val docErr   = validarDocumento(tipoDoc, numeroDoc)
                    val emailErr = validarEmail(email)

                    if (nombre.isBlank() || apellidos.isBlank() || direccion.isBlank()) {
                        errorMsg = "Completa todos los campos obligatorios"
                        return@Button
                    }
                    if (emailErr.isNotEmpty()) { errorMsg = emailErr; return@Button }
                    if (telErr.isNotEmpty())   { errorMsg = telErr;   return@Button }
                    if (docErr.isNotEmpty())   { errorMsg = docErr;   return@Button }
                    if (!passOk)               { errorMsg = "Corrige los errores en la contraseña"; return@Button }

                    errorMsg  = ""
                    isLoading = true

                    mAuth.createUserWithEmailAndPassword(email.trim(), password)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                val uid      = mAuth.currentUser?.uid ?: ""
                                val userData = mapOf(
                                    "nombre"    to nombre,
                                    "apellidos" to apellidos,
                                    "tipoDoc"   to tipoDoc,
                                    "numeroDoc" to numeroDoc,
                                    "direccion" to direccion,
                                    "telefono"  to telefono,
                                    "email"     to email.trim(),
                                    "role"      to selectedRole
                                )
                                // Guarda en Firebase Realtime Database
                                val coleccion = if (selectedRole == "agricultor") "agricultores" else "clientes"
                                db.child(coleccion).child(uid).setValue(userData)
                                    .addOnCompleteListener {
                                        isLoading   = false
                                        mAuth.signOut() // cierra sesión para que inicie manualmente
                                        showSuccess  = true
                                    }
                            } else {
                                isLoading = false
                                errorMsg  = when {
                                    task.exception?.message?.contains("email") == true ->
                                        "El correo ya está registrado o es inválido"
                                    task.exception?.message?.contains("password") == true ->
                                        "La contraseña no cumple los requisitos"
                                    else -> task.exception?.message ?: "Error al registrar"
                                }
                            }
                        }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Registrar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("¿Ya tienes cuenta? ", color = WhiteAlpha, fontSize = 14.sp)
                TextButton(onClick = onLoginClick) {
                    Text("Inicia sesión", color = Color(0xFFF5C842), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ── Campo reutilizable ────────────────────────────────────────────────────────

@Composable
fun CampoTexto(
    valor: String,
    placeholder: String,
    error: String = "",
    teclado: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onNext: () -> Unit = {},
    onValorChange: (String) -> Unit
) {
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
        value = valor,
        onValueChange = onValorChange,
        placeholder = { Text(placeholder, color = Color.Gray) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = teclado, imeAction = imeAction),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
        isError = error.isNotEmpty(),
        supportingText = if (error.isNotEmpty()) {
            { Text(error, color = Color(0xFFFF6B6B)) }
        } else null,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor      = GoldenBtn,
            unfocusedBorderColor    = Color.Transparent,
            focusedContainerColor   = Color(0xFFF0EDE4),
            unfocusedContainerColor = Color(0xFFF0EDE4)
        ),
        singleLine = true
    )
}

@Preview(showBackground = true)
@Composable
fun RegisterScreenPreview() {
    RegisterScreen(onBack = {}, onRegisterSuccess = {}, onLoginClick = {})
}