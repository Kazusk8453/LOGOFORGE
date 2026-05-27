package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BrainstormSuggestion(
    val name: String,
    val tagline: String,
    val primaryColor: String,
    val secondaryColor: String,
    val accentColor: String,
    val backgroundColor: String,
    val textColor: String,
    val iconType: String,
    val explanation: String? = null
)
