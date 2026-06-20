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
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

@Composable
fun AgricultorHomeScreen(
    onLogout: () -> Unit,
    onMisProductos: () -> Unit,
    onMisPedidos: () -> Unit,
    onPublicarProducto: () -> Unit,
    onMisVentas: () -> Unit,
    onAsistenteIA: () -> Unit,
    onInfoPersonal: () -> Unit,
    onConfiguracion: () -> Unit,
    onAcercaDe: () -> Unit
) {
    val uid  = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db   = FirebaseDatabase.getInstance().reference

    var nombre         by remember { mutableStateOf("") }
    var ubicacion      by remember { mutableStateOf("") }
    var totalProductos by remember { mutableStateOf(0) }
    var totalPedidos   by remember { mutableStateOf(0) }
    var rating         by remember { mutableStateOf(0.0) }
    var showMenu       by remember { mutableStateOf(false) }

    LaunchedEffect(uid) {
        if (uid.isEmpty()) return@LaunchedEffect

        db.child("agricultores").child(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    nombre    = snapshot.child("nombre").value as? String ?: ""
                    ubicacion = snapshot.child("direccion").value as? String ?: ""
                    rating    = (snapshot.child("rating").value as? Number)?.toDouble() ?: 4.5
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        db.child("productos")
            .orderByChild("agricultorId").equalTo(uid)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    totalProductos = snapshot.childrenCount.toInt()
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        db.child("pedidosAgricultores").child(uid)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    totalPedidos = snapshot.childrenCount.toInt()
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    Box(modifier = Modifier.fillMaxSize()) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F0))
                .verticalScroll(rememberScrollState())
        ) {
            // ── Header verde ──────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(colors = listOf(GreenDark, GreenMid)))
                    .statusBarsPadding()
                    .padding(24.dp)
            ) {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.align(Alignment.TopEnd).zIndex(10f)
                ) {
                    Icon(Icons.Outlined.Menu, contentDescription = "Menú", tint = Color.White)
                }

                Column(horizontalAlignment = Alignment.Start) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (nombre.isNotEmpty()) nombre.first().uppercaseChar().toString() else "A",
                            fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = nombre.ifEmpty { "Agricultor" },
                        fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Color.White
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = ubicacion.ifEmpty { "Perú" },
                            fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .background(GoldenBtn, RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Verified, contentDescription = null,
                                tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Agricultor Verificado", color = Color.White,
                                fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Stats ─────────────────────────────────────────────────────────
            Card(
                modifier  = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape     = RoundedCornerShape(16.dp),
                colors    = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatItem(valor = "$totalProductos", label = "Productos")
                    VerticalDivider(modifier = Modifier.height(40.dp))
                    StatItem(valor = "$totalPedidos", label = "Pedidos")
                    VerticalDivider(modifier = Modifier.height(40.dp))
                    StatItem(valor = "$rating ⭐", label = "Rating")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Opciones ──────────────────────────────────────────────────────
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AgricultorMenuItem(
                    icono = Icons.Outlined.Inventory2, titulo = "Mis Productos",
                    subtitulo = "Publica y gestiona tu catálogo",
                    colorFondo = Color(0xFFE8F5E9), onClick = onMisProductos
                )
                AgricultorMenuItem(
                    icono = Icons.Outlined.ShoppingBag, titulo = "Mis Pedidos",
                    subtitulo = if (totalPedidos > 0) "$totalPedidos pedidos recibidos" else "Sin pedidos aún",
                    colorFondo = Color(0xFFE3F2FD), onClick = onMisPedidos
                )
                AgricultorMenuItem(
                    icono = Icons.Outlined.AddBox, titulo = "Publicar Producto",
                    subtitulo = "Agrega un nuevo producto al mercado",
                    colorFondo = Color(0xFFFFF8E1), onClick = onPublicarProducto
                )
                AgricultorMenuItem(
                    icono = Icons.Outlined.BarChart, titulo = "Mis Ventas",
                    subtitulo = "Estadísticas e ingresos",
                    colorFondo = Color(0xFFF3E5F5), onClick = onMisVentas
                )
                AgricultorMenuItem(
                    icono = Icons.Outlined.SmartToy, titulo = "Asistente IA",
                    subtitulo = "Asesoría agrícola inteligente",
                    colorFondo = Color(0xFFFBE9E7), onClick = onAsistenteIA
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // ── Drawer encima de todo ────────────────────────────────────────────
        if (showMenu) {
            AgricultorMenuDrawer(
                onClose         = { showMenu = false },
                onInfoPersonal  = onInfoPersonal,
                onConfiguracion = onConfiguracion,
                onAcercaDe      = onAcercaDe,
                onLogout        = onLogout
            )
        }
    }
}

// ── Componentes ───────────────────────────────────────────────────────────────

@Composable
fun StatItem(valor: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = GreenDark)
        Text(label, fontSize = 12.sp, color = Color.Gray)
    }
}

@Composable
fun AgricultorMenuItem(
    icono: ImageVector,
    titulo: String,
    subtitulo: String,
    colorFondo: Color,
    onClick: () -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth().clickable { onClick() },
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(colorFondo),
                contentAlignment = Alignment.Center
            ) {
                Icon(icono, contentDescription = null, tint = GreenDark, modifier = Modifier.size(26.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitulo, fontSize = 13.sp, color = Color.Gray)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.LightGray)
        }
    }
}