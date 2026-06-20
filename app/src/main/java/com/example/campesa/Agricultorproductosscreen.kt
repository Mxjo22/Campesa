package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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

data class ProductoAgricultor(
    val id: String         = "",
    val nombre: String     = "",
    val emoji: String      = "",
    val precio: String     = "",
    val unidad: String     = "",
    val categoria: String  = "",
    val stock: Int         = 0,
    val activo: Boolean    = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisProductosScreen(onBack: () -> Unit, onAgregarProducto: () -> Unit) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db  = FirebaseDatabase.getInstance().reference

    var productos     by remember { mutableStateOf<List<ProductoAgricultor>>(emptyList()) }
    var cargando      by remember { mutableStateOf(true) }
    var productoAEliminar by remember { mutableStateOf<ProductoAgricultor?>(null) }
    var snackMessage  by remember { mutableStateOf<String?>(null) }
    val snackState    = remember { SnackbarHostState() }

    LaunchedEffect(uid) {
        if (uid.isEmpty()) { cargando = false; return@LaunchedEffect }
        db.child("productos")
            .orderByChild("agricultorId").equalTo(uid)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    productos = snapshot.children.mapNotNull { child ->
                        ProductoAgricultor(
                            id        = child.key ?: "",
                            nombre    = child.child("nombre").getValue(String::class.java) ?: "",
                            emoji     = child.child("emoji").getValue(String::class.java) ?: "🥬",
                            precio    = child.child("precio").getValue(String::class.java) ?: "",
                            unidad    = child.child("unidad").getValue(String::class.java) ?: "",
                            categoria = child.child("categoria").getValue(String::class.java) ?: "",
                            stock     = (child.child("stock").getValue(Long::class.java) ?: 0L).toInt(),
                            activo    = child.child("activo").getValue(Boolean::class.java) ?: true
                        )
                    }
                    cargando = false
                }
                override fun onCancelled(error: DatabaseError) { cargando = false }
            })
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let { snackState.showSnackbar(it); snackMessage = null }
    }

    // Diálogo confirmar eliminación
    productoAEliminar?.let { producto ->
        AlertDialog(
            onDismissRequest = { productoAEliminar = null },
            title = { Text("Eliminar producto", fontWeight = FontWeight.Bold) },
            text  = { Text("¿Seguro que quieres eliminar \"${producto.nombre}\"? Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        db.child("productos").child(producto.id).removeValue()
                            .addOnSuccessListener { snackMessage = "Producto eliminado" }
                        productoAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) { Text("Eliminar", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { productoAEliminar = null }) { Text("Cancelar", color = Color.Gray) }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackState) },
        topBar = {
            TopAppBar(
                title = { Text("Mis Productos", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GreenDark)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick        = onAgregarProducto,
                containerColor = GoldenBtn,
                contentColor   = Color.White,
                shape          = RoundedCornerShape(16.dp)
            ) { Icon(Icons.Default.Add, contentDescription = "Agregar producto") }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->

        when {
            cargando -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GreenDark)
            }
            productos.isEmpty() -> Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Aún no tienes productos", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Toca + para publicar tu primer producto", color = Color.Gray, fontSize = 13.sp)
                }
            }
            else -> LazyColumn(
                modifier        = Modifier.fillMaxSize().padding(padding),
                contentPadding  = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(productos, key = { it.id }) { producto ->
                    TarjetaProductoAgricultor(
                        producto   = producto,
                        onEliminar = { productoAEliminar = producto },
                        onToggleActivo = { activo ->
                            db.child("productos").child(producto.id).child("activo").setValue(activo)
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(70.dp)) }
            }
        }
    }
}

@Composable
private fun TarjetaProductoAgricultor(
    producto: ProductoAgricultor,
    onEliminar: () -> Unit,
    onToggleActivo: (Boolean) -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(56.dp).background(Color(0xFFE8F5E9), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) { Text(producto.emoji, fontSize = 28.sp) }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(producto.nombre, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${producto.precio} ${producto.unidad}", fontSize = 13.sp, color = GreenDark, fontWeight = FontWeight.Bold)
                Text("Stock: ${producto.stock} · ${producto.categoria}", fontSize = 11.sp, color = Color.Gray)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(
                    checked = producto.activo,
                    onCheckedChange = onToggleActivo,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GreenDark)
                )
                Text(if (producto.activo) "Activo" else "Pausado", fontSize = 10.sp, color = Color.Gray)
            }

            IconButton(onClick = onEliminar, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = Color(0xFFD32F2F), modifier = Modifier.size(20.dp))
            }
        }
    }
}