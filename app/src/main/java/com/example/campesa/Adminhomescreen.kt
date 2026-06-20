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
import com.google.firebase.database.*

@Composable
fun AdminHomeScreen(
    onUsuarios: () -> Unit,
    onPedidos: () -> Unit,
    onProductos: () -> Unit,
    onEstadisticas: () -> Unit,
    onSoporte: () -> Unit,
    onLogout: () -> Unit
) {
    val db = FirebaseDatabase.getInstance().reference

    var totalClientes    by remember { mutableStateOf(0) }
    var totalAgricultores by remember { mutableStateOf(0) }
    var totalProductos   by remember { mutableStateOf(0) }
    var totalPedidos      by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        db.child("clientes").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) { totalClientes = snapshot.childrenCount.toInt() }
            override fun onCancelled(error: DatabaseError) {}
        })
        db.child("agricultores").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) { totalAgricultores = snapshot.childrenCount.toInt() }
            override fun onCancelled(error: DatabaseError) {}
        })
        db.child("productos").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) { totalProductos = snapshot.childrenCount.toInt() }
            override fun onCancelled(error: DatabaseError) {}
        })
        db.child("pedidos").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                totalPedidos = snapshot.children.sumOf { it.childrenCount.toInt() }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F7F7))
            .verticalScroll(rememberScrollState())
    ) {
        // ── Header simple, sin animaciones ───────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Panel de Administración", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                Text("Campesa", fontSize = 12.sp, color = Color.Gray)
            }
            IconButton(onClick = onLogout) {
                Icon(Icons.Outlined.Logout, contentDescription = "Cerrar sesión", tint = Color(0xFFD32F2F))
            }
        }

        HorizontalDivider()

        // ── Cards de resumen ──────────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ResumenCard(valor = "$totalClientes", label = "Clientes", modifier = Modifier.weight(1f))
            ResumenCard(valor = "$totalAgricultores", label = "Agricultores", modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ResumenCard(valor = "$totalProductos", label = "Productos", modifier = Modifier.weight(1f))
            ResumenCard(valor = "$totalPedidos", label = "Pedidos", modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Secciones de administración ───────────────────────────────────────
        Text(
            "Gestión",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = Color.Gray,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            AdminListItem(
                icon  = Icons.Outlined.People,
                label = "Usuarios",
                subtitulo = "Clientes y agricultores registrados",
                onClick = onUsuarios
            )
            AdminListItem(
                icon  = Icons.Outlined.ReceiptLong,
                label = "Pedidos",
                subtitulo = "Todos los pedidos de la plataforma",
                onClick = onPedidos
            )
            AdminListItem(
                icon  = Icons.Outlined.Inventory2,
                label = "Productos",
                subtitulo = "Catálogo publicado por agricultores",
                onClick = onProductos
            )
            AdminListItem(
                icon  = Icons.Outlined.BarChart,
                label = "Estadísticas",
                subtitulo = "Resumen general de la plataforma",
                onClick = onEstadisticas
            )
            AdminListItem(
                icon  = Icons.Outlined.SupportAgent,
                label = "Reportes y Soporte",
                subtitulo = "Incidencias reportadas por usuarios",
                onClick = onSoporte
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// ── Componentes ───────────────────────────────────────────────────────────────

@Composable
fun ResumenCard(valor: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier  = modifier,
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(valor, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = GreenDark)
            Spacer(modifier = Modifier.height(2.dp))
            Text(label, fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@Composable
fun AdminListItem(
    icon: ImageVector,
    label: String,
    subtitulo: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF555555), modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.Black)
            Text(subtitulo, fontSize = 12.sp, color = Color.Gray)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(18.dp))
    }
    HorizontalDivider(color = Color(0xFFEEEEEE))
}