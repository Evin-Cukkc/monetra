package com.monetra.app.data.entity

/** users/{uid}/categories/{id}. [type] is "INCOME" or "EXPENSE"; [icon] is a drawable name; [color] a hex string. */
data class CategoryEntity(val id: String, val name: String, val icon: String, val color: String, val type: String)
