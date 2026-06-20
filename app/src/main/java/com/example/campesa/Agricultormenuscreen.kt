package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

// ── Menú lateral del agricultor ───────────────────────────────────────────────

@Composable
fun AgricultorMenuDrawer(
    onClose: () -> Unit,
    onInfoPersonal: () -> Unit,
    onConfiguracion: () -> Unit,
    onAcercaDe: () -> Unit,
    onLogout: () -> Unit
) {
    val uid    = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db     = FirebaseDatabase.getInstance().reference
    var nombre by remember { mutableStateOf("") }
    var email  by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser?.email ?: "") }

    LaunchedEffect(uid) {
        if (uid.isEmpty()) return@LaunchedEffect
        db.child("agricultores").child(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val n = snapshot.child("nombre").value as? String ?: ""
                    val a = snapshot.child("apellidos").value as? String ?: ""
                    nombre = if (a.isNotEmpty()) "$n $a" else n
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable { onClose() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.78f)
                .background(Color.White)
                .clickable(enabled = false) {}
        ) {
            // ── Header ────────────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GreenDark)
                    .statusBarsPadding()
                    .padding(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (nombre.isNotEmpty()) nombre.first().uppercaseChar().toString() else "A",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "¡Hola, ${nombre.split(" ").firstOrNull() ?: "Agricultor"}!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color.White
                )
                Text(
                    text = email,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Opciones ──────────────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                MenuOpcion(
                    icon     = Icons.Outlined.Person,
                    label    = "Información personal",
                    subtitulo = "Nombre, teléfono y apodo",
                    onClick  = { onInfoPersonal(); onClose() }
                )
                MenuOpcion(
                    icon     = Icons.Outlined.Settings,
                    label    = "Configuración",
                    subtitulo = "Notificaciones y preferencias",
                    onClick  = { onConfiguracion(); onClose() }
                )
                MenuOpcion(
                    icon     = Icons.Outlined.Info,
                    label    = "Acerca de",
                    subtitulo = "Información de Campesa",
                    onClick  = { onAcercaDe(); onClose() }
                )
            }

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            Spacer(modifier = Modifier.height(4.dp))

            // ── Cerrar sesión ─────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLogout() }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFEBEE)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Logout, contentDescription = null,
                        tint = Color(0xFFD32F2F), modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text("Cerrar sesión", fontSize = 15.sp, color = Color(0xFFD32F2F),
                    fontWeight = FontWeight.Medium)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun MenuOpcion(icon: ImageVector, label: String, subtitulo: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFE8F5E9)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = GreenDark, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
            Text(subtitulo, fontSize = 12.sp, color = Color.Gray)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null,
            tint = Color.LightGray, modifier = Modifier.size(18.dp))
    }
}

// ── Pantalla: Información personal ───────────────────────────────────────────

@Composable
fun InfoPersonalScreen(onBack: () -> Unit) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db  = FirebaseDatabase.getInstance().reference

    var nombre   by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var apodo    by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(true) }
    var guardando by remember { mutableStateOf(false) }
    var showSuccess by remember { mutableStateOf(false) }

    LaunchedEffect(uid) {
        db.child("agricultores").child(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    nombre   = snapshot.child("nombre").value as? String ?: ""
                    telefono = snapshot.child("telefono").value as? String ?: ""
                    apodo    = snapshot.child("apodo").value as? String ?: ""
                    cargando = false
                }
                override fun onCancelled(error: DatabaseError) { cargando = false }
            })
    }

    if (showSuccess) {
        AlertDialog(
            onDismissRequest = { showSuccess = false },
            title = { Text("✅ Guardado") },
            text  = { Text("Tu información fue actualizada correctamente.") },
            confirmButton = {
                Button(onClick = { showSuccess = false },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn)) {
                    Text("Aceptar", color = Color.White)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            Box(modifier = Modifier.fillMaxWidth().background(GreenDark)
                .statusBarsPadding().padding(vertical = 8.dp),
                contentAlignment = Alignment.Center) {
                IconButton(onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Text("Información personal", color = Color.White,
                    fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        if (cargando) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GreenDark)
            }
        } else {
            Column(
                modifier = Modifier.padding(padding).fillMaxSize()
                    .verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Avatar grande
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier.size(80.dp).clip(CircleShape).background(GreenDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (nombre.isNotEmpty()) nombre.first().uppercaseChar().toString() else "A",
                            fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

                        Text("Editar datos", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = GreenDark)

                        OutlinedTextField(
                            value = nombre, onValueChange = { nombre = it },
                            label = { Text("Nombre") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, tint = GreenDark) }
                        )

                        OutlinedTextField(
                            value = telefono, onValueChange = { if (it.length <= 9 && it.all { c -> c.isDigit() }) telefono = it },
                            label = { Text("Teléfono") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null, tint = GreenDark) }
                        )

                        OutlinedTextField(
                            value = apodo, onValueChange = { apodo = it },
                            label = { Text("Apodo (opcional)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                            leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null, tint = GreenDark) }
                        )
                    }
                }

                Button(
                    onClick = {
                        guardando = true
                        val updates = mapOf(
                            "nombre"   to nombre,
                            "telefono" to telefono,
                            "apodo"    to apodo
                        )
                        db.child("agricultores").child(uid).updateChildren(updates)
                            .addOnCompleteListener {
                                guardando   = false
                                showSuccess = true
                            }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = GoldenBtn),
                    enabled  = !guardando
                ) {
                    if (guardando) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                    else Text("Guardar cambios", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ── Pantalla: Configuración ───────────────────────────────────────────────────

@Composable
fun ConfiguracionAgricultorScreen(onBack: () -> Unit) {
    var notifPublicaciones by remember { mutableStateOf(true) }
    var notifPedidos       by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            Box(modifier = Modifier.fillMaxWidth().background(GreenDark)
                .statusBarsPadding().padding(vertical = 8.dp),
                contentAlignment = Alignment.Center) {
                IconButton(onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Text("Configuración", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Notificaciones", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GreenDark)

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(4.dp)) {

                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mis publicaciones", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text("Alertas cuando alguien compra tu producto", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = notifPublicaciones,
                            onCheckedChange = { notifPublicaciones = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GreenDark)
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mis pedidos", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text("Alertas de nuevos pedidos recibidos", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = notifPedidos,
                            onCheckedChange = { notifPedidos = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GreenDark)
                        )
                    }
                }
            }

            Text("Próximamente más opciones de configuración",
                fontSize = 12.sp, color = Color.Gray,
                modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

// ── Pantalla: Acerca de ───────────────────────────────────────────────────────

@Composable
fun AcercaDeScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            Box(modifier = Modifier.fillMaxWidth().background(GreenDark)
                .statusBarsPadding().padding(vertical = 8.dp),
                contentAlignment = Alignment.Center) {
                IconButton(onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Text("Acerca de", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Logo
            Box(modifier = Modifier.size(90.dp).clip(CircleShape).background(GreenDark),
                contentAlignment = Alignment.Center) {
                Text("🌾", fontSize = 44.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Campesa", fontWeight = FontWeight.Bold, fontSize = 28.sp, color = GreenDark)
            Text("Del campo a tu mesa, directo del agricultor",
                fontSize = 14.sp, color = Color.Gray,
                modifier = Modifier.padding(horizontal = 32.dp))

            Spacer(modifier = Modifier.height(24.dp))

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {

                    InfoRow(label = "Versión", valor = "1.0.0")
                    HorizontalDivider()
                    InfoRow(label = "Empresa", valor = "Campesa S.A.C.")
                    HorizontalDivider()
                    InfoRow(label = "País", valor = "Perú")
                    HorizontalDivider()
                    InfoRow(label = "Contacto", valor = "soporte@campesa.pe")
                    HorizontalDivider()
                    InfoRow(label = "Sitio web", valor = "www.campesa.pe")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Nuestra misión", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = GreenDark)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Conectamos a agricultores peruanos con consumidores directamente, " +
                                "eliminando intermediarios para que el campo llegue fresco a tu mesa " +
                                "y el agricultor reciba una retribución justa por su trabajo.",
                        fontSize = 13.sp, color = Color.DarkGray, lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text("© 2024 Campesa. Todos los derechos reservados.",
                fontSize = 11.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun InfoRow(label: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 14.sp, color = Color.Gray)
        Text(valor, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.Black)
    }
}