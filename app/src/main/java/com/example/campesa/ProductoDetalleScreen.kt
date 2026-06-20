package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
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
fun ProductoDetalleScreen(
    productoId: String,
    onBack: () -> Unit,
    onAgregarAlCarrito: (Producto, Presentacion, Int) -> Unit,
    onChatClick: () -> Unit
) {
    val productos = rememberProductosCombinados()
    val producto  = productos.firstOrNull { it.id == productoId }

    if (producto == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = GreenDark)
        }
        return
    }

    val presentaciones = presentacionesDe(producto)
    val descripcion    = descripcionDe(producto)
    val (agricultorNombre, agricultorUbicacion, rating) = agricultorInfoDe(producto)

    var presentacionSeleccionada by remember(producto.id) { mutableStateOf(presentaciones.firstOrNull()) }
    var cantidad by remember { mutableIntStateOf(1) }
    val total = (presentacionSeleccionada?.precio ?: 0.0) * cantidad

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE8F5E9))
                    .statusBarsPadding()
                    .padding(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Regresar", tint = GreenDark)
                }
            }
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp, color = GreenDark) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (cantidad > 1) cantidad-- },
                            modifier = Modifier.size(36.dp).clip(CircleShape).border(2.dp, Color.White, CircleShape)
                        ) {
                            Text("−", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "$cantidad",
                            color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        IconButton(
                            onClick = { cantidad++ },
                            modifier = Modifier.size(36.dp).clip(CircleShape).border(2.dp, Color.White, CircleShape)
                        ) {
                            Text("+", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text("Total S/ ${"%.2f".format(total)}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)

                    Button(
                        onClick = {
                            presentacionSeleccionada?.let {
                                onAgregarAlCarrito(producto, it, cantidad)
                                onBack()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn)
                    ) {
                        Text("Agregar", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(220.dp).background(Color(0xFFE8F5E9)),
                contentAlignment = Alignment.Center
            ) {
                Text(producto.emoji, fontSize = 100.sp)
            }

            Column(modifier = Modifier.padding(20.dp)) {

                Text(producto.nombre, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                Spacer(modifier = Modifier.height(10.dp))
                Text(descripcion, fontSize = 14.sp, color = Color.Gray, lineHeight = 20.sp)
                Spacer(modifier = Modifier.height(20.dp))

                // Card del agricultor
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(GreenDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("👨‍🌾", fontSize = 24.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(agricultorNombre, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null,
                                    tint = Color.Gray, modifier = Modifier.size(14.dp))
                                Text(agricultorUbicacion, fontSize = 12.sp, color = Color.Gray)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Default.Star, contentDescription = null,
                                    tint = Color(0xFFFFC107), modifier = Modifier.size(14.dp))
                                Text("$rating", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text("Elige presentación:", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(10.dp))

                presentaciones.chunked(2).forEach { fila ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        fila.forEach { presentacion ->
                            val seleccionada = presentacion == presentacionSeleccionada
                            Card(
                                modifier = Modifier.weight(1f).clickable { presentacionSeleccionada = presentacion },
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    2.dp, if (seleccionada) GreenDark else Color.LightGray
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (seleccionada) Color(0xFFE8F5E9) else Color.White
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(presentacion.nombre, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                        color = if (seleccionada) GreenDark else Color.Black)
                                    Text("S/ ${"%.2f".format(presentacion.precio)}", fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp, color = if (seleccionada) GreenDark else Color.Black)
                                }
                            }
                        }
                        if (fila.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}