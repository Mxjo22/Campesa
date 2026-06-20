package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
fun MisVentasScreen(onBack: () -> Unit) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db  = FirebaseDatabase.getInstance().reference

    var totalVentas      by remember { mutableStateOf(0.0) }
    var totalPedidos     by remember { mutableIntStateOf(0) }
    var pedidosEntregados by remember { mutableIntStateOf(0) }
    var pedidosEnCurso   by remember { mutableIntStateOf(0) }
    var ventasEfectivo   by remember { mutableStateOf(0.0) }
    var ventasOnline     by remember { mutableStateOf(0.0) }
    var cargando         by remember { mutableStateOf(true) }

    LaunchedEffect(uid) {
        if (uid.isEmpty()) { cargando = false; return@LaunchedEffect }
        db.child("pedidosAgricultores").child(uid)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var total = 0.0
                    var efectivo = 0.0
                    var online = 0.0
                    var entregados = 0
                    var enCurso = 0

                    snapshot.children.forEach { child ->
                        val monto    = (child.child("total").value as? Number)?.toDouble() ?: 0.0
                        val tipoPago = child.child("tipoPago").value as? String ?: "efectivo"
                        val estado   = (child.child("estadoIndex").value as? Long)?.toInt() ?: 0

                        total += monto
                        if (tipoPago == "efectivo") efectivo += monto else online += monto
                        if (estado == 2) entregados++ else enCurso++
                    }

                    totalVentas       = total
                    totalPedidos      = snapshot.childrenCount.toInt()
                    pedidosEntregados = entregados
                    pedidosEnCurso    = enCurso
                    ventasEfectivo    = efectivo
                    ventasOnline      = online
                    cargando          = false
                }
                override fun onCancelled(error: DatabaseError) { cargando = false }
            })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis Ventas", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GreenDark)
            )
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->

        if (cargando) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GreenDark)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // ── Tarjeta principal: total de ventas ─────────────────────────────
            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(20.dp),
                colors    = CardDefaults.cardColors(containerColor = GreenDark),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ingresos totales", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("S/ ${"%.2f".format(totalVentas)}", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("$totalPedidos pedidos en total", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Stats en grid ───────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TarjetaStat(
                    icon = Icons.Default.CheckCircle, color = Color(0xFF4CAF50),
                    valor = "$pedidosEntregados", label = "Entregados",
                    modifier = Modifier.weight(1f)
                )
                TarjetaStat(
                    icon = Icons.Default.LocalShipping, color = Color(0xFFFF9800),
                    valor = "$pedidosEnCurso", label = "En curso",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Desglose por tipo de pago ───────────────────────────────────────
            Text("Ingresos por tipo de pago", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = GreenDark)
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(16.dp),
                colors    = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    FilaIngreso("💵 Efectivo", ventasEfectivo, totalVentas)
                    Spacer(modifier = Modifier.height(12.dp))
                    FilaIngreso("💳 En línea", ventasOnline, totalVentas)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TarjetaStat(
    icon: ImageVector,
    color: Color,
    valor: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier  = modifier,
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(valor, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(label, fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@Composable
private fun FilaIngreso(label: String, monto: Double, total: Double) {
    val porcentaje = if (total > 0) (monto / total).toFloat() else 0f

    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text("S/ ${"%.2f".format(monto)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GreenDark)
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress  = { porcentaje },
            modifier  = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color     = GreenDark,
            trackColor = Color(0xFFE0E0E0)
        )
    }
}