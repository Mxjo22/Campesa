package com.example.campesa

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PagoDialog(
    total: Double,
    onConfirmar: (tipoPago: String) -> Unit,
    onDismiss: () -> Unit
) {
    var tipoPago by remember { mutableStateOf("efectivo") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Confirmar pedido", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column {
                Text(
                    "Total a pagar: S/ ${"%.2f".format(total)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = GreenDark
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text("Elige el método de pago:", fontSize = 14.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(10.dp))

                // Opción efectivo
                OpcionPago(
                    emoji    = "💵",
                    titulo   = "Efectivo al recibir",
                    subtitulo = "Pagas cuando llegue tu pedido",
                    seleccionado = tipoPago == "efectivo",
                    onClick  = { tipoPago = "efectivo" }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Opción en línea
                OpcionPago(
                    emoji    = "💳",
                    titulo   = "Pago en línea",
                    subtitulo = "Yape, Plin o tarjeta",
                    seleccionado = tipoPago == "online",
                    onClick  = { tipoPago = "online" }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmar(tipoPago) },
                colors = ButtonDefaults.buttonColors(containerColor = GreenDark),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Confirmar pedido", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color.Gray)
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun OpcionPago(
    emoji: String,
    titulo: String,
    subtitulo: String,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(
                width = 2.dp,
                color = if (seleccionado) GreenDark else Color.LightGray,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 28.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitulo, color = Color.Gray, fontSize = 12.sp)
        }
        RadioButton(
            selected = seleccionado,
            onClick  = onClick,
            colors   = RadioButtonDefaults.colors(selectedColor = GreenDark)
        )
    }
}