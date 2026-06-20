package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

@Composable
fun MenuCliente(
    onInformacionPersonal: () -> Unit,
    onAyuda: () -> Unit,
    onMisPedidos: () -> Unit,
    onFavoritos: () -> Unit,
    onDirecciones: () -> Unit,
    onNotificaciones: () -> Unit,
    onInformacionLegal: () -> Unit,
    onLibroReclamaciones: () -> Unit,
    onCerrarSesionOtros: () -> Unit,
    onLogout: () -> Unit,
    onEliminarCuenta: () -> Unit,
    onClose: () -> Unit
) {
    val currentUser = FirebaseAuth.getInstance().currentUser
    val uid         = currentUser?.uid ?: ""

    var nombreUsuario by remember { mutableStateOf("") }
    var apodoUsuario   by remember { mutableStateOf("") }

    // ✅ Escucha en tiempo real para que el saludo se actualice al instante
    // si el usuario cambia su apodo en Información personal
    LaunchedEffect(uid) {
        if (uid.isEmpty()) return@LaunchedEffect
        FirebaseDatabase.getInstance().reference
            .child("clientes").child(uid)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    nombreUsuario = snapshot.child("nombre").getValue(String::class.java) ?: ""
                    apodoUsuario  = snapshot.child("apodo").getValue(String::class.java) ?: ""
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    // ✅ Si hay apodo, se usa en el saludo; si no, se usa el nombre
    val nombreParaSaludo = apodoUsuario.ifBlank { nombreUsuario }

    BoxWithConstraints {
        val alturaMaxima = this.maxHeight

        ModalDrawerSheet(
            drawerContainerColor = Color.White,
            modifier = Modifier.height(alturaMaxima)
        ) {
            Column(modifier = Modifier.height(alturaMaxima)) {

                // ── Encabezado verde (fijo, no hace scroll) ────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GreenDark)
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text       = if (nombreParaSaludo.isNotEmpty()) nombreParaSaludo.first().uppercase() else "C",
                            fontSize   = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color      = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text       = if (nombreParaSaludo.isNotEmpty()) "¡Hola, $nombreParaSaludo!" else "¡Hola!",
                        fontSize   = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color      = Color.White
                    )
                    Text(
                        text     = currentUser?.email ?: "",
                        fontSize = 12.sp,
                        color    = Color.White.copy(alpha = 0.8f)
                    )
                }

                // ── Resto del menú: SCROLLEABLE ─────────────────────────────────────
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    // ── Accesos rápidos: Información personal y Ayuda ─────────────────
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AccesoRapido(
                            icon    = Icons.Default.Person,
                            label   = "Información\npersonal",
                            onClick = { onInformacionPersonal(); onClose() },
                            modifier = Modifier.weight(1f)
                        )
                        AccesoRapido(
                            icon    = Icons.Default.HeadsetMic,
                            label   = "Ayuda",
                            onClick = { onAyuda(); onClose() },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = Color(0xFFEEEEEE))

                    // ── Sección Perfil ────────────────────────────────────────────────
                    MenuSeccion("Perfil")
                    MenuItemCliente(Icons.Default.LocationOn,   "Direcciones") { onDirecciones(); onClose() }
                    MenuItemCliente(Icons.Default.FavoriteBorder, "Favoritos") { onFavoritos(); onClose() }

                    // ── Sección Pedidos ───────────────────────────────────────────────
                    MenuSeccion("Pedidos")
                    MenuItemCliente(Icons.Default.ShoppingBag, "Mis pedidos") { onMisPedidos(); onClose() }

                    // ── Sección Configuración ─────────────────────────────────────────
                    MenuSeccion("Configuración")
                    MenuItemCliente(Icons.Default.Notifications, "Notificaciones")      { onNotificaciones(); onClose() }
                    MenuItemCliente(Icons.Default.Info,          "Información legal")   { onInformacionLegal(); onClose() }
                    MenuItemCliente(Icons.Default.MenuBook,      "Libro de reclamaciones") { onLibroReclamaciones(); onClose() }

                    HorizontalDivider(color = Color(0xFFEEEEEE))

                    // ── Sesión ────────────────────────────────────────────────────────
                    MenuItemCliente(Icons.AutoMirrored.Filled.ExitToApp, "Cerrar sesión en otros dispositivos") { onCerrarSesionOtros(); onClose() }
                    MenuItemCliente(Icons.AutoMirrored.Filled.ExitToApp, "Cerrar sesión") {
                        onClose()    // cierra el drawer primero
                        onLogout()   // luego ejecuta el logout real
                    }
                    MenuItemCliente(Icons.Default.DeleteOutline, "Eliminar cuenta", color = Color(0xFFD32F2F)) { onEliminarCuenta() }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AccesoRapido(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.3f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFF2F2F2))
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color(0xFF1A1A2E), modifier = Modifier.size(32.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(label, fontSize = 13.sp, textAlign = TextAlign.Center, color = Color(0xFF1A1A2E), lineHeight = 17.sp)
    }
}

@Composable
private fun MenuSeccion(titulo: String) {
    Text(
        text       = titulo,
        fontSize   = 13.sp,
        fontWeight = FontWeight.Bold,
        color      = Color.Black,
        modifier   = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
    )
}

@Composable
private fun MenuItemCliente(
    icon: ImageVector,
    label: String,
    color: Color = Color.Black,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(label, fontSize = 15.sp, color = color)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(20.dp))
    }
}