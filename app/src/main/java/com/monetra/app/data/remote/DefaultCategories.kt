package com.monetra.app.data.remote

import com.monetra.app.data.entity.CategoryEntity

/** Categories created for every new account (document ids are stable slugs so references never break). */
object DefaultCategories {
    val all = listOf(
        CategoryEntity("gaji", "Gaji", "ic_work", "#22C58B", "INCOME"),
        CategoryEntity("bonus", "Bonus", "ic_star", "#6750F5", "INCOME"),
        CategoryEntity("investasi", "Investasi", "ic_chart", "#A78BFA", "INCOME"),
        CategoryEntity("makan", "Makan & Minum", "ic_food", "#FFB547", "EXPENSE"),
        CategoryEntity("belanja", "Belanja", "ic_cart", "#FF647C", "EXPENSE"),
        CategoryEntity("transportasi", "Transportasi", "ic_car", "#5B8DEF", "EXPENSE"),
        CategoryEntity("hiburan", "Hiburan", "ic_play", "#A78BFA", "EXPENSE"),
        CategoryEntity("utilitas", "Utilitas", "ic_bolt", "#F59E0B", "EXPENSE"),
        CategoryEntity("internet", "Internet", "ic_wifi", "#22C58B", "EXPENSE"),
        CategoryEntity("kesehatan", "Kesehatan", "ic_health", "#FF647C", "EXPENSE"),
        CategoryEntity("pendidikan", "Pendidikan", "ic_school", "#6750F5", "EXPENSE"),
        CategoryEntity("ewallet", "E-Wallet", "ic_wallet", "#FFB547", "EXPENSE"),
        CategoryEntity("lainnya", "Lainnya", "ic_more", "#9297A5", "EXPENSE")
    )

    /** Bills store a category *name*; this resolves it to a category document id for the generated BILL transaction. */
    fun idForName(name: String): String = all.firstOrNull { it.name == name }?.id ?: "lainnya"
}
