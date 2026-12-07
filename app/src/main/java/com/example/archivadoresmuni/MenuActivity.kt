package com.example.archivadoresmuni

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MenuActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu)

        findViewById<Button>(R.id.btnAnadir).setOnClickListener {
            startActivity(Intent(this, AnadirActivity::class.java))
        }
        findViewById<Button>(R.id.btnEditar).setOnClickListener {
            val intento = Intent(this, ListaActivity::class.java)
            intento.putExtra("modo", "editar")
            startActivity(intento)
        }
        findViewById<Button>(R.id.btnVer).setOnClickListener {
            val intento = Intent(this, ListaActivity::class.java)
            intento.putExtra("modo", "ver")
            startActivity(intento)
        }
        findViewById<Button>(R.id.btnOtrosAnios).setOnClickListener {
            Toast.makeText(this, "Ver data de otros años", Toast.LENGTH_SHORT).show()
        }
    }
}