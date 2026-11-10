package com.grocerypal.domain.model

data class Category(
    val id: String,
    val name: String,
    val iconName: String = "category",
    val isSystemDefault: Boolean = false
)
