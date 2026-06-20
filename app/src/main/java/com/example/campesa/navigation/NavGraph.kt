package com.example.campesa.navigation

object Routes {
    // ── Auth ──────────────────────────────────────────────────────────────────
    const val WELCOME  = "welcome"
    const val LOGIN    = "login"
    const val REGISTER = "register"

    // ── Cliente ───────────────────────────────────────────────────────────────
    const val HOME_CLIENT    = "home_client"
    const val PRODUCTO_DETALLE = "producto_detalle/{productoId}"
    const val SEGUIMIENTO    = "seguimiento"
    const val INFO_PERSONAL  = "info_personal"
    const val DIRECCIONES    = "direcciones"
    const val FAVORITOS      = "favoritos"
    const val MIS_PEDIDOS    = "mis_pedidos"
    const val NOTIFICACIONES = "notificaciones"

    // ── Agricultor ────────────────────────────────────────────────────────────
    const val HOME_FARMER          = "home_farmer"
    const val PUBLICAR_PRODUCTO    = "publicar_producto"
    const val AGRICULTOR_PEDIDOS   = "agricultor_pedidos"
    const val AGRICULTOR_PRODUCTOS = "agricultor_productos"
    const val AGRICULTOR_VENTAS    = "agricultor_ventas"
    const val INFO_PERSONAL_AG     = "info_personal_agricultor"   // ✅ ruta propia del agricultor
    const val CONFIGURACION_AG     = "configuracion_agricultor"
    const val ACERCA_DE            = "acerca_de"

    // ── Admin ─────────────────────────────────────────────────────────────────
    const val HOME_ADMIN         = "home_admin"
    const val ADMIN_USUARIOS     = "admin_usuarios"
    const val ADMIN_PEDIDOS      = "admin_pedidos"
    const val ADMIN_PRODUCTOS    = "admin_productos"
    const val ADMIN_ESTADISTICAS = "admin_estadisticas"
    const val ADMIN_SOPORTE      = "admin_soporte"

    // ── Helpers ───────────────────────────────────────────────────────────────
    fun productoDetalle(id: String) = "producto_detalle/$id"
}