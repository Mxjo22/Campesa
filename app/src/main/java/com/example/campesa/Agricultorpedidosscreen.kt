package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

data class PedidoAgricultor(
    val id: String         = "",
    val clienteEmail: String = "",
    val items: String      = "",
    val total: Double      = 0.0,
    val tipoPago: String   = "",
    val estadoIndex: Int   = 0,
    val fecha: Long        = 0L
)

@Composable
fun AgricultorPedidosScreen(onBack: () -> Unit) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db  = FirebaseDatabase.getInstance().reference

    var pedidos  by remember { mutableStateOf<List<PedidoAgricultor>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }

    LaunchedEffect(uid) {
        db.child("pedidosAgricultores").child(uid)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val lista = mutableListOf<PedidoAgricultor>()
                    snapshot.children.forEach { child ->
                        lista.add(0, PedidoAgricultor(
                            id           = child.key ?: "",
                            clienteEmail = child.child("clienteEmail").value as? String ?: "",
                            items        = child.child("items").value as? String ?: "",
                            total        = (child.child("total").value as? Number)?.toDouble() ?: 0.0,
                            tipoPago     = child.child("tipoPago").value as? String ?: "efectivo",
                            estadoIndex  = (child.child("estadoIndex").value as? Long)?.toInt() ?: 0,
                            fecha        = (child.child("fecha").value as? Long) ?: 0L
                        ))
                    }
                    pedidos  = lista
                    cargando = false
                }
                override fun onCancelled(error: DatabaseError) { cargando = false }
            })
    }

    Scaffold(
        topBar = {
            Box(modifier = Modifier.fillMaxWidth().background(GreenDark).statusBarsPadding().padding(vertical = 8.dp),
                contentAlignment = Alignment.Center) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Text("Mis Pedidos", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        when {
            cargando -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GreenDark)
            }
            pedidos.isEmpty() -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📦", fontSize = 64.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Sin pedidos aún", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Aquí aparecerán los pedidos de tus clientes", color = Color.Gray, fontSize = 14.sp)
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(pedidos) { pedido ->
                    TarjetaPedidoAgricultor(
                        pedido    = pedido,
                        onCambiarEstado = { nuevoEstado ->
                            db.child("pedidosAgricultores").child(uid).child(pedido.id)
                                .child("estadoIndex").setValue(nuevoEstado)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TarjetaPedidoAgricultor(pedido: PedidoAgricultor, onCambiarEstado: (Int) -> Unit) {
    var showMenu by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Pedido #${pedido.id.takeLast(6)}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                EstadoBadge(estadoIndex = pedido.estadoIndex)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Cliente: ${pedido.clienteEmail}", fontSize = 13.sp, color = Color.Gray)
            if (pedido.items.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(pedido.items, fontSize = 13.sp, color = Color.Gray)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total: S/ ${"%.2f".format(pedido.total)}", fontWeight = FontWeight.Bold, color = GreenDark)
                Text(if (pedido.tipoPago == "efectivo") "💵 Efectivo" else "💳 En línea", fontSize = 12.sp, color = Color.Gray)
            }
            Spacer(modifier = Modifier.height(12.dp))

            // Botón cambiar estado
            Box {
                OutlinedButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cambiar estado", color = GreenDark, fontSize = 13.sp)
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    listOf("En cosecha", "En camino", "Entregado").forEachIndexed { index, estado ->
                        DropdownMenuItem(
                            text = { Text(estado) },
                            onClick = { onCambiarEstado(index); showMenu = false }
                        )
                    }
                }
            }
        }
    }
}