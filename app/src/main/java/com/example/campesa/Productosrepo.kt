package com.example.campesa

import androidx.compose.runtime.*
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

/**
 * Composable que devuelve la lista de productos combinada:
 * productos de ejemplo + productos reales publicados por agricultores en Firebase.
 * Se actualiza en tiempo real (addValueEventListener).
 */
@Composable
fun rememberProductosCombinados(): List<Producto> {
    var productosFirebase by remember { mutableStateOf<List<Producto>>(emptyList()) }

    DisposableEffect(Unit) {
        val ref = FirebaseDatabase.getInstance().reference.child("productos")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                productosFirebase = snapshot.children.mapNotNull { p ->
                    val id = p.key ?: return@mapNotNull null
                    val activo = p.child("activo").value as? Boolean ?: true
                    if (!activo) return@mapNotNull null

                    Producto(
                        id           = id,
                        nombre       = p.child("nombre").value as? String ?: "",
                        agricultor   = p.child("agricultorNombre").value as? String ?: "",
                        precio       = p.child("precio").value as? String ?: "S/ 0.00",
                        unidad       = p.child("unidad").value as? String ?: "",
                        emoji        = p.child("emoji").value as? String ?: "🌱",
                        categoria    = p.child("categoria").value as? String ?: "Verduras",
                        agricultorId = p.child("agricultorId").value as? String ?: "",
                        descripcion  = p.child("descripcion").value as? String ?: "",
                        ubicacion    = p.child("ubicacion").value as? String ?: "",
                        rating       = (p.child("rating").value as? Number)?.toDouble() ?: 4.5
                    )
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        onDispose { ref.removeEventListener(listener) }
    }

    // Productos reales primero, luego los de ejemplo
    return productosFirebase + productosEjemplo
}