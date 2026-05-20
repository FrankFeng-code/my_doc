package com.example.mediathememanager.data

import android.net.Uri
import androidx.room.TypeConverter
import com.example.mediathememanager.data.model.NodeType

class Converters {
    @TypeConverter
    fun fromNodeType(value: NodeType): String = value.name

    @TypeConverter
    fun toNodeType(value: String): NodeType = NodeType.valueOf(value)

    @TypeConverter
    fun fromUri(uri: Uri): String = uri.toString()

    @TypeConverter
    fun toUri(uri: String): Uri = Uri.parse(uri)
}
