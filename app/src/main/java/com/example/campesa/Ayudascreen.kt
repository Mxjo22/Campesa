package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class MensajeAyuda(
    val id: String        = "",
    val texto: String     = "",
    val emisorUid: String = "",
    val esAdmin: Boolean  = false,
    val timestamp: Long   = 0L,
    val nombreEmisor: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyudaScreen(onBack: () -> Unit) {
    val currentUser = FirebaseAuth.getInstance().currentUser
    val uid         = currentUser?.uid ?: ""
    val dbRef       = FirebaseDatabase.getInstance().reference
        .child("ayuda").child(uid)

    var mensajes      by remember { mutableStateOf<List<MensajeAyuda>>(emptyList()) }
    var textoMensaje  by remember { mutableStateOf("") }
    var nombreCliente by remember { mutableStateOf("") }
    val listState     = rememberLazyListState()
    val scope         = rememberCoroutineScope()

    // Cargar nombre del cliente
    LaunchedEffect(uid) {
        if (uid.isEmpty()) return@LaunchedEffect
        FirebaseDatabase.getInstance().reference
            .child("clientes").child(uid).child("nombre")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    nombreCliente = snapshot.getValue(String::class.java) ?: "Cliente"
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    // Escuchar mensajes en tiempo real
    LaunchedEffect(uid) {
        if (uid.isEmpty()) return@LaunchedEffect
        dbRef.child("mensajes")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val lista = snapshot.children.mapNotNull { snap ->
                        MensajeAyuda(
                            id           = snap.key ?: "",
                            texto        = snap.child("texto").getValue(String::class.java) ?: "",
                            emisorUid    = snap.child("emisorUid").getValue(String::class.java) ?: "",
                            esAdmin      = snap.child("esAdmin").getValue(Boolean::class.java) ?: false,
                            timestamp    = snap.child("timestamp").getValue(Long::class.java) ?: 0L,
                            nombreEmisor = snap.child("nombreEmisor").getValue(String::class.java) ?: ""
                        )
                    }.sortedBy { it.timestamp }
                    mensajes = lista
                    // Scroll al último mensaje
                    scope.launch {
                        if (lista.isNotEmpty()) listState.animateScrollToItem(lista.size - 1)
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        // Marcar conversación como activa para que admin la vea
        dbRef.child("info").setValue(mapOf(
            "uid"          to uid,
            "nombre"       to nombreCliente,
            "ultimaActividad" to ServerValue.TIMESTAMP,
            "abierto"      to true
        ))
    }

    fun enviarMensaje() {
        val texto = textoMensaje.trim()
        if (texto.isEmpty()) return

        val key     = dbRef.child("mensajes").push().key ?: return
        val mensaje = mapOf(
            "texto"        to texto,
            "emisorUid"    to uid,
            "esAdmin"      to false,
            "timestamp"    to ServerValue.TIMESTAMP,
            "nombreEmisor" to nombreCliente
        )
        dbRef.child("mensajes").child(key).setValue(mensaje)
        // Actualizar resumen para el admin
        dbRef.child("info").updateChildren(mapOf(
            "ultimoMensaje"   to texto,
            "ultimaActividad" to ServerValue.TIMESTAMP,
            "nombre"          to nombreCliente,
            "uid"             to uid,
            "noLeidos"        to ServerValue.increment(1)
        ))
        textoMensaje = ""
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(GreenDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("C", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Soporte Campesa", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("En línea", fontSize = 11.sp, color = Color(0xFF4CAF50))
                        }
                    }
                },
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
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // Mensaje de bienvenida si no hay mensajes
            if (mensajes.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier.size(64.dp).clip(CircleShape).background(GreenDark.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("💬", fontSize = 32.sp)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("¿Necesitas ayuda?", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Escríbenos y un administrador\nte responderá a la brevedad.",
                            fontSize = 14.sp,
                            color    = Color.Gray,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                // Lista de mensajes
                LazyColumn(
                    state            = listState,
                    modifier         = Modifier.weight(1f).padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding   = PaddingValues(vertical = 12.dp)
                ) {
                    items(mensajes) { mensaje ->
                        BurbujaMensaje(
                            mensaje  = mensaje,
                            esPropio = mensaje.emisorUid == uid
                        )
                    }
                }
            }

            // Campo de texto
            Surface(
                color     = Color.White,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value         = textoMensaje,
                        onValueChange = { textoMensaje = it },
                        placeholder   = { Text("Escribe tu mensaje...", fontSize = 14.sp) },
                        modifier      = Modifier.weight(1f),
                        shape         = RoundedCornerShape(24.dp),
                        colors        = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor    = Color(0xFFEEEEEE),
                            focusedBorderColor      = GreenDark,
                            unfocusedContainerColor = Color(0xFFF5F5F5),
                            focusedContainerColor   = Color(0xFFF5F5F5)
                        ),
                        maxLines = 4
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick  = { enviarMensaje() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (textoMensaje.isNotBlank()) GreenDark else Color.LightGray)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar",
                            tint     = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BurbujaMensaje(mensaje: MensajeAyuda, esPropio: Boolean) {
    val hora = remember(mensaje.timestamp) {
        if (mensaje.timestamp > 0)
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(mensaje.timestamp))
        else ""
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (esPropio) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (esPropio) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            if (!esPropio) {
                Text(
                    "Soporte",
                    fontSize   = 11.sp,
                    color      = Color.Gray,
                    modifier   = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )
            }
            Box(
                modifier = Modifier
                    .background(
                        color = if (esPropio) GreenDark else Color.White,
                        shape = RoundedCornerShape(
                            topStart    = 16.dp,
                            topEnd      = 16.dp,
                            bottomStart = if (esPropio) 16.dp else 4.dp,
                            bottomEnd   = if (esPropio) 4.dp else 16.dp
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text     = mensaje.texto,
                    color    = if (esPropio) Color.White else Color.Black,
                    fontSize = 14.sp
                )
            }
            Text(
                text     = hora,
                fontSize = 10.sp,
                color    = Color.Gray,
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}