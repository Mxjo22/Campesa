package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.database.*

// ── Barra superior reutilizable ───────────────────────────────────────────────

@Composable
fun AdminTopBar(titulo: String, onBack: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().background(Color.White)
            .statusBarsPadding().padding(vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.Black)
            }
            Text(titulo, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        }
    }
}

// ── Pedidos (todos) ───────────────────────────────────────────────────────────

data class PedidoAdmin(
    val numeroPedido: String = "",
    val clienteUid: String   = "",
    val total: Double        = 0.0,
    val tipoPago: String     = "",
    val estadoIndex: Int     = 0
)

@Composable
fun AdminPedidosScreen(onBack: () -> Unit) {
    val db = FirebaseDatabase.getInstance().reference
    var pedidos  by remember { mutableStateOf<List<PedidoAdmin>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        db.child("pedidos").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val lista = mutableListOf<PedidoAdmin>()
                snapshot.children.forEach { cliente ->
                    cliente.children.forEach { pedido ->
                        lista.add(0, PedidoAdmin(
                            numeroPedido = pedido.child("numeroPedido").value as? String ?: "",
                            clienteUid   = cliente.key ?: "",
                            total        = (pedido.child("total").value as? Number)?.toDouble() ?: 0.0,
                            tipoPago     = pedido.child("tipoPago").value as? String ?: "",
                            estadoIndex  = (pedido.child("estadoIndex").value as? Long)?.toInt() ?: 0
                        ))
                    }
                }
                pedidos  = lista
                cargando = false
            }
            override fun onCancelled(error: DatabaseError) { cargando = false }
        })
    }

    Scaffold(
        topBar = { AdminTopBar("Todos los Pedidos", onBack) },
        containerColor = Color(0xFFF7F7F7)
    ) { padding ->
        when {
            cargando -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GreenDark)
            }
            pedidos.isEmpty() -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Sin pedidos en la plataforma", color = Color.Gray)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pedidos) { pedido ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Pedido #${pedido.numeroPedido}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                EstadoBadge(estadoIndex = pedido.estadoIndex)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Cliente: ${pedido.clienteUid.take(10)}...", fontSize = 12.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("S/ ${"%.2f".format(pedido.total)}", fontWeight = FontWeight.Bold, color = GreenDark)
                                Text(if (pedido.tipoPago == "efectivo") "Efectivo" else "En línea", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Productos (todos) ──────────────────────────────────────────────────────────

data class ProductoAdmin(
    val id: String = "",
    val nombre: String = "",
    val precio: String = "",
    val categoria: String = "",
    val agricultorNombre: String = "",
    val emoji: String = ""
)

@Composable
fun AdminProductosScreen(onBack: () -> Unit) {
    val db = FirebaseDatabase.getInstance().reference
    var productos by remember { mutableStateOf<List<ProductoAdmin>>(emptyList()) }
    var cargando  by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        db.child("productos").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                productos = snapshot.children.map { p ->
                    ProductoAdmin(
                        id               = p.key ?: "",
                        nombre           = p.child("nombre").value as? String ?: "",
                        precio           = p.child("precio").value as? String ?: "",
                        categoria        = p.child("categoria").value as? String ?: "",
                        agricultorNombre = p.child("agricultorNombre").value as? String ?: "",
                        emoji            = p.child("emoji").value as? String ?: "🌱"
                    )
                }
                cargando = false
            }
            override fun onCancelled(error: DatabaseError) { cargando = false }
        })
    }

    Scaffold(
        topBar = { AdminTopBar("Productos Publicados", onBack) },
        containerColor = Color(0xFFF7F7F7)
    ) { padding ->
        when {
            cargando -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GreenDark)
            }
            productos.isEmpty() -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Sin productos publicados", color = Color.Gray)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(productos) { producto ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(producto.emoji, fontSize = 28.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(producto.nombre, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Por: ${producto.agricultorNombre}", fontSize = 12.sp, color = Color.Gray)
                                Text(producto.categoria, fontSize = 11.sp, color = GreenDark)
                            }
                            Text(producto.precio, fontWeight = FontWeight.Bold, color = GreenDark, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

// ── Estadísticas ────────────────────────────────────────────────────────────────

@Composable
fun AdminEstadisticasScreen(onBack: () -> Unit) {
    val db = FirebaseDatabase.getInstance().reference

    var totalClientes     by remember { mutableStateOf(0) }
    var totalAgricultores by remember { mutableStateOf(0) }
    var totalProductos    by remember { mutableStateOf(0) }
    var totalPedidos      by remember { mutableStateOf(0) }
    var ingresosTotales   by remember { mutableStateOf(0.0) }

    LaunchedEffect(Unit) {
        db.child("clientes").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) { totalClientes = s.childrenCount.toInt() }
            override fun onCancelled(e: DatabaseError) {}
        })
        db.child("agricultores").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) { totalAgricultores = s.childrenCount.toInt() }
            override fun onCancelled(e: DatabaseError) {}
        })
        db.child("productos").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) { totalProductos = s.childrenCount.toInt() }
            override fun onCancelled(e: DatabaseError) {}
        })
        db.child("pedidos").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var count = 0
                var ingresos = 0.0
                snapshot.children.forEach { cliente ->
                    cliente.children.forEach { pedido ->
                        count++
                        ingresos += (pedido.child("total").value as? Number)?.toDouble() ?: 0.0
                    }
                }
                totalPedidos    = count
                ingresosTotales = ingresos
            }
            override fun onCancelled(e: DatabaseError) {}
        })
    }

    Scaffold(
        topBar = { AdminTopBar("Estadísticas", onBack) },
        containerColor = Color(0xFFF7F7F7)
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EstadisticaCard("Total de usuarios", "${totalClientes + totalAgricultores}", "$totalClientes clientes · $totalAgricultores agricultores")
            EstadisticaCard("Productos publicados", "$totalProductos", "En toda la plataforma")
            EstadisticaCard("Pedidos realizados", "$totalPedidos", "Histórico total")
            EstadisticaCard("Ingresos totales", "S/ ${"%.2f".format(ingresosTotales)}", "Suma de todos los pedidos")
        }
    }
}

@Composable
fun EstadisticaCard(titulo: String, valor: String, subtitulo: String) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(titulo, fontSize = 13.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(4.dp))
            Text(valor, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = GreenDark)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitulo, fontSize = 12.sp, color = Color.Gray)
        }
    }
}

// ── Reportes y Soporte ────────────────────────────────────────────────────────

@Composable
fun AdminSoporteScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { AdminTopBar("Reportes y Soporte", onBack) },
        containerColor = Color(0xFFF7F7F7)
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📋", fontSize = 56.sp)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Sin reportes pendientes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Aquí aparecerán incidencias reportadas", color = Color.Gray, fontSize = 13.sp)
            }
        }
    }
}