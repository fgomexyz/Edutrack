package com.edutrack.data.datasource

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.QuerySnapshot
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
