package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_patches")
data class PatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val motto: String,
    val primaryColor: String,
    val secondaryColor: String,
    val accentColor: String,
    val backgroundColor: String,
    val textColor: String,
    val fontName: String,
    val iconType: String,
    val iconColor: String,
    val iconScale: Float,
    val iconRotation: Float,
    val iconXOffset: Float,
    val iconYOffset: Float,
    val starCount: Int,
    val starSeed: Int,
    val orbitCount: Int,
    val orbitRotation: Float,
    val orbitWidth: Float,
    val orbitHeight: Float,
    val borderStyle: String,
    val gridOverlay: Boolean,
    val embroidery: Boolean,
    val customIconBase64: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
