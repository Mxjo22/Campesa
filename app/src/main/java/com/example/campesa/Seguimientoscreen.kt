package com.example.campesa

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SeguimientoScreen(
    pedido: Pedido,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GreenDark)
                    .statusBarsPadding()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Text(
                    text = "Seguimiento",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {

            // ── Info del pedido + estados ─────────────────────────────────────
            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(16.dp),
                colors    = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {

                    Text(
                        text  = "Pedido #${pedido.numeroPedido}",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    pedido.items.forEach { item ->
                        Text(
                            text = "${item.producto.nombre} · ${item.presentacion.nombre}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Forma de pago visible
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = if (pedido.tipoPago == "efectivo") Color(0xFFFFF8E1) else Color(0xFFE3F2FD),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (pedido.tipoPago == "efectivo") "💵" else "💳",
                            fontSize = 20.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Forma de pago",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                            Text(
                                text = if (pedido.tipoPago == "efectivo") "Efectivo al recibir" else "Pago en línea",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (pedido.tipoPago == "efectivo") Color(0xFFF57F17) else Color(0xFF1565C0)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Barra de estados
                    BarraEstados(estadoActual = pedido.estadoIndex)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Info de envío ─────────────────────────────────────────────────
            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(16.dp),
                colors    = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🚚", fontSize = 32.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Llegada estimada: ${pedido.llegadaEstimada}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = GreenDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Envío desde ${pedido.envioDesde} · Costo S/ ${"%.0f".format(pedido.costoEnvio)}",
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Resumen del pedido ────────────────────────────────────────────
            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(16.dp),
                colors    = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Resumen del pedido", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    pedido.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.producto.emoji, fontSize = 28.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(item.producto.nombre, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                    Text(
                                        "${item.presentacion.nombre} x${item.cantidad}",
                                        color = Color.Gray,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Text(
                                "S/ ${"%.2f".format(item.presentacion.precio * item.cantidad)}",
                                fontWeight = FontWeight.Bold,
                                color = GreenDark,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Costo de envío", color = Color.Gray, fontSize = 13.sp)
                        Text("S/ ${"%.2f".format(pedido.costoEnvio)}", color = Color.Gray, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "S/ ${"%.2f".format(pedido.total)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = GreenDark
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ── Barra de estados animada ──────────────────────────────────────────────────

@Composable
fun BarraEstados(estadoActual: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        estadosPedido.forEachIndexed { index, _ ->
            val completado = index < estadoActual
            val esActual   = index == estadoActual

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (esActual) 28.dp else 22.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            completado -> GreenDark
                            esActual   -> GoldenBtn
                            else       -> Color.LightGray
                        }
                    )
            ) {
                if (completado) {
                    Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (index < estadosPedido.size - 1) {
                val progreso by animateFloatAsState(
                    targetValue  = if (index < estadoActual) 1f else 0f,
                    animationSpec = tween(800),
                    label        = "progreso"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .background(Color.LightGray, RoundedCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progreso)
                            .background(GreenDark, RoundedCornerShape(2.dp))
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(modifier = Modifier.fillMaxWidth()) {
        estadosPedido.forEachIndexed { index, estado ->
            Text(
                text = estado,
                fontSize = 11.sp,
                color = when {
                    index < estadoActual  -> GreenDark
                    index == estadoActual -> GoldenBtn
                    else                  -> Color.LightGray
                },
                fontWeight = if (index == estadoActual) FontWeight.Bold else FontWeight.Normal,
                modifier   = Modifier.weight(1f)
            )
        }
    }
}