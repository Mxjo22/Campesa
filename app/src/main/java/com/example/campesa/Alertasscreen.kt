package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

// ── Modelo de notificación ────────────────────────────────────────────────────

data class Notificacion(
    val id: String       = "",
    val tipo: String     = "",   // "pedido", "promo", "precio"
    val titulo: String   = "",
    val mensaje: String  = "",
    val leida: Boolean   = false,
    val timestamp: Long  = 0L
)

// ── Pantalla de Alertas ───────────────────────────────────────────────────────

@Composable
fun AlertasScreen(uid: String) {
    val db             = remember { FirebaseDatabase.getInstance().reference }
    var notificaciones by remember { mutableStateOf<List<Notificacion>>(emptyList()) }
    var cargando       by remember { mutableStateOf(true) }

    // Cargar notificaciones del usuario desde Firebase
    LaunchedEffect(uid) {
        if (uid.isEmpty()) { cargando = false; return@LaunchedEffect }

        db.child("notificaciones").child(uid)
            .orderByChild("timestamp")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val lista = mutableListOf<Notificacion>()
                    snapshot.children.forEach { child ->
                        val notif = Notificacion(
                            id        = child.key ?: "",
                            tipo      = child.child("tipo").value as? String ?: "",
                            titulo    = child.child("titulo").value as? String ?: "",
                            mensaje   = child.child("mensaje").value as? String ?: "",
                            leida     = child.child("leida").value as? Boolean ?: false,
                            timestamp = (child.child("timestamp").value as? Long) ?: 0L
                        )
                        lista.add(0, notif) // más reciente primero
                    }
                    notificaciones = lista
                    cargando       = false
                }
                override fun onCancelled(error: DatabaseError) { cargando = false }
            })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F0))
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Text(
                text       = "Notificaciones",
                fontWeight = FontWeight.Bold,
                fontSize   = 20.sp,
                color      = GreenDark
            )
        }

        when {
            cargando -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GreenDark)
                }
            }
            notificaciones.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔔", fontSize = 64.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Sin notificaciones",
                            fontWeight = FontWeight.Bold,
                            fontSize   = 18.sp
                        )
                        Text(
                            "Aquí verás alertas de tus pedidos,\npromos y precios.",
                            color     = Color.Gray,
                            fontSize  = 14.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier            = Modifier.fillMaxSize(),
                    contentPadding      = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notificaciones) { notif ->
                        TarjetaNotificacion(
                            notif  = notif,
                            onLeer = {
                                if (!notif.leida) {
                                    db.child("notificaciones").child(uid)
                                        .child(notif.id).child("leida").setValue(true)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

// ── Tarjeta de notificación ───────────────────────────────────────────────────

@Composable
fun TarjetaNotificacion(notif: Notificacion, onLeer: () -> Unit) {
    val (emoji, colorFondo, colorIcono) = when (notif.tipo) {
        "pedido" -> Triple("📦", Color(0xFFE8F5E9), GreenDark)
        "promo"  -> Triple("🎁", Color(0xFFFFF8E1), Color(0xFFF57F17))
        "precio" -> Triple("📉", Color(0xFFE3F2FD), Color(0xFF1565C0))
        else     -> Triple("🔔", Color(0xFFF5F5F5), Color.Gray)
    }

    LaunchedEffect(notif.id) { onLeer() }

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(
            containerColor = if (notif.leida) Color.White else Color(0xFFF0FAF0)
        ),
        elevation = CardDefaults.cardElevation(if (notif.leida) 1.dp else 3.dp)
    ) {
        Row(
            modifier          = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ícono del tipo
            Box(
                modifier         = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colorFondo),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 24.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Text(
                        text       = notif.titulo,
                        fontWeight = FontWeight.Bold,
                        fontSize   = 14.sp,
                        color      = Color.Black
                    )
                    if (!notif.leida) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(GreenDark)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text     = notif.mensaje,
                    fontSize = 13.sp,
                    color    = Color.Gray,
                    lineHeight = 18.sp
                )
            }
        }
    }
}