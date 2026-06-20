package com.example.campesa

// ── Modelos de datos ──────────────────────────────────────────────────────────

data class Producto(
    val id: String,             // ← ahora String (compatible con Firebase y ejemplo)
    val nombre: String,
    val agricultor: String,
    val precio: String,
    val unidad: String,
    val emoji: String,
    val categoria: String,
    val agricultorId: String = "",
    val descripcion: String  = "",
    val ubicacion: String    = "",
    val rating: Double       = 4.5
)

data class Presentacion(
    val nombre: String,
    val precio: Double
)

data class ItemCarrito(
    val producto: Producto,
    val presentacion: Presentacion,
    var cantidad: Int
)

data class Pedido(
    val numeroPedido: String,
    val items: List<ItemCarrito>,
    val tipoPago: String,
    val estadoIndex: Int,
    val llegadaEstimada: String,
    val envioDesde: String,
    val costoEnvio: Double,
    val total: Double
)

val estadosPedido = listOf("En cosecha", "En camino", "Entregado")

// ── Productos de ejemplo (ids con prefijo "ej_" para no chocar con Firebase) ──

val productosEjemplo = listOf(
    Producto("ej_1", "Papa Amarilla",  "Carlos Quispe",  "S/ 95.00",  "/ saco 25kg", "🥔", "Tubérculos"),
    Producto("ej_2", "Zanahoria",      "Rosa Mamani",    "S/ 45.00",  "/ caja 20kg", "🥕", "Verduras"),
    Producto("ej_3", "Maíz Chulpi",    "Juan Huanca",    "S/ 30.00",  "/ arroba",    "🌽", "Cereales"),
    Producto("ej_4", "Tomate",         "Elena Condori",  "S/ 35.00",  "/ jabas",     "🍅", "Verduras"),
    Producto("ej_5", "Oca",            "Pedro Ticona",   "S/ 20.00",  "/ kg",        "🟠", "Tubérculos"),
    Producto("ej_6", "Quinua",         "María Apaza",    "S/ 80.00",  "/ saco 10kg", "🌾", "Cereales"),
    Producto("ej_7", "Lechuga",        "Ana Flores",     "S/ 15.00",  "/ docena",    "🥬", "Verduras"),
    Producto("ej_8", "Olluco",         "Luis Mamani",    "S/ 25.00",  "/ kg",        "🟡", "Tubérculos"),
)

val presentacionesPorProducto = mapOf(
    "ej_1" to listOf(Presentacion("Saco 25 kg", 95.0),  Presentacion("Saco 50 kg", 187.50)),
    "ej_2" to listOf(Presentacion("Caja 20 kg", 45.0),  Presentacion("Caja 40 kg", 88.0)),
    "ej_3" to listOf(Presentacion("Arroba",     30.0),  Presentacion("Saco 50 kg", 120.0)),
    "ej_4" to listOf(Presentacion("Jabas",      35.0),  Presentacion("Caja 20 kg", 65.0)),
    "ej_5" to listOf(Presentacion("1 kg",       20.0),  Presentacion("5 kg",       95.0)),
    "ej_6" to listOf(Presentacion("Saco 10 kg", 80.0),  Presentacion("Saco 25 kg", 190.0)),
    "ej_7" to listOf(Presentacion("Docena",     15.0),  Presentacion("Ciento",     120.0)),
    "ej_8" to listOf(Presentacion("1 kg",       25.0),  Presentacion("5 kg",       115.0)),
)

val descripcionesPorProducto = mapOf(
    "ej_1" to "Tubérculo premium del Valle del Colca. Ideal para purés, causas y salsas. Su sabor delicado y color dorado garantizan calidad constante en tu cocina.",
    "ej_2" to "Zanahoria fresca de los valles andinos. Rica en vitamina A, perfecta para ensaladas, jugos y guisos. Cosecha directa del campo a tu mesa.",
    "ej_3" to "Maíz Chulpi tostado y seco, ideal para cancha y snacks. Cultivado en los valles interandinos con técnicas tradicionales.",
    "ej_4" to "Tomate fresco de temporada, jugoso y de sabor intenso. Ideal para salsas, ensaladas y todo tipo de preparaciones.",
    "ej_5" to "Oca andina de pulpa firme y sabor ligeramente dulce. Tubérculo nativo con alto contenido nutricional.",
    "ej_6" to "Quinua real orgánica, el superalimento de los Andes. Alta en proteínas y libre de gluten. Directa del altiplano a tu cocina.",
    "ej_7" to "Lechuga hidropónica fresca, crujiente y libre de pesticidas. Cosechada el mismo día del envío.",
    "ej_8" to "Olluco andino de primera calidad. Tubérculo nativo ideal para guisos y sopas tradicionales."
)

val agricultoresPorProducto = mapOf(
    "ej_1" to Triple("Carlos Quispe Mamani", "Chivay, Arequipa", 4.8),
    "ej_2" to Triple("Rosa Mamani",          "Juliaca, Puno",    4.6),
    "ej_3" to Triple("Juan Huanca",          "Urubamba, Cusco",  4.9),
    "ej_4" to Triple("Elena Condori",        "Majes, Arequipa",  4.7),
    "ej_5" to Triple("Pedro Ticona",         "Puno",             4.5),
    "ej_6" to Triple("María Apaza",          "Puno",             4.9),
    "ej_7" to Triple("Ana Flores",           "Lima",             4.8),
    "ej_8" to Triple("Luis Mamani",          "Puno",             4.6),
)

// ── Helpers para obtener info de un producto, sea de ejemplo o de Firebase ────

fun descripcionDe(producto: Producto): String =
    descripcionesPorProducto[producto.id] ?: producto.descripcion.ifEmpty {
        "Producto fresco directo del agricultor, cultivado con dedicación y calidad."
    }

fun presentacionesDe(producto: Producto): List<Presentacion> {
    presentacionesPorProducto[producto.id]?.let { return it }
    // Para productos reales de Firebase: una sola presentación basada en su precio/unidad
    val precioNumerico = producto.precio.replace("S/", "").trim().toDoubleOrNull() ?: 0.0
    val nombreUnidad    = producto.unidad.replace("/", "").trim().ifEmpty { "Unidad" }
    return listOf(Presentacion(nombreUnidad, precioNumerico))
}

fun agricultorInfoDe(producto: Producto): Triple<String, String, Double> {
    agricultoresPorProducto[producto.id]?.let { return it }
    return Triple(
        producto.agricultor.ifEmpty { "Agricultor" },
        producto.ubicacion.ifEmpty { "Perú" },
        producto.rating
    )
}