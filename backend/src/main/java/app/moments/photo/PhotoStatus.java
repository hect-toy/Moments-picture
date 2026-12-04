package app.moments.photo;

/**
 * processing: recién subida, falta generar las versiones para pantalla.
 * pending: lista, esperando aprobación (eventos con moderación previa).
 * approved: visible en galería y pantallas. hidden: ocultada por el organizador. failed: no se pudo procesar.
 */
public enum PhotoStatus { processing, pending, approved, hidden, failed }
