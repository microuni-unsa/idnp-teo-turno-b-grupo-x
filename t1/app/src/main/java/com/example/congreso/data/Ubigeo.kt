package com.example.congreso.data

import android.content.Context
import org.json.JSONObject

data class Departamento(
    val nombre: String,
    val ubigeo: String,
    val provincias: List<Provincia>,
)

data class Provincia(
    val nombre: String,
    val distritos: List<String>,
)

object Ubigeo {
    fun cargar(context: Context): List<Departamento> {
        val texto = context.assets.open("ubigeo.json").bufferedReader().use { it.readText() }
        val raiz = JSONObject(texto).getJSONArray("departamentos")
        return List(raiz.length()) { i ->
            val dep = raiz.getJSONObject(i)
            val provs = dep.getJSONArray("provincias")
            Departamento(
                nombre = dep.getString("nombre"),
                ubigeo = dep.getString("ubigeo"),
                provincias = List(provs.length()) { j ->
                    val prov = provs.getJSONObject(j)
                    val dists = prov.getJSONArray("distritos")
                    Provincia(
                        nombre = prov.getString("nombre"),
                        distritos = List(dists.length(), dists::getString),
                    )
                },
            )
        }
    }
}
