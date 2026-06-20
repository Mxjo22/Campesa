package com.example.campesa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InformacionPersonalScreen(onBack: () -> Unit) {
    val auth  = FirebaseAuth.getInstance()
    val uid   = auth.currentUser?.uid ?: ""
    val dbRef = FirebaseDatabase.getInstance().reference.child("clientes").child(uid)

    var nombre        by remember { mutableStateOf("") }
    var apellidos     by remember { mutableStateOf("") }
    var telefono      by remember { mutableStateOf("") }
    var email         by remember { mutableStateOf(auth.currentUser?.email ?: "") }
    var cargando      by remember { mutableStateOf(true) }
    var snackMessage  by remember { mutableStateOf<String?>(null) }
    val snackState    = remember { SnackbarHostState() }

    // Diálogos
    var editandoTelefono by remember { mutableStateOf(false) }
    var editandoEmail    by remember { mutableStateOf(false) }
    var nuevoTelefono    by remember { mutableStateOf("") }
    var nuevoEmail       by remember { mutableStateOf("") }
    var passwordActual   by remember { mutableStateOf("") }
    var guardando        by remember { mutableStateOf(false) }

    // ✅ Listener en tiempo real: se actualiza solo si cambias de cuenta (uid cambia)
    LaunchedEffect(uid) {
        if (uid.isEmpty()) { cargando = false; return@LaunchedEffect }
        dbRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                nombre    = snapshot.child("nombre").getValue(String::class.java)    ?: ""
                apellidos = snapshot.child("apellidos").getValue(String::class.java) ?: ""
                telefono  = snapshot.child("telefono").getValue(String::class.java)  ?: ""
                cargando  = false
            }
            override fun onCancelled(error: DatabaseError) { cargando = false }
        })
    }

    // Mantener email sincronizado con FirebaseAuth (por si se reautentica)
    LaunchedEffect(uid) {
        email = auth.currentUser?.email ?: ""
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let { snackState.showSnackbar(it); snackMessage = null }
    }

    // ── Diálogo: editar teléfono ────────────────────────────────────────────
    if (editandoTelefono) {
        AlertDialog(
            onDismissRequest = { editandoTelefono = false },
            title = { Text("Editar número de celular", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                OutlinedTextField(
                    value           = nuevoTelefono,
                    onValueChange   = { nuevoTelefono = it },
                    label           = { Text("Número de celular") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine      = true,
                    colors          = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                    modifier        = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        guardando = true
                        dbRef.child("telefono").setValue(nuevoTelefono.trim())
                            .addOnSuccessListener {
                                guardando = false
                                editandoTelefono = false
                                snackMessage = "Número actualizado"
                            }
                            .addOnFailureListener {
                                guardando = false
                                snackMessage = "Error al guardar"
                            }
                    },
                    enabled = nuevoTelefono.isNotBlank() && !guardando,
                    colors  = ButtonDefaults.buttonColors(containerColor = GreenDark)
                ) {
                    if (guardando) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                    else Text("Guardar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { editandoTelefono = false }) { Text("Cancelar", color = Color.Gray) }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    // ── Diálogo: editar email (requiere reautenticación) ───────────────────
    if (editandoEmail) {
        AlertDialog(
            onDismissRequest = { editandoEmail = false },
            title = { Text("Editar correo electrónico", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Por seguridad, ingresa tu contraseña actual para confirmar el cambio.",
                        fontSize = 12.sp, color = Color.Gray
                    )
                    OutlinedTextField(
                        value           = nuevoEmail,
                        onValueChange   = { nuevoEmail = it },
                        label           = { Text("Nuevo correo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine      = true,
                        colors          = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                        modifier        = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value           = passwordActual,
                        onValueChange   = { passwordActual = it },
                        label           = { Text("Contraseña actual") },
                        singleLine      = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        colors          = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                        modifier        = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val user = auth.currentUser
                        val currentEmail = user?.email ?: return@Button
                        if (user == null || nuevoEmail.isBlank() || passwordActual.isBlank()) return@Button

                        guardando = true
                        val credential = EmailAuthProvider.getCredential(currentEmail, passwordActual)
                        user.reauthenticate(credential)
                            .addOnSuccessListener {
                                user.verifyBeforeUpdateEmail(nuevoEmail.trim())
                                    .addOnSuccessListener {
                                        guardando = false
                                        editandoEmail = false
                                        snackMessage = "Te enviamos un correo de verificación a $nuevoEmail"
                                    }
                                    .addOnFailureListener {
                                        guardando = false
                                        snackMessage = "Error: ${it.message}"
                                    }
                            }
                            .addOnFailureListener {
                                guardando = false
                                snackMessage = "Contraseña incorrecta"
                            }
                    },
                    enabled = nuevoEmail.isNotBlank() && passwordActual.isNotBlank() && !guardando,
                    colors  = ButtonDefaults.buttonColors(containerColor = GreenDark)
                ) {
                    if (guardando) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                    else Text("Guardar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { editandoEmail = false }) { Text("Cancelar", color = Color.Gray) }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackState) },
        topBar = {
            TopAppBar(
                title = { Text("Información personal", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = Color.Black)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->

        if (cargando) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GreenDark)
            }
            return@Scaffold
        }

        Column(modifier = Modifier.padding(padding).padding(horizontal = 20.dp, vertical = 8.dp)) {

            // ── Mis datos personales (no editable aquí) ────────────────────────
            FilaInfo(
                icon      = Icons.Default.Person,
                titulo    = "Mis datos personales",
                subtitulo = "${nombre.ifEmpty { "—" }} ${apellidos}".trim(),
                trailing  = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.Gray) },
                onClick   = { /* opcional: navegar a un detalle de solo lectura si quieres */ }
            )

            HorizontalDivider(color = Color(0xFFF0F0F0))

            // ── Número de celular ────────────────────────────────────────────
            FilaInfo(
                icon      = Icons.Default.Smartphone,
                titulo    = "Número de celular",
                subtitulo = telefono.ifEmpty { "No registrado" },
                trailing  = {
                    TextButton(onClick = {
                        nuevoTelefono = telefono
                        editandoTelefono = true
                    }) {
                        Text("Editar", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            )

            HorizontalDivider(color = Color(0xFFF0F0F0))

            // ── E-mail ───────────────────────────────────────────────────────
            FilaInfo(
                icon      = Icons.Default.Email,
                titulo    = "E-mail",
                subtitulo = email.ifEmpty { "No registrado" },
                trailing  = {
                    TextButton(onClick = {
                        nuevoEmail = ""
                        passwordActual = ""
                        editandoEmail = true
                    }) {
                        Text("Editar", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            )

            HorizontalDivider(color = Color(0xFFF0F0F0))
        }
    }
}

// ── Fila reutilizable estilo "lista de configuración" ────────────────────────

@Composable
private fun FilaInfo(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    titulo: String,
    subtitulo: String,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null, tint = Color.Black, modifier = Modifier.size(22.dp).padding(top = 2.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.Black)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitulo, fontSize = 13.sp, color = Color.Gray)
        }
        Spacer(modifier = Modifier.width(8.dp))
        trailing()
    }
}