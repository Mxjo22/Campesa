package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificacionesScreen(onBack: () -> Unit) {
    val uid   = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val dbRef = FirebaseDatabase.getInstance().reference
        .child("clientes").child(uid).child("configuracion").child("notificaciones")

    var notifPedidos   by remember { mutableStateOf(true) }
    var notifPromocion by remember { mutableStateOf(true) }
    var cargando       by remember { mutableStateOf(true) }
    var snackMessage   by remember { mutableStateOf<String?>(null) }
    val snackState     = remember { SnackbarHostState() }

    LaunchedEffect(uid) {
        if (uid.isEmpty()) return@LaunchedEffect
        dbRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                notifPedidos   = snapshot.child("pedidos").getValue(Boolean::class.java) ?: true
                notifPromocion = snapshot.child("promociones").getValue(Boolean::class.java) ?: true
                cargando = false
            }
            override fun onCancelled(error: DatabaseError) { cargando = false }
        })
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let { snackState.showSnackbar(it); snackMessage = null }
    }

    fun guardar(campo: String, valor: Boolean) {
        dbRef.child(campo).setValue(valor)
            .addOnSuccessListener { snackMessage = "Preferencia guardada" }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackState) },
        topBar = {
            TopAppBar(
                title = { Text("Notificaciones", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = GreenDark)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->

        if (cargando) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GreenDark)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier.padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Elige qué notificaciones quieres recibir",
                fontSize = 13.sp, color = Color.Gray,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            TarjetaSwitch(
                icono     = Icons.Default.ShoppingBag,
                titulo    = "Pedidos",
                subtitulo = "Actualizaciones sobre el estado\nde tus pedidos",
                checked   = notifPedidos,
                onToggle  = { notifPedidos = it; guardar("pedidos", it) }
            )

            TarjetaSwitch(
                icono     = Icons.Default.LocalOffer,
                titulo    = "Promociones",
                subtitulo = "Ofertas especiales y descuentos\nde temporada",
                checked   = notifPromocion,
                onToggle  = { notifPromocion = it; guardar("promociones", it) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(12.dp),
                colors    = CardDefaults.cardColors(containerColor = GreenDark.copy(alpha = 0.06f)),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, contentDescription = null,
                        tint = GreenDark, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "Las notificaciones se guardan automáticamente. " +
                                "También puedes gestionar permisos desde la configuración de tu teléfono.",
                        fontSize = 12.sp, color = Color.DarkGray, lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaSwitch(
    icono: ImageVector,
    titulo: String,
    subtitulo: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(14.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (checked) GreenDark.copy(alpha = 0.1f) else Color(0xFFF0F0F0)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icono,
                    contentDescription = null,
                    tint     = if (checked) GreenDark else Color.LightGray,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitulo, fontSize = 12.sp, color = Color.Gray, lineHeight = 16.sp)
            }
            Switch(
                checked         = checked,
                onCheckedChange = onToggle,
                colors          = SwitchDefaults.colors(
                    checkedThumbColor   = Color.White,
                    checkedTrackColor   = GreenDark,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color.LightGray
                )
            )
        }
    }
}