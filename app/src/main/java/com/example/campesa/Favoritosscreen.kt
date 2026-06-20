package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ShoppingCart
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

// Producto frecuente = el que más veces aparece en los pedidos del cliente
data class ProductoFrecuente(
    val productoId: String = "",
    val nombre: String     = "",
    val emoji: String      = "",
    val veces: Int         = 0,
    val precio: String     = "",
    val unidad: String     = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritosScreen(onBack: () -> Unit, onProductoClick: (String) -> Unit) {
    val uid   = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val dbRef = FirebaseDatabase.getInstance().reference.child("pedidos").child(uid)

    var frecuentes by remember { mutableStateOf<List<ProductoFrecuente>>(emptyList()) }
    var cargando   by remember { mutableStateOf(true) }

    LaunchedEffect(uid) {
        if (uid.isEmpty()) return@LaunchedEffect
        // Contar cuántas veces aparece cada producto en el historial de pedidos
        dbRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val conteo = mutableMapOf<String, Int>()
                snapshot.children.forEach { pedido ->
                    pedido.child("items").children.forEach { item ->
                        val id = item.child("productoId").getValue(String::class.java) ?: return@forEach
                        conteo[id] = (conteo[id] ?: 0) + 1
                    }
                }
                // Mapear a productos conocidos, ordenar por frecuencia
                frecuentes = conteo.entries
                    .sortedByDescending { it.value }
                    .mapNotNull { (id, veces) ->
                        val p = productosEjemplo.find { it.id == id } ?: return@mapNotNull null
                        ProductoFrecuente(
                            productoId = p.id,
                            nombre     = p.nombre,
                            emoji      = p.emoji,
                            veces      = veces,
                            precio     = p.precio,
                            unidad     = p.unidad
                        )
                    }
                cargando = false
            }
            override fun onCancelled(error: DatabaseError) { cargando = false }
        })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis favoritos", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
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

        if (frecuentes.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🛍️", fontSize = 64.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Aún no tienes favoritos", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Los productos que más pidas\naparecerán aquí", color = Color.Gray,
                        fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            return@Scaffold
        }

        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            Text("Productos que más compras", fontSize = 13.sp, color = Color.Gray,
                modifier = Modifier.padding(bottom = 12.dp))

            LazyVerticalGrid(
                columns             = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(frecuentes) { pf ->
                    TarjetaFavorito(pf = pf, onClick = { onProductoClick(pf.productoId) })
                }
            }
        }
    }
}

@Composable
private fun TarjetaFavorito(pf: ProductoFrecuente, onClick: () -> Unit) {
    Card(
        modifier  = Modifier.fillMaxWidth().clickable { onClick() },
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier.fillMaxWidth().height(100.dp).background(Color(0xFFE8F5E9)),
                contentAlignment = Alignment.Center
            ) {
                Text(pf.emoji, fontSize = 48.sp)
                // Badge de veces comprado
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(GoldenBtn, RoundedCornerShape(20.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("x${pf.veces}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(pf.nombre, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(pf.precio, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = GreenDark)
                    Text(pf.unidad, fontSize = 10.sp, color = Color.Gray)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick  = onClick,
                    modifier = Modifier.fillMaxWidth().height(32.dp),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = GreenDark),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null,
                        modifier = Modifier.size(14.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ver producto", fontSize = 11.sp, color = Color.White)
                }
            }
        }
    }
}