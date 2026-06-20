package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth  // ✅ solo un import
import kotlinx.coroutines.launch
import androidx.navigation.NavController
import com.example.campesa.navigation.Routes

val categorias = listOf("Todos", "Tubérculos", "Verduras", "Cereales")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteHomeScreen(
    navController: NavController,
    carrito: MutableList<ItemCarrito>,
    historialPedidos: List<Pedido>,
    pedidoActivo: Pedido?,
    onProductoClick: (String) -> Unit,
    onRealizarPedido: (tipoPago: String) -> Unit,
    onVerPedido: (Pedido) -> Unit,
    onRepetirPedido: (Pedido) -> Unit,
    onVerSeguimiento: () -> Unit,
    onLogout: () -> Unit
) {
    // ✅ uid declarado una sola vez
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope       = rememberCoroutineScope()
    var tabSeleccionado   by remember { mutableStateOf(0) }
    var categoriaSelected by remember { mutableStateOf("Todos") }
    var searchQuery       by remember { mutableStateOf("") }
    var showPagoDialog    by remember { mutableStateOf(false) }
    var showHistorial     by remember { mutableStateOf(false) }
    var alertasNoLeidas   by remember { mutableStateOf(0) }

    // ✅ Reutiliza uid declarado arriba, sin redeclarar
    LaunchedEffect(uid) {
        if (uid.isEmpty()) return@LaunchedEffect
        com.google.firebase.database.FirebaseDatabase.getInstance().reference
            .child("notificaciones").child(uid)
            .addValueEventListener(object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                    alertasNoLeidas = snapshot.children.count {
                        it.child("leida").value as? Boolean == false
                    }
                }
                override fun onCancelled(error: com.google.firebase.database.DatabaseError) {}
            })
    }

    if (showPagoDialog) {
        val total = carrito.sumOf { it.presentacion.precio * it.cantidad } + 15.0
        PagoDialog(
            total       = total,
            onConfirmar = { tipoPago ->
                showPagoDialog = false
                onRealizarPedido(tipoPago)
            },
            onDismiss = { showPagoDialog = false }
        )
    }

    if (showHistorial) {
        HistorialPedidosSheet(
            pedidos         = historialPedidos,
            onVerPedido     = { pedido -> showHistorial = false; onVerPedido(pedido) },
            onRepetirPedido = { pedido -> showHistorial = false; onRepetirPedido(pedido) },
            onDismiss       = { showHistorial = false }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            MenuCliente(
                onInformacionPersonal = { navController.navigate(Routes.INFO_PERSONAL) },
                onAyuda              = { /* pendiente: AyudaScreen */ },
                onMisPedidos         = { navController.navigate(Routes.MIS_PEDIDOS) },
                onFavoritos          = { navController.navigate(Routes.FAVORITOS) },
                onDirecciones        = { navController.navigate(Routes.DIRECCIONES) },
                onNotificaciones     = { navController.navigate(Routes.NOTIFICACIONES) },
                onInformacionLegal   = { },
                onLibroReclamaciones = { },
                onCerrarSesionOtros  = { },
                onLogout             = onLogout,
                onEliminarCuenta     = { },
                onClose              = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text("Campesa", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = GreenDark)
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menú", tint = GreenDark)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
            },
            bottomBar = {
                ClienteBottomBar(
                    tabSeleccionado  = tabSeleccionado,
                    carritoCount     = carrito.sumOf { it.cantidad },
                    pedidoActivo     = pedidoActivo,
                    alertasNoLeidas  = alertasNoLeidas,
                    onTabClick       = { tabSeleccionado = it },
                    onVerSeguimiento = onVerSeguimiento
                )
            },
            containerColor = Color(0xFFF5F5F0)
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                when (tabSeleccionado) {
                    0 -> InicioTab(
                        searchQuery       = searchQuery,
                        onSearchChange    = { searchQuery = it },
                        categoriaSelected = categoriaSelected,
                        onCategoriaClick  = { categoriaSelected = it },
                        onProductoClick   = onProductoClick
                    )
                    1 -> CarritoTab(
                        carrito          = carrito,
                        onRealizarPedido = { showPagoDialog = true }
                    )
                    2 -> AlertasScreen(uid = uid)
                }
            }
        }
    }
}

// ── Historial de pedidos ──────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialPedidosSheet(
    pedidos: List<Pedido>,
    onVerPedido: (Pedido) -> Unit,
    onRepetirPedido: (Pedido) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = Color(0xFFF5F5F0)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                "Mis Pedidos",
                fontWeight = FontWeight.Bold,
                fontSize   = 20.sp,
                modifier   = Modifier.padding(bottom = 16.dp)
            )

            if (pedidos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📦", fontSize = 48.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Aún no tienes pedidos", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Tus pedidos aparecerán aquí", color = Color.Gray, fontSize = 13.sp)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pedidos.forEach { pedido ->
                        TarjetaHistorialPedido(
                            pedido    = pedido,
                            onVer     = { onVerPedido(pedido) },
                            onRepetir = { onRepetirPedido(pedido) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TarjetaHistorialPedido(
    pedido: Pedido,
    onVer: () -> Unit,
    onRepetir: () -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pedido #${pedido.numeroPedido}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                EstadoBadge(estadoIndex = pedido.estadoIndex)
            }

            Spacer(modifier = Modifier.height(8.dp))

            pedido.items.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.producto.emoji, fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "${item.producto.nombre} · ${item.presentacion.nombre} x${item.cantidad}",
                        fontSize  = 13.sp,
                        color     = Color.Gray,
                        maxLines  = 1,
                        overflow  = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Total: S/ ${"%.2f".format(pedido.total)}",
                    fontWeight = FontWeight.Bold,
                    color      = GreenDark,
                    fontSize   = 14.sp
                )
                Text(
                    if (pedido.tipoPago == "efectivo") "💵 Efectivo" else "💳 En línea",
                    fontSize = 12.sp,
                    color    = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick  = onVer,
                    modifier = Modifier.weight(1f),
                    shape    = RoundedCornerShape(10.dp)
                ) {
                    Text("Ver detalle", fontSize = 13.sp, color = GreenDark)
                }
                Button(
                    onClick  = onRepetir,
                    modifier = Modifier.weight(1f),
                    shape    = RoundedCornerShape(10.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = GoldenBtn)
                ) {
                    Text("Repetir", fontSize = 13.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun EstadoBadge(estadoIndex: Int) {
    val (texto, color) = when (estadoIndex) {
        0    -> "En cosecha" to Color(0xFF4CAF50)
        1    -> "En camino"  to Color(0xFFFF9800)
        2    -> "Entregado"  to GreenDark
        else -> "Pendiente"  to Color.Gray
    }
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(texto, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

// ── Tab Inicio ────────────────────────────────────────────────────────────────

@Composable
fun InicioTab(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    categoriaSelected: String,
    onCategoriaClick: (String) -> Unit,
    onProductoClick: (String) -> Unit
) {
    val todosLosProductos  = rememberProductosCombinados()
    val productosFiltrados = todosLosProductos.filter { p ->
        (categoriaSelected == "Todos" || p.categoria == categoriaSelected) &&
                (searchQuery.isEmpty() || p.nombre.contains(searchQuery, ignoreCase = true))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value         = searchQuery,
            onValueChange = onSearchChange,
            placeholder   = { Text("Buscar verduras, tubérculos...") },
            leadingIcon   = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
            modifier      = Modifier.fillMaxWidth(),
            shape         = RoundedCornerShape(24.dp),
            colors        = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor    = Color.Transparent,
                focusedBorderColor      = GreenDark,
                unfocusedContainerColor = Color.White,
                focusedContainerColor   = Color.White
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(20.dp))
        Text("Categorías", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categorias) { cat ->
                val seleccionado = cat == categoriaSelected
                Button(
                    onClick        = { onCategoriaClick(cat) },
                    shape          = RoundedCornerShape(24.dp),
                    colors         = ButtonDefaults.buttonColors(
                        containerColor = if (seleccionado) GreenDark else Color.White,
                        contentColor   = if (seleccionado) Color.White else Color.Black
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    elevation      = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(cat, fontSize = 13.sp, fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("Productos destacados", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(10.dp))

        productosFiltrados.chunked(2).forEach { fila ->
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                fila.forEach { producto ->
                    ProductoCard(
                        producto = producto,
                        modifier = Modifier.weight(1f),
                        onClick  = { onProductoClick(producto.id) }
                    )
                }
                if (fila.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

// ── Card de producto ──────────────────────────────────────────────────────────

@Composable
fun ProductoCard(producto: Producto, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Card(
        modifier  = modifier.clickable { onClick() },
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column {
            Box(
                modifier         = Modifier.fillMaxWidth().height(100.dp).background(Color(0xFFE8F5E9)),
                contentAlignment = Alignment.Center
            ) {
                Text(producto.emoji, fontSize = 48.sp)
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(producto.nombre, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("👤", fontSize = 11.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(producto.agricultor, fontSize = 11.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(producto.precio, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GreenDark)
                    Text(producto.unidad, fontSize = 10.sp, color = Color.Gray)
                }
            }
        }
    }
}

// ── Tab Carrito ───────────────────────────────────────────────────────────────

@Composable
fun CarritoTab(carrito: MutableList<ItemCarrito>, onRealizarPedido: () -> Unit) {
    if (carrito.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🛒", fontSize = 64.sp)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Tu carrito está vacío", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Agrega productos desde Inicio", color = Color.Gray, fontSize = 14.sp)
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("Mi carrito", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(12.dp))

            carrito.forEachIndexed { index, item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.producto.emoji, fontSize = 36.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.producto.nombre, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(item.presentacion.nombre, color = Color.Gray, fontSize = 12.sp)
                            Text("S/ ${"%.2f".format(item.presentacion.precio * item.cantidad)}", fontWeight = FontWeight.Bold, color = GreenDark)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                if (item.cantidad > 1) carrito[index] = item.copy(cantidad = item.cantidad - 1)
                                else carrito.removeAt(index)
                            }) { Text("−", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                            Text("${item.cantidad}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = {
                                carrito[index] = item.copy(cantidad = item.cantidad + 1)
                            }) { Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))
            val subtotal = carrito.sumOf { it.presentacion.precio * it.cantidad }
            val envio    = 15.0
            val total    = subtotal + envio

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(12.dp),
                colors   = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subtotal", color = Color.Gray)
                        Text("S/ ${"%.2f".format(subtotal)}", color = Color.Gray)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Envío", color = Color.Gray)
                        Text("S/ ${"%.2f".format(envio)}", color = Color.Gray)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("S/ ${"%.2f".format(total)}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GreenDark)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick  = onRealizarPedido,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(12.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = GoldenBtn)
            ) {
                Text("Realizar pedido", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("Agregar al pedido", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GreenDark)
            Spacer(modifier = Modifier.height(12.dp))

            val sugeridos = productosEjemplo
                .filter { p -> carrito.none { it.producto.id == p.id } }
                .take(4)
                .ifEmpty { productosEjemplo.take(4) }

            sugeridos.chunked(2).forEach { fila ->
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    fila.forEach { producto ->
                        Card(
                            modifier  = Modifier.weight(1f),
                            shape     = RoundedCornerShape(16.dp),
                            colors    = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                            elevation = CardDefaults.cardElevation(0.dp)
                        ) {
                            Column(
                                modifier            = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(producto.emoji, fontSize = 44.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(producto.nombre, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Color.Black)
                            }
                        }
                    }
                    if (fila.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ── Tab Chat ──────────────────────────────────────────────────────────────────

@Composable
fun ChatTab() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("💬", fontSize = 64.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text("Sin conversaciones", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Aquí podrás chatear con agricultores", color = Color.Gray, fontSize = 14.sp)
        }
    }
}

// ── Bottom Bar ────────────────────────────────────────────────────────────────

@Composable
fun ClienteBottomBar(
    tabSeleccionado: Int,
    carritoCount: Int,
    pedidoActivo: Pedido?,
    alertasNoLeidas: Int,
    onTabClick: (Int) -> Unit,
    onVerSeguimiento: () -> Unit
) {
    val mostrarSeguimiento = pedidoActivo != null && pedidoActivo.estadoIndex < 2

    NavigationBar(containerColor = Color.White) {

        NavigationBarItem(
            selected = tabSeleccionado == 0,
            onClick  = { onTabClick(0) },
            icon     = { Text("🏠", fontSize = 20.sp) },
            label    = { Text("Inicio", fontSize = 11.sp) },
            colors   = NavigationBarItemDefaults.colors(
                selectedIconColor = GreenDark,
                selectedTextColor = GreenDark,
                indicatorColor    = Color(0xFFE8F5E9)
            )
        )

        NavigationBarItem(
            selected = tabSeleccionado == 1,
            onClick  = { onTabClick(1) },
            icon = {
                Box {
                    Text("🛒", fontSize = 20.sp)
                    if (carritoCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(Color.Red),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$carritoCount", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            label  = { Text("Carrito", fontSize = 11.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = GreenDark,
                selectedTextColor = GreenDark,
                indicatorColor    = Color(0xFFE8F5E9)
            )
        )

        if (mostrarSeguimiento) {
            NavigationBarItem(
                selected = false,
                onClick  = { onVerSeguimiento() },
                icon = {
                    Box {
                        Text("📦", fontSize = 20.sp)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF9800))
                        )
                    }
                },
                label  = { Text("En ruta", fontSize = 11.sp, color = Color(0xFFFF9800), fontWeight = FontWeight.Bold) },
                colors = NavigationBarItemDefaults.colors(
                    unselectedIconColor = Color(0xFFFF9800),
                    indicatorColor      = Color.Transparent
                )
            )
        }

        NavigationBarItem(
            selected = tabSeleccionado == 2,
            onClick  = { onTabClick(2) },
            icon = {
                Box {
                    Text("🔔", fontSize = 20.sp)
                    if (alertasNoLeidas > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(Color.Red),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text           = if (alertasNoLeidas > 9) "9+" else "$alertasNoLeidas",
                                color          = Color.White,
                                fontSize       = 9.sp,
                                fontWeight     = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            label  = { Text("Alertas", fontSize = 11.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = GreenDark,
                selectedTextColor = GreenDark,
                indicatorColor    = Color(0xFFE8F5E9)
            )
        )
    }
}

// DrawerContent y DrawerItem eliminados — ahora viven en MenuCliente.kt