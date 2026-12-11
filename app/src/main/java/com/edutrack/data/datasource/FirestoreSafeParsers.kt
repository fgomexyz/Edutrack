package com.edutrack.data.datasource

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.util.Date

internal fun DocumentSnapshot.getStringCompat(vararg keys: String): String? {
    for (key in keys) {
        val raw = get(key) ?: continue
        val str = raw.toString().trim()
        if (str.isNotEmpty()) return str
    }
    return null
}

internal fun DocumentSnapshot.getLongCompat(vararg keys: String): Long? {
    for (key in keys) {
        val raw = get(key) ?: continue
        when (raw) {
            is Number -> return raw.toLong()
            is Timestamp -> return raw.toDate().time
            is Date -> return raw.time
            is String -> {
                raw.trim().toLongOrNull()?.let { return it }
                runCatching { Instant.parse(raw.trim()).toEpochMilli() }.getOrNull()?.let { return it }
            }
        }
    }
    return null
}

internal fun DocumentSnapshot.getIntCompat(vararg keys: String): Int? {
    for (key in keys) {
        val raw = get(key) ?: continue
        when (raw) {
            is Number -> return raw.toInt()
            is String -> raw.trim().toIntOrNull()?.let { return it }
        }
    }
    return null
}

internal fun DocumentSnapshot.getDoubleCompat(vararg keys: String): Double? {
    for (key in keys) {
        val raw = get(key) ?: continue
        when (raw) {
            is Number -> return raw.toDouble()
            is String -> raw.trim().toDoubleOrNull()?.let { return it }
        }
    }
    return null
}

internal fun DocumentSnapshot.getBooleanCompat(vararg keys: String): Boolean? {
    for (key in keys) {
        val raw = get(key) ?: continue
        when (raw) {
            is Boolean -> return raw
            is Number -> return raw.toInt() != 0
            is String -> when (raw.trim().lowercase()) {
                "true", "1", "yes", "si", "sí" -> return true
                "false", "0", "no" -> return false
            }
        }
    }
    return null
}

internal inline fun <T> QuerySnapshot.mapDocumentsSafely(
    tag: String,
    mapper: (DocumentSnapshot) -> T?
): List<T> {
    return documents.mapNotNull { doc ->
        try {
            mapper(doc)
        } catch (e: Exception) {
            Log.e(tag, "Error deserializing document ${doc.id}", e)
            null
        }
    }
}

/**
 * Resuelve la referencia de un documento sin aceptar IDs vacíos.
 * `document(id.orEmpty())` apuntaba a una ruta inválida cuando el DTO no tenía ID.
 */
internal fun CollectionReference.requireDocument(id: String?): DocumentReference {
    val resolved = id?.trim()?.takeIf { it.isNotEmpty() }
        ?: throw IllegalArgumentException("El identificador del documento no puede estar vacío.")
    return document(resolved)
}

/**
 * Ejecuta escrituras múltiples en lotes atómicos. Firestore admite como máximo
 * 500 operaciones por batch, así que se fragmenta automáticamente.
 */
internal suspend fun <T> CollectionReference.writeInBatches(
    items: List<T>,
    operation: WriteBatch.(T) -> Unit
) {
    if (items.isEmpty()) return
    items.chunked(500).forEach { chunk ->
        val batch = firestore.batch()
        chunk.forEach { batch.operation(it) }
        batch.commit().await()
    }
}

/**
 * Ejecuta una consulta priorizando el servidor para evitar lecturas con caché local obsoleta
 * entre dispositivos. Si el cliente no tiene conexión (`UNAVAILABLE`), usa la caché local solo
 * cuando ya contiene documentos; de lo contrario informa el fallo de conectividad.
 */
internal suspend fun Query.getServerFirst(
    fallbackErrorMessage: String = "No se pudo conectar con el servidor de Firestore."
): QuerySnapshot {
    return try {
        get(Source.SERVER).await()
    } catch (serverError: FirebaseFirestoreException) {
        if (serverError.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
            val cached = runCatching { get(Source.CACHE).await() }.getOrNull()
            if (cached != null && !cached.isEmpty) {
                cached
            } else {
                throw IllegalStateException(fallbackErrorMessage, serverError)
            }
        } else {
            throw serverError
        }
    }
}
