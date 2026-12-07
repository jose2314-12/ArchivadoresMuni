package com.example.archivadoresmuni

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class ListaActivity : AppCompatActivity() {

    private var anio = 0
    private var modoEditar = false
    private var registros: List<List<String>> = emptyList()
    private lateinit var lista: ListView
    private lateinit var tvSubtitulo: TextView
    private lateinit var tvVacio: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lista)

        anio = intent.getIntExtra("anio", Repositorio.anioActual())
        modoEditar = intent.getStringExtra("modo") == "editar"

        lista = findViewById(R.id.lvRegistros)
        tvSubtitulo = findViewById(R.id.tvSubtitulo)
        tvVacio = findViewById(R.id.tvVacio)

        findViewById<TextView>(R.id.tvTituloLista).text =
            if (modoEditar) "Editar o eliminar" else "Ver data"

        lista.setOnItemClickListener { _, _, posicion, _ ->
            if (modoEditar) {
                val intento = Intent(this, AnadirActivity::class.java)
                intento.putExtra("anio", anio)
                intento.putExtra("indice", posicion)
                startActivity(intento)
            } else {
                mostrarDetalle(registros[posicion])
            }
        }
    }

    // Se vuelve a cargar al regresar de editar o eliminar
    override fun onResume() {
        super.onResume()
        cargar()
    }

    private fun cargar() {
        registros = Repositorio.leer(this, anio)
        lista.adapter = RegistroAdapter(registros)

        val cantidad = registros.size
        val texto = if (cantidad == 1) "1 registro" else "$cantidad registros"
        tvSubtitulo.text = if (modoEditar) {
            "Año $anio · $texto · Toque uno para editarlo"
        } else {
            "Año $anio · $texto"
        }
        tvVacio.visibility = if (cantidad == 0) View.VISIBLE else View.GONE
    }

    private fun soles(valor: Double) = "S/ " + String.format(Locale.US, "%.2f", valor)

    private fun monto(texto: String) = soles(texto.toDoubleOrNull() ?: 0.0)

    private fun mostrarDetalle(f: List<String>) {
        val detalle = "ID: ${f[0]}\n" +
                "Nombre: ${f[1]}\n" +
                "Cód. boleta: ${f[2]}\n\n" +
                "IP: ${monto(f[3])}\n" +
                "Serenazgo: ${monto(f[4])}\n" +
                "Ambiente: ${monto(f[5])}\n" +
                "Barridos: ${monto(f[6])}\n" +
                "Parques: ${monto(f[7])}\n\n" +
                "Total: ${soles(Repositorio.total(f))}"

        AlertDialog.Builder(this)
            .setTitle("Detalle del registro")
            .setMessage(detalle)
            .setPositiveButton("Cerrar", null)
            .show()
    }

    private inner class RegistroAdapter(private val datos: List<List<String>>) : BaseAdapter() {
        override fun getCount() = datos.size
        override fun getItem(position: Int) = datos[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val vista = convertView ?: LayoutInflater.from(this@ListaActivity)
                .inflate(R.layout.item_registro, parent, false)
            val f = datos[position]
            vista.findViewById<TextView>(R.id.tvNombre).text = f[1]
            vista.findViewById<TextView>(R.id.tvDetalle).text = "ID ${f[0]}  ·  Boleta ${f[2]}"
            vista.findViewById<TextView>(R.id.tvTotal).text = soles(Repositorio.total(f))
            return vista
        }
    }
}