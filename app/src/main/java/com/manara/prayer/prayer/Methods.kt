package com.manara.prayer.prayer

import com.manara.prayer.R

data class MethodInfo(val key: String, val nameRes: Int, val descRes: Int)

object Methods {
    val all: List<MethodInfo> = listOf(
        MethodInfo("egyptian", R.string.method_egyptian, R.string.method_egyptian_desc),
        MethodInfo("umm_al_qura", R.string.method_umm_al_qura, R.string.method_umm_al_qura_desc),
        MethodInfo("mwl", R.string.method_mwl, R.string.method_mwl_desc),
        MethodInfo("isna", R.string.method_isna, R.string.method_isna_desc),
        MethodInfo("karachi", R.string.method_karachi, R.string.method_karachi_desc),
        MethodInfo("diyanet", R.string.method_diyanet, R.string.method_diyanet_desc),
        MethodInfo("morocco", R.string.method_morocco, R.string.method_morocco_desc)
    )

    fun byKey(key: String): MethodInfo = all.firstOrNull { it.key == key } ?: all[0]
}
