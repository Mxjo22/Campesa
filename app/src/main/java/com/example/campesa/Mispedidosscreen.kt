package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

data class PedidoHistorial(
    val id: String              = "",
    val numeroPedido: String    = "",
    val total: Double           = 0.0,
    val tipoPago: String        = "",
    val estadoIndex: Int        = 0,
    val llegadaEstimada: String = "",
    val envioDesde: String      = "",
    val fecha: Long             = 0L,
    val itemsResumen: String    = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisPedidosScreen(
    onBack: () -> Unit,
    onRepetirPedido: (PedidoHistorial) -> Unit
) {
    val uid   = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val dbRef = FirebaseDatabase.getInstance().reference.child("pedidos").child(uid)

    var pedidos      by remember { mutableStateOf<List<PedidoHistorial>>(emptyList()) }
    var cargando     by remember { mutableStateOf(true) }
    var snackMessage by remember { mutableStateOf<String?>(null) }
    val snackState   = remember { SnackbarHostState() }

    LaunchedEffect(uid) {
        if (uid.isEmpty()) return@LaunchedEffect
        dbRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                pedidos = snapshot.children.mapNotNull { child ->
                    PedidoHistorial(
                        id              = child.key ?: "",
                        numeroPedido    = child.child("numeroPedido").getValue(String::class.java) ?: "",
                        total           = (child.child("total").getValue(Double::class.java) ?: 0.0),
                        tipoPago        = child.child("tipoPago").getValue(String::class.java) ?: "",
                        estadoIndex     = (child.child("estadoIndex").getValue(Long::class.java) ?: 0L).toInt(),
                        llegadaEstimada = child.child("llegadaEstimada").getValue(String::class.java) ?: "",
                        envioDesde      = child.child("envioDesde").getValue(String::class.java) ?: "",
                        fecha           = child.child("fecha").getValue(Long::class.java) ?: 0L,
                        itemsResumen    = child.child("itemsResumen").getValue(String::class.java) ?: ""
                    )
                }.sortedByDescending { it.fecha }
                cargando = false
            }
            override fun onCancelled(error: DatabaseError) { cargando = false }
        })
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let { snackState.showSnackbar(it); snackMessage = null }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackState) },
        topBar = {
            TopAppBar(
                title = { Text("Mis pedidos", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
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

        if (pedidos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📦", fontSize = 64.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Aún no tienes pedidos", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Tus pedidos aparecerán aquí", color = Color.Gray, fontSize = 13.sp)
                }
            }
            return@Scaffold
        }

        LazyColumn(
            modifier       = Modifier.padding(padding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(pedidos, key = { it.id }) { pedido ->
                TarjetaPedidoHistorial(
                    pedido   = pedido,
                    onRepetir = {
                        onRepetirPedido(pedido)
                        snackMessage = "Productos agregados al carrito"
                    }
                )
            }
        }
    }
}

@Composable
private fun TarjetaPedidoHistorial(
    pedido: PedidoHistorial,
    onRepetir: () -> Unit
) {
    val (estadoTexto, estadoColor) = when (pedido.estadoIndex) {
        0    -> "En cosecha"  to Color(0xFF4CAF50)
        1    -> "En camino"   to Color(0xFFFF9800)
        2    -> "Entregado"   to GreenDark
        else -> "Pendiente"   to Color.Gray
    }

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Número de pedido y estado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pedido #${pedido.numeroPedido}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Box(
                    modifier = Modifier
                        .background(estadoColor.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(estadoTexto, color = estadoColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Resumen de items
            if (pedido.itemsResumen.isNotEmpty()) {
                Text(pedido.itemsResumen, fontSize = 13.sp, color = Color.Gray,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Origen y llegada
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("📍", fontSize = 12.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(pedido.envioDesde, fontSize = 12.sp, color = Color.Gray)
                Spacer(modifier = Modifier.width(12.dp))
                Text("🕐", fontSize = 12.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(pedido.llegadaEstimada, fontSize = 12.sp, color = Color.Gray)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Total y tipo de pago
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "S/ ${"%.2f".format(pedido.total)}",
                    fontWeight = FontWeight.Bold,
                    fontSize   = 16.sp,
                    color      = GreenDark
                )
                Text(
                    if (pedido.tipoPago == "efectivo") "💵 Efectivo" else "💳 En línea",
                    fontSize = 12.sp, color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Botón repetir
            Button(
                onClick  = onRepetir,
                modifier = Modifier.fillMaxWidth().height(40.dp),
                shape    = RoundedCornerShape(10.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = GoldenBtn)
            ) {
                Text("Volver a pedir", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}