package com.example.archivadoresmuni

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class AnadirActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_anadir)

        val anio = intent.getIntExtra("anio", Repositorio.anioActual())
        val indice = intent.getIntExtra("indice", -1)
        val editando = indice >= 0

        val campos = listOf<EditText>(
            findViewById(R.id.etId),
            findViewById(R.id.etNombre),
            findViewById(R.id.etCodBoleta),
            findViewById(R.id.etIp),
            findViewById(R.id.etSerenazgo),
            findViewById(R.id.etAmbiente),
            findViewById(R.id.etBarridos),
            findViewById(R.id.etParques)
        )
        val btnAgregar = findViewById<Button>(R.id.btnAgregar)
        val btnEliminar = findViewById<Button>(R.id.btnEliminar)

        if (editando) {
            findViewById<TextView>(R.id.tvTitulo).text = "Editar data"
            btnAgregar.text = "Guardar cambios"
            btnEliminar.visibility = View.VISIBLE

            val registro = Repositorio.leer(this, anio).getOrNull(indice)
            if (registro == null) {
                finish()
                return
            }
            campos.forEachIndexed { i, campo -> campo.setText(registro[i]) }
        }

        btnAgregar.setOnClickListener {
            val fila = campos.map {
                it.text.toString().trim().replace("\t", " ").replace("\n", " ")
            }

            if (fila[0].isEmpty() || fila[1].isEmpty()) {
                Toast.makeText(this, "Completa al menos ID y NOMBRE", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            try {
                if (editando) {
                    Repositorio.actualizar(this, anio, indice, fila)
                    Toast.makeText(this, "Cambios guardados", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Repositorio.agregar(this, anio, fila)
                    Toast.makeText(this, "Añadido. Excel actualizado en Descargas", Toast.LENGTH_LONG).show()
                    campos.forEach { it.text.clear() }
                }
            } catch (e: Exception) {
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        btnEliminar.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Eliminar registro")
                .setMessage("¿Desea eliminar este registro? Esta acción no se puede deshacer.")
                .setPositiveButton("Eliminar") { _, _ ->
                    try {
                        Repositorio.eliminar(this, anio, indice)
                        Toast.makeText(this, "Registro eliminado", Toast.LENGTH_SHORT).show()
                        finish()
                    } catch (e: Exception) {
                        Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }
}