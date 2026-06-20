package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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

data class Direccion(
    val id: String          = "",
    val alias: String       = "",
    val calle: String       = "",
    val ciudad: String      = "",
    val referencia: String  = "",
    val esPrincipal: Boolean = false,
    val esDeRegistro: Boolean = false   // ✅ marca la dirección original del registro
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DireccionesScreen(onBack: () -> Unit) {
    val uid       = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val clienteRef = FirebaseDatabase.getInstance().reference.child("clientes").child(uid)
    val dirRef     = clienteRef.child("direcciones")

    var direccionRegistro by remember { mutableStateOf("") }
    var direcciones        by remember { mutableStateOf<List<Direccion>>(emptyList()) }
    var cargando           by remember { mutableStateOf(true) }
    var showDialog         by remember { mutableStateOf(false) }
    var editando           by remember { mutableStateOf<Direccion?>(null) }
    var snackMessage       by remember { mutableStateOf<String?>(null) }
    val snackState         = remember { SnackbarHostState() }

    var alias      by remember { mutableStateOf("") }
    var calle      by remember { mutableStateOf("") }
    var ciudad     by remember { mutableStateOf("") }
    var referencia by remember { mutableStateOf("") }

    // ✅ Cargar la dirección original del registro (campo "direccion" en clientes/{uid})
    LaunchedEffect(uid) {
        if (uid.isEmpty()) return@LaunchedEffect
        clienteRef.child("direccion").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                direccionRegistro = snapshot.getValue(String::class.java) ?: ""
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    // Cargar direcciones adicionales guardadas en clientes/{uid}/direcciones/
    LaunchedEffect(uid) {
        if (uid.isEmpty()) return@LaunchedEffect
        dirRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                direcciones = snapshot.children.mapNotNull { child ->
                    Direccion(
                        id          = child.key ?: "",
                        alias       = child.child("alias").getValue(String::class.java) ?: "",
                        calle       = child.child("calle").getValue(String::class.java) ?: "",
                        ciudad      = child.child("ciudad").getValue(String::class.java) ?: "",
                        referencia  = child.child("referencia").getValue(String::class.java) ?: "",
                        esPrincipal = child.child("esPrincipal").getValue(Boolean::class.java) ?: false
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

    fun abrirFormulario(dir: Direccion? = null) {
        editando   = dir
        alias      = dir?.alias ?: ""
        calle      = dir?.calle ?: ""
        ciudad     = dir?.ciudad ?: ""
        referencia = dir?.referencia ?: ""
        showDialog = true
    }

    fun guardarDireccion() {
        val data = mapOf(
            "alias"       to alias.trim(),
            "calle"       to calle.trim(),
            "ciudad"      to ciudad.trim(),
            "referencia"  to referencia.trim(),
            "esPrincipal" to (editando?.esPrincipal ?: false)
        )
        val ref = if (editando != null) dirRef.child(editando!!.id) else dirRef.push()
        ref.setValue(data)
            .addOnSuccessListener {
                showDialog   = false
                snackMessage = if (editando != null) "Dirección actualizada" else "Dirección agregada"
            }
            .addOnFailureListener { snackMessage = "Error al guardar" }
    }

    fun eliminarDireccion(dir: Direccion) {
        dirRef.child(dir.id).removeValue()
            .addOnSuccessListener { snackMessage = "Dirección eliminada" }
    }

    fun marcarPrincipal(dir: Direccion) {
        direcciones.forEach { d ->
            dirRef.child(d.id).child("esPrincipal").setValue(d.id == dir.id)
        }
        snackMessage = "Dirección principal actualizada"
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editando != null) "Editar dirección" else "Nueva dirección", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = alias, onValueChange = { alias = it },
                        label = { Text("Alias (Casa, Trabajo...)") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )
                    OutlinedTextField(
                        value = calle, onValueChange = { calle = it },
                        label = { Text("Calle / Av. / Jr.") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )
                    OutlinedTextField(
                        value = ciudad, onValueChange = { ciudad = it },
                        label = { Text("Ciudad / Distrito") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )
                    OutlinedTextField(
                        value = referencia, onValueChange = { referencia = it },
                        label = { Text("Referencia (opcional)") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { guardarDireccion() },
                    enabled = alias.isNotBlank() && calle.isNotBlank() && ciudad.isNotBlank(),
                    colors  = ButtonDefaults.buttonColors(containerColor = GreenDark)
                ) { Text("Guardar", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Cancelar", color = Color.Gray) }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackState) },
        topBar = {
            TopAppBar(
                title = { Text("Mis direcciones", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = GreenDark)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick        = { abrirFormulario() },
                containerColor = GreenDark,
                contentColor   = Color.White,
                shape          = RoundedCornerShape(16.dp)
            ) { Icon(Icons.Default.Add, contentDescription = "Agregar dirección") }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->

        if (cargando) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GreenDark)
            }
            return@Scaffold
        }

        val hayDireccionRegistro = direccionRegistro.isNotBlank()

        if (!hayDireccionRegistro && direcciones.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.LocationOff, contentDescription = null,
                        tint = Color.LightGray, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Sin direcciones guardadas", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Toca + para agregar una", color = Color.Gray, fontSize = 13.sp)
                }
            }
            return@Scaffold
        }

        LazyColumn(
            modifier            = Modifier.padding(padding).padding(horizontal = 16.dp),
            contentPadding      = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ✅ Dirección de registro, siempre primero
            if (hayDireccionRegistro) {
                item {
                    TarjetaDireccionRegistro(direccion = direccionRegistro)
                }
            }

            items(direcciones, key = { it.id }) { dir ->
                TarjetaDireccion(
                    direccion         = dir,
                    onEditar          = { abrirFormulario(dir) },
                    onEliminar        = { eliminarDireccion(dir) },
                    onMarcarPrincipal = { marcarPrincipal(dir) }
                )
            }
            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

// ── Tarjeta especial para la dirección con la que se registró ────────────────

@Composable
private fun TarjetaDireccionRegistro(direccion: String) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(14.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Home, contentDescription = null, tint = GreenDark, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Dirección de registro", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .background(GreenDark.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("Principal", color = GreenDark, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(direccion, fontSize = 14.sp, color = Color.DarkGray)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Esta es la dirección con la que te registraste. Para cambiarla, edítala desde Información personal.",
                fontSize = 11.sp, color = Color.Gray, lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun TarjetaDireccion(
    direccion: Direccion,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onMarcarPrincipal: () -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(14.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(if (direccion.esPrincipal) 4.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = GreenDark, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(direccion.alias.ifEmpty { "Dirección" },
                    fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                if (direccion.esPrincipal) {
                    Box(
                        modifier = Modifier
                            .background(GreenDark.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("Principal", color = GreenDark, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(direccion.calle, fontSize = 14.sp, color = Color.DarkGray)
            Text(direccion.ciudad, fontSize = 13.sp, color = Color.Gray)
            if (direccion.referencia.isNotEmpty()) {
                Text("Ref: ${direccion.referencia}", fontSize = 12.sp, color = Color.Gray)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!direccion.esPrincipal) {
                    OutlinedButton(
                        onClick  = onMarcarPrincipal,
                        shape    = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        colors   = ButtonDefaults.outlinedButtonColors(contentColor = GreenDark)
                    ) { Text("Hacer principal", fontSize = 12.sp) }
                }
                OutlinedButton(
                    onClick  = onEditar,
                    shape    = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar", fontSize = 12.sp)
                }
                IconButton(onClick = onEliminar, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar",
                        tint = Color(0xFFD32F2F), modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}