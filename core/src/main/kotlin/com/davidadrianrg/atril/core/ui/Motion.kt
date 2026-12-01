package com.davidadrianrg.atril.core.ui

/**
 * Tokens de movimiento compartidos (Android/escritorio): una sola fuente de
 * verdad para duraciones y curvas, como el mockup aprobado.
 */
object Motion {
    /** Transiciones estándar entre pantallas y overlays. */
    const val NORMAL_MS = 220

    /** Entradas escalonadas de listas (menú overlay, paneles de detalle). */
    const val STAGGER_MS = 28

    /** Escala al presionar/hover en tarjetas y filas. */
    const val PRESS_SCALE = 0.96f
}
