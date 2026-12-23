package com.parseus.codecinfo.utils

import androidx.collection.IntObjectMap
import androidx.collection.MutableIntObjectMap
import androidx.collection.MutableObjectList
import androidx.collection.ObjectList
import androidx.collection.mutableObjectListOf
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

class ObjectListSerializer<T>(elementSerializer: KSerializer<T>) : KSerializer<ObjectList<T>> {
    private val delegate = ListSerializer(elementSerializer)
    override val descriptor: SerialDescriptor = delegate.descriptor

    override fun serialize(encoder: Encoder, value: ObjectList<T>) {
        encoder.encodeSerializableValue(delegate, value.asList())
    }

    override fun deserialize(decoder: Decoder): ObjectList<T> {
        return decoder.decodeSerializableValue(delegate).toObjectList()
    }
}

fun <T> Iterable<T>.toObjectList(): ObjectList<T> {
    if (this is ObjectList<*>) {
        @Suppress("UNCHECKED_CAST")
        return this as ObjectList<T>
    }

    val result =
        if (this is Collection<T>) {
            MutableObjectList<T>(size).apply {
                if (this@toObjectList is List<T>) {
                    addAll(this@toObjectList)
                } else {
                    this@toObjectList.forEach { add(it) }
                }
            }
        } else {
            mutableObjectListOf<T>().apply {
                forEach { add(it) }
            }
        }
    return result
}

fun <T> Array<out T>.toObjectList(): ObjectList<T> {
    val result = mutableObjectListOf<T>()
    @Suppress("UNCHECKED_CAST") result.addAll(this as Array<T>)
    return result
}

inline fun <T> ObjectList<T>.fastAny(predicate: (T) -> Boolean): Boolean {
    for (i in 0 until size) {
        if (predicate(this[i])) return true
    }
    return false
}

inline fun <T> ObjectList<T>.fastFilter(predicate: (T) -> Boolean): MutableObjectList<T> {
    val result = mutableObjectListOf<T>()
    for (i in 0 until size) {
        val item = this[i]
        if (predicate(item)) result.add(item)
    }
    return result
}

inline fun <T, K> ObjectList<T>.fastGroupBy(keySelector: (T) -> K): Map<K, MutableObjectList<T>> {
    val result = mutableMapOf<K, MutableObjectList<T>>()
    for (i in 0 until size) {
        val item = this[i]
        val key = keySelector(item)
        val list = result.getOrPut(key) { mutableObjectListOf() }
        list.add(item)
    }
    return result
}

inline fun <T, R> ObjectList<T>.fastMap(transform: (T) -> R): MutableObjectList<R> {
    val result = mutableObjectListOf<R>()
    for (i in 0 until size) {
        result.add(transform(this[i]))
    }
    return result
}

inline fun <T : Enum<T>> buildIntEnumNameMap(
    entries: List<T>,
    valueSelector: (T) -> Int,
): IntObjectMap<String> =
    MutableIntObjectMap<String>(entries.size).apply {
        for (i in entries.indices) {
            val entry = entries[i]
            val key = valueSelector(entry)
            if (key !in this) {
                put(key, entry.name)
            }
        }
    }
