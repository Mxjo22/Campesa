package com.example.campesa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.campesa.navigation.Routes
import com.example.campesa.ui.theme.CampesaTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampesaTheme {
                CampesaApp()
            }
        }
    }
}

@Composable
fun CampesaApp() {
    val navController = rememberNavController()
    val auth          = FirebaseAuth.getInstance()
    val db            = FirebaseDatabase.getInstance().reference

    // ✅ uid reactivo: se actualiza automáticamente en login/logout
    var uid by remember { mutableStateOf(auth.currentUser?.uid ?: "") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            uid = firebaseAuth.currentUser?.uid ?: ""
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val carrito          = remember(uid) { mutableStateListOf<ItemCarrito>() }
    val historialPedidos = remember(uid) { mutableStateListOf<Pedido>() }
    var pedidoActual     by remember(uid) { mutableStateOf<Pedido?>(null) }

    // Estados de carga
    var cargandoRol      by remember { mutableStateOf(true) }
    var startDestination by remember { mutableStateOf(Routes.WELCOME) }

    // Detectar destino inicial según rol
    LaunchedEffect(uid) {
        cargandoRol = true   // ✅ vuelve a mostrar el loading cada vez que cambia el uid (login/logout)

        if (uid.isEmpty()) {
            startDestination = Routes.WELCOME
            cargandoRol      = false
            return@LaunchedEffect
        }

        // Primero verifica si es administrador (nodo separado "administradores")
        db.child("administradores").child(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshotAdmin: DataSnapshot) {
                    if (snapshotAdmin.exists()) {
                        startDestination = Routes.HOME_ADMIN
                        cargandoRol      = false
                    } else {
                        // Si no es admin, verifica cliente o agricultor
                        db.child("clientes").child(uid)
                            .addListenerForSingleValueEvent(object : ValueEventListener {
                                override fun onDataChange(snapshot: DataSnapshot) {
                                    startDestination = if (snapshot.exists()) Routes.HOME_CLIENT else Routes.HOME_FARMER
                                    cargandoRol      = false
                                }
                                override fun onCancelled(error: DatabaseError) {
                                    startDestination = Routes.HOME_CLIENT
                                    cargandoRol      = false
                                }
                            })
                    }
                }
                override fun onCancelled(error: DatabaseError) {
                    cargandoRol = false
                }
            })

        // Cargar carrito
        db.child("carritos").child(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    carrito.clear()
                    snapshot.children.forEach { child ->
                        val productoId = child.child("productoId").value as? String ?: return@forEach
                        val presNombre = child.child("presentacionNombre").value as? String ?: return@forEach
                        val presPrecio = (child.child("presentacionPrecio").value as? Number)?.toDouble() ?: return@forEach
                        val cantidad   = (child.child("cantidad").value as? Long)?.toInt() ?: return@forEach
                        val producto   = productosEjemplo.find { it.id == productoId } ?: return@forEach
                        carrito.add(ItemCarrito(producto, Presentacion(presNombre, presPrecio), cantidad))
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        // Cargar historial de pedidos
        db.child("pedidos").child(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    historialPedidos.clear()
                    snapshot.children.forEach { child ->
                        historialPedidos.add(0, Pedido(
                            numeroPedido    = child.child("numeroPedido").value as? String ?: "",
                            items           = emptyList(),
                            tipoPago        = child.child("tipoPago").value as? String ?: "efectivo",
                            estadoIndex     = (child.child("estadoIndex").value as? Long)?.toInt() ?: 0,
                            llegadaEstimada = child.child("llegadaEstimada").value as? String ?: "",
                            envioDesde      = child.child("envioDesde").value as? String ?: "",
                            costoEnvio      = (child.child("costoEnvio").value as? Number)?.toDouble() ?: 0.0,
                            total           = (child.child("total").value as? Number)?.toDouble() ?: 0.0
                        ))
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    // Pantalla de carga mientras detecta el rol
    if (cargandoRol) {
        Box(
            modifier = Modifier.fillMaxSize().background(GreenDark),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Color.White)
            }
        }
        return
    }

    fun guardarCarritoFirebase() {
        if (uid.isEmpty()) return
        val data = carrito.map { item ->
            mapOf(
                "productoId"         to item.producto.id,
                "presentacionNombre" to item.presentacion.nombre,
                "presentacionPrecio" to item.presentacion.precio,
                "cantidad"           to item.cantidad
            )
        }
        db.child("carritos").child(uid).setValue(data)
    }

    fun crearPedido(tipoPago: String): Pedido {
        val costoEnvio = 15.0
        val total      = carrito.sumOf { it.presentacion.precio * it.cantidad } + costoEnvio
        val numero     = System.currentTimeMillis().toString().takeLast(8)
        val pedido = Pedido(
            numeroPedido    = "2024-$numero",
            items           = carrito.toList(),
            tipoPago        = tipoPago,
            estadoIndex     = 0,
            llegadaEstimada = "2–3 días hábiles",
            envioDesde      = carrito.firstOrNull()?.let {
                agricultoresPorProducto[it.producto.id]?.second ?: "Arequipa"
            } ?: "Arequipa",
            costoEnvio      = costoEnvio,
            total           = total
        )

        // Guardar pedido del cliente
        db.child("pedidos").child(uid).child(numero).setValue(
            mapOf(
                "numeroPedido"    to pedido.numeroPedido,
                "tipoPago"        to tipoPago,
                "estadoIndex"     to 0,
                "llegadaEstimada" to pedido.llegadaEstimada,
                "envioDesde"      to pedido.envioDesde,
                "costoEnvio"      to costoEnvio,
                "total"           to total
            )
        )

        // Notificar al agricultor
        carrito.forEach { item ->
            db.child("productos").orderByChild("agricultorNombre")
                .equalTo(item.producto.agricultor)
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        snapshot.children.firstOrNull()?.let { prod ->
                            val agricultorId = prod.child("agricultorId").value as? String ?: return
                            val itemsResumen = carrito
                                .filter { it.producto.agricultor == item.producto.agricultor }
                                .joinToString(", ") { "${it.producto.nombre} x${it.cantidad}" }
                            db.child("pedidosAgricultores").child(agricultorId).child(numero).setValue(
                                mapOf(
                                    "clienteEmail" to (auth.currentUser?.email ?: ""),
                                    "items"        to itemsResumen,
                                    "total"        to total,
                                    "tipoPago"     to tipoPago,
                                    "estadoIndex"  to 0,
                                    "fecha"        to System.currentTimeMillis()
                                )
                            )
                        }
                    }
                    override fun onCancelled(error: DatabaseError) {}
                })
        }

        historialPedidos.add(0, pedido)
        return pedido
    }

    NavHost(navController = navController, startDestination = startDestination) {

        composable(Routes.WELCOME) {
            WelcomeScreen(
                onLoginClick    = { navController.navigate(Routes.LOGIN) },
                onRegisterClick = { navController.navigate(Routes.REGISTER) }
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                onBack          = { navController.popBackStack() },
                onLoginSuccess  = { loginUid ->
                    android.util.Log.d("ADMIN_DEBUG", "UID recibido: $loginUid")
                    db.child("administradores").child(loginUid)
                        .addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(snapshotAdmin: DataSnapshot) {
                                if (snapshotAdmin.exists()) {
                                    navController.navigate(Routes.HOME_ADMIN) {
                                        popUpTo(Routes.WELCOME) { inclusive = true }
                                    }
                                } else {
                                    db.child("clientes").child(loginUid)
                                        .addListenerForSingleValueEvent(object : ValueEventListener {
                                            override fun onDataChange(snapshot: DataSnapshot) {
                                                val dest = if (snapshot.exists()) Routes.HOME_CLIENT else Routes.HOME_FARMER
                                                navController.navigate(dest) {
                                                    popUpTo(Routes.WELCOME) { inclusive = true }
                                                }
                                            }
                                            override fun onCancelled(error: DatabaseError) {
                                                navController.navigate(Routes.HOME_CLIENT) {
                                                    popUpTo(Routes.WELCOME) { inclusive = true }
                                                }
                                            }
                                        })
                                }
                            }
                            override fun onCancelled(error: DatabaseError) {}
                        })
                },
                onRegisterClick = { navController.navigate(Routes.REGISTER) }
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onBack            = { navController.popBackStack() },
                onRegisterSuccess = { _ ->
                    navController.navigate(Routes.WELCOME) {
                        popUpTo(Routes.WELCOME) { inclusive = true }
                    }
                },
                onLoginClick = { navController.navigate(Routes.LOGIN) }
            )
        }

        // ── Vista Cliente ─────────────────────────────────────────────────────
        composable(Routes.HOME_CLIENT) {
            ClienteHomeScreen(
                navController    = navController,
                carrito          = carrito,
                historialPedidos = historialPedidos,
                pedidoActivo     = pedidoActual,
                onProductoClick  = { id -> navController.navigate(Routes.productoDetalle(id)) },
                onRealizarPedido = { tipoPago ->
                    val pedido = crearPedido(tipoPago)
                    pedidoActual = pedido
                    carrito.clear()
                    guardarCarritoFirebase()
                    navController.navigate(Routes.SEGUIMIENTO)
                },
                onVerPedido      = { pedido -> pedidoActual = pedido; navController.navigate(Routes.SEGUIMIENTO) },
                onRepetirPedido  = { pedido ->
                    pedido.items.forEach { item ->
                        val existente = carrito.find {
                            it.producto.id == item.producto.id &&
                                    it.presentacion.nombre == item.presentacion.nombre
                        }
                        if (existente != null) existente.cantidad += item.cantidad
                        else carrito.add(item.copy())
                    }
                    guardarCarritoFirebase()
                },
                onVerSeguimiento = { navController.navigate(Routes.SEGUIMIENTO) },
                onLogout = {
                    guardarCarritoFirebase()
                    carrito.clear()
                    historialPedidos.clear()
                    pedidoActual = null
                    auth.signOut()
                    navController.navigate(Routes.WELCOME) {
                        popUpTo(Routes.HOME_CLIENT) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.SEGUIMIENTO) {
            pedidoActual?.let { pedido ->
                SeguimientoScreen(pedido = pedido, onBack = { navController.popBackStack() })
            }
        }

        // ── Pantallas del menú Cliente ────────────────────────────────────────

        composable(Routes.INFO_PERSONAL) {
            InformacionPersonalScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.DIRECCIONES) {
            DireccionesScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.FAVORITOS) {
            FavoritosScreen(
                onBack          = { navController.popBackStack() },
                onProductoClick = { id -> navController.navigate(Routes.productoDetalle(id)) }
            )
        }

        composable(Routes.MIS_PEDIDOS) {
            MisPedidosScreen(
                onBack = { navController.popBackStack() },
                onRepetirPedido = { /* agregar al carrito según tu lógica */ }
            )
        }

        composable(Routes.NOTIFICACIONES) {
            NotificacionesScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route     = Routes.PRODUCTO_DETALLE,
            arguments = listOf(navArgument("productoId") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("productoId") ?: ""
            ProductoDetalleScreen(
                productoId         = id,
                onBack             = { navController.popBackStack() },
                onAgregarAlCarrito = { producto, presentacion, cantidad ->
                    val existente = carrito.find {
                        it.producto.id == producto.id &&
                                it.presentacion.nombre == presentacion.nombre
                    }
                    if (existente != null) existente.cantidad += cantidad
                    else carrito.add(ItemCarrito(producto, presentacion, cantidad))
                    guardarCarritoFirebase()
                },
                onChatClick = { navController.navigate(Routes.HOME_CLIENT) }
            )
        }

        // ── Vista Agricultor ──────────────────────────────────────────────────
        composable(Routes.HOME_FARMER) {
            AgricultorHomeScreen(
                onLogout           = {
                    auth.signOut()
                    navController.navigate(Routes.WELCOME) {
                        popUpTo(Routes.HOME_FARMER) { inclusive = true }
                    }
                },
                onMisProductos     = { navController.navigate(Routes.AGRICULTOR_PRODUCTOS) },
                onMisPedidos       = { navController.navigate(Routes.AGRICULTOR_PEDIDOS) },
                onPublicarProducto = { navController.navigate(Routes.PUBLICAR_PRODUCTO) },
                onMisVentas        = { navController.navigate(Routes.AGRICULTOR_VENTAS) },
                onAsistenteIA      = { },
                onInfoPersonal     = { navController.navigate(Routes.INFO_PERSONAL_AG) },
                onConfiguracion    = { navController.navigate(Routes.CONFIGURACION_AG) },
                onAcercaDe         = { navController.navigate(Routes.ACERCA_DE) }
            )
        }

        composable(Routes.PUBLICAR_PRODUCTO) {
            PublicarProductoScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.AGRICULTOR_PEDIDOS) {
            AgricultorPedidosScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.AGRICULTOR_PRODUCTOS) {
            MisProductosScreen(
                onBack            = { navController.popBackStack() },
                onAgregarProducto = { navController.navigate(Routes.PUBLICAR_PRODUCTO) }
            )
        }

        composable(Routes.AGRICULTOR_VENTAS) {
            MisVentasScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.INFO_PERSONAL_AG) {
            InfoPersonalScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.CONFIGURACION_AG) {
            ConfiguracionAgricultorScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.ACERCA_DE) {
            AcercaDeScreen(onBack = { navController.popBackStack() })
        }

        // ── Vista Administrador ───────────────────────────────────────────────
        composable(Routes.HOME_ADMIN) {
            AdminHomeScreen(
                onUsuarios     = { navController.navigate(Routes.ADMIN_USUARIOS) },
                onPedidos      = { navController.navigate(Routes.ADMIN_PEDIDOS) },
                onProductos    = { navController.navigate(Routes.ADMIN_PRODUCTOS) },
                onEstadisticas = { navController.navigate(Routes.ADMIN_ESTADISTICAS) },
                onSoporte      = { navController.navigate(Routes.ADMIN_SOPORTE) },
                onLogout       = {
                    auth.signOut()
                    navController.navigate(Routes.WELCOME) {
                        popUpTo(Routes.HOME_ADMIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.ADMIN_USUARIOS) {
            AdminUsuariosScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.ADMIN_PEDIDOS) {
            AdminPedidosScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.ADMIN_PRODUCTOS) {
            AdminProductosScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.ADMIN_ESTADISTICAS) {
            AdminEstadisticasScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.ADMIN_SOPORTE) {
            AdminSoporteScreen(onBack = { navController.popBackStack() })
        }
    }
}