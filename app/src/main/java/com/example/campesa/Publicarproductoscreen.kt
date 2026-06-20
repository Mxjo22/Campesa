package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

@Composable
fun PublicarProductoScreen(onBack: () -> Unit) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db  = FirebaseDatabase.getInstance().reference

    var nombre           by remember { mutableStateOf("") }
    var precio           by remember { mutableStateOf("") }
    var unidad           by remember { mutableStateOf("") }
    var categoria        by remember { mutableStateOf("Tubérculos") }
    var descripcion      by remember { mutableStateOf("") }
    var emoji            by remember { mutableStateOf("🥬") }
    var categoriaOpen    by remember { mutableStateOf(false) }
    var emojiOpen        by remember { mutableStateOf(false) }
    var isLoading        by remember { mutableStateOf(false) }
    var errorMsg         by remember { mutableStateOf("") }
    var showSuccess      by remember { mutableStateOf(false) }
    var agricultorNombre by remember { mutableStateOf("") }
    var agricultorUbi    by remember { mutableStateOf("") }

    val categorias = listOf("Tubérculos", "Verduras", "Cereales", "Frutas", "Legumbres")
    val emojis     = listOf("🥔", "🥕", "🌽", "🍅", "🟠", "🌾", "🥬", "🟡", "🍎", "🍋", "🥦", "🧅", "🧄", "🌶️")

    // Cargar datos del agricultor
    LaunchedEffect(uid) {
        db.child("agricultores").child(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    agricultorNombre = snapshot.child("nombre").value as? String ?: ""
                    val ap = snapshot.child("apellidos").value as? String ?: ""
                    agricultorUbi    = snapshot.child("direccion").value as? String ?: ""
                    if (agricultorNombre.isNotEmpty() && ap.isNotEmpty()) {
                        agricultorNombre = "$agricultorNombre $ap"
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    if (showSuccess) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("✅ Producto publicado") },
            text  = { Text("Tu producto ya está visible para los clientes en Campesa.") },
            confirmButton = {
                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn)) {
                    Text("Aceptar", color = Color.White)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier.fillMaxWidth().background(GreenDark).statusBarsPadding().padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Text("Publicar Producto", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(16.dp)
        ) {

            // ── Selector de emoji ─────────────────────────────────────────────
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Ícono del producto", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GreenDark)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        emojis.forEach { e ->
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .border(2.dp, if (emoji == e) GreenDark else Color.Transparent, RoundedCornerShape(8.dp))
                                    .background(if (emoji == e) Color(0xFFE8F5E9) else Color.Transparent, RoundedCornerShape(8.dp))
                                    .clickable { emoji = e },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(e, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Formulario ────────────────────────────────────────────────────
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

                    Text("Información del producto", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GreenDark)

                    // Nombre
                    OutlinedTextField(
                        value = nombre, onValueChange = { nombre = it },
                        label = { Text("Nombre del producto") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )

                    // Precio
                    OutlinedTextField(
                        value = precio, onValueChange = { precio = it },
                        label = { Text("Precio (S/)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )

                    // Unidad
                    OutlinedTextField(
                        value = unidad, onValueChange = { unidad = it },
                        label = { Text("Unidad (ej: saco 25kg, docena, kg)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )

                    // Categoría dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = categoria, onValueChange = {},
                            readOnly = true,
                            label = { Text("Categoría") },
                            trailingIcon = {
                                IconButton(onClick = { categoriaOpen = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                        )
                        DropdownMenu(expanded = categoriaOpen, onDismissRequest = { categoriaOpen = false }) {
                            categorias.forEach { cat ->
                                DropdownMenuItem(text = { Text(cat) }, onClick = { categoria = cat; categoriaOpen = false })
                            }
                        }
                    }

                    // Descripción
                    OutlinedTextField(
                        value = descripcion, onValueChange = { descripcion = it },
                        label = { Text("Descripción") },
                        modifier = Modifier.fillMaxWidth().height(100.dp),
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )
                }
            }

            if (errorMsg.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorMsg, color = Color(0xFFD32F2F), fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Botón publicar ────────────────────────────────────────────────
            Button(
                onClick = {
                    if (nombre.isBlank() || precio.isBlank() || unidad.isBlank()) {
                        errorMsg = "Completa todos los campos obligatorios"
                        return@Button
                    }
                    val precioDouble = precio.toDoubleOrNull()
                    if (precioDouble == null || precioDouble <= 0) {
                        errorMsg = "Ingresa un precio válido"
                        return@Button
                    }
                    errorMsg  = ""
                    isLoading = true

                    val productoId = db.child("productos").push().key ?: return@Button
                    val producto   = mapOf(
                        "nombre"           to nombre,
                        "precio"           to "S/ ${"%.2f".format(precioDouble)}",
                        "unidad"           to "/ $unidad",
                        "categoria"        to categoria,
                        "descripcion"      to descripcion,
                        "emoji"            to emoji,
                        "agricultorId"     to uid,
                        "agricultorNombre" to agricultorNombre,
                        "ubicacion"        to agricultorUbi,
                        "rating"           to 4.5,
                        "activo"           to true
                    )

                    db.child("productos").child(productoId).setValue(producto)
                        .addOnCompleteListener {
                            isLoading   = false
                            showSuccess = true
                        }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape    = RoundedCornerShape(14.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = GoldenBtn),
                enabled  = !isLoading
            ) {
                if (isLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                else Text("Publicar producto", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}