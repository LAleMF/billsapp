package com.appcrud

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.Editable
import android.text.InputFilter
import android.text.Spanned
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.TranslateAnimation
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import billsapppojos.DistribucionGasto
import billsapppojos.Gasto
import billsapppojos.Participante
import com.appcrud.adapters.ParticipantesRecyclerAdapter
import com.appcrud.apoyo.DecimalDigitsInputFilter
import com.appcrud.apoyo.ParticipanteConImporte
import com.appcrud.comunicacion.ClienteSocket
import com.appcrud.comunicacion.Peticion
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class CrearGastoActivity : AppCompatActivity() {

    // Declaración de variables de interfaz
    private lateinit var editDescripcion: TextInputEditText
    private lateinit var editImporte: TextInputEditText
    private lateinit var editFecha: TextInputEditText
    private lateinit var btnCrearGasto: Button
    private var participantes: MutableList<Participante> = mutableListOf()
    val listaParticipantesListView: MutableList<ParticipanteConImporte> = mutableListOf()
    private var participanteSeleccionado: Participante? = null

    // Variable para modo oscuro
    private var modoOscuro = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        //enableEdgeToEdge()
        setContentView(R.layout.activity_crear_gasto)

        // Obtener preferencia de modo oscuro
        val prefs = getSharedPreferences("datos", Context.MODE_PRIVATE)
        modoOscuro = prefs.getBoolean("modoOscuro", false)

        // Obtener el ID del grupo pasado por intent
        val grupoId = intent.extras?.getInt("grupoId")

        // Validación del ID del grupo
        if (grupoId == null) {
            showError("Error: grupoId es nulo")
            finish()
            return
        }

        // Asignación de vistas
        btnCrearGasto = findViewById(R.id.btnCrearGasto)
        val spinnerUsers = findViewById<Spinner>(R.id.spinnerUsers)
        val botonVolver = findViewById<ImageButton>(R.id.botonVolver)
        editDescripcion = findViewById(R.id.editDescripcion)
        editImporte = findViewById(R.id.editImporte)
        editFecha = findViewById(R.id.editFecha)

        // Asignación de layouts para mostrar errores
        val descripcionLayout = findViewById<TextInputLayout>(R.id.inputLayoutDescripcion)
        val importeLayout = findViewById<TextInputLayout>(R.id.inputLayoutImporte)
        val fechaLayout = findViewById<TextInputLayout>(R.id.inputLayoutFecha)
        val pagadorLayout = findViewById<TextInputLayout>(R.id.inputLayoutPagador)
        val recyclerViewParticipantes = findViewById<RecyclerView>(R.id.recyclerViewParticipantes)
        recyclerViewParticipantes.layoutManager = LinearLayoutManager(this)

        // Desactivar edición directa del campo de fecha
        editFecha.isFocusable = false
        editFecha.isClickable = true

        // Lista para el Spinner (pagador)
        val listaParticipantesSpinner: MutableList<String> = mutableListOf("participante") // HINT como primer elemento

        // Adaptador personalizado para Spinner
        val adapterSpinner = object : ArrayAdapter<String>(this, R.layout.spinner_item, listaParticipantesSpinner) {

            // Deshabilitar selección del primer ítem (hint)
            override fun isEnabled(position: Int): Boolean {
                return position != 0 // Primer ítem como hint (desactivado)
            }

            // Personalizar vista de Spinner
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                return createCustomView(position, convertView, parent, isDropdown = false)
            }

            // Personalizar vista desplegable
            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                return createCustomView(position, convertView, parent, isDropdown = true)
            }

            // Crea la vista personalizada con íconos y colores
            private fun createCustomView(position: Int, convertView: View?, parent: ViewGroup, isDropdown: Boolean): View {
                val inflater = LayoutInflater.from(context)
                val view = convertView ?: inflater.inflate(R.layout.spinner_item, parent, false)

                val textView = view.findViewById<TextView>(R.id.text)
                val iconView = view.findViewById<ImageView>(R.id.icon)

                textView.text = listaParticipantesSpinner[position]

                // Colores y visibilidad según modo oscuro y si es hint
                if (modoOscuro){
                    if (position == 0) {
                        textView.setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
                        iconView.visibility = View.VISIBLE // Muestra ícono como hint
                    } else {
                        textView.setTextColor(ContextCompat.getColor(context, R.color.white))
                        iconView.visibility = View.GONE
                    }
                }else{
                    if (position == 0) {
                        textView.setTextColor(ContextCompat.getColor(context, R.color.light_gray))
                        iconView.visibility = View.VISIBLE // Muestra ícono como hint
                    } else {
                        textView.setTextColor(ContextCompat.getColor(context, android.R.color.black))
                        iconView.visibility = View.GONE
                    }
                }


                return view
            }
        }

        // Configuración final del Spinner
        adapterSpinner.setDropDownViewResource(R.layout.spinner_item)
        spinnerUsers.adapter = adapterSpinner
        val adapterRecyclerView = ParticipantesRecyclerAdapter(listaParticipantesListView){
            actualizarBotonCrearGasto()
        }
        recyclerViewParticipantes.adapter = adapterRecyclerView
        editDescripcion.filters = arrayOf(InputFilter.LengthFilter(51))
        editDescripcion.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                actualizarBotonCrearGasto()
            }
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {
                val descripcion = s.toString()
                descripcionLayout.error = when {
                    descripcion.isBlank() -> "La descripción del gasto no puede estar vacía"
                    !descripcion.firstOrNull()?.isLetter().orFalse() -> "Debe comenzar con una letra"
                    descripcion.length < 2 -> "Mínimo 2 caracteres"
                    descripcion.length > 51 -> "Máximo 50 caracteres"
                    else -> null
                }
                descripcionLayout.isErrorEnabled = descripcionLayout.error != null
            }
        })

        // Filtro para importe: 6 enteros, 2 decimales
        editImporte.filters = arrayOf(DecimalDigitsInputFilter(6, 2)) // Máx. 6 enteros, 2 decimales

        // Validación en tiempo real del campo de importe
        editImporte.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                actualizarBotonCrearGasto()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val texto = s.toString()
                val valor = texto.toDoubleOrNull()

                importeLayout.error = when {
                    texto.isBlank() -> "El importe no puede estar vacío"
                    valor == null -> "El importe debe ser un número válido"
                    valor <= 0.0 -> "El importe debe ser mayor a 0"
                    valor > 9999.99 -> "El importe no puede superar 9999.99"
                    else -> null
                }
                importeLayout.isErrorEnabled = importeLayout.error != null
            }
        })
        val peticion = Peticion(Peticion.TipoOperacion.BUSCAR_PARTICIPANTE_POR_GRUPO, grupoId)
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val respuesta = ClienteSocket(ServerConfig.HOST, ServerConfig.PORT).enviarPeticion(peticion)
                withContext(Dispatchers.Main) {
                    if (respuesta.isExito) {
                        participantes = respuesta.listaParticipantes
                        listaParticipantesSpinner.clear()
                        listaParticipantesSpinner.add("participante")
                        listaParticipantesSpinner.addAll(participantes.map { it.alias })
                        adapterSpinner.notifyDataSetChanged()

                        listaParticipantesListView.clear()
                        listaParticipantesListView.addAll(participantes.map { ParticipanteConImporte(it.alias) })
                        adapterRecyclerView.notifyDataSetChanged()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showError("Error en la conexión: ${e.message}")
                }
            }
        }

        //Mostramos un calendario para elegir la fecha
        editFecha.setOnClickListener { mostrarDatePicker(editFecha) }

        //Actualizamos el estado del boton crearGasto tras cambiar editFecha
        editFecha.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                actualizarBotonCrearGasto()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        //Lógica al seleccionar un elemento del spinner
        spinnerUsers.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position > 0) {
                    participanteSeleccionado = participantes[position - 1] // Restamos 1 por el hint
                } else {
                    participanteSeleccionado = null
                }
                actualizarBotonCrearGasto()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        //Creamos un gasto y sus distribuciones
        btnCrearGasto.setOnClickListener {
            val descripcion = editDescripcion.text.toString().trim()
            val importeStr = editImporte.text.toString().trim()
            val fechaStr = editFecha.text.toString().trim()
            var hayError = false
            if (descripcionLayout.error != null || descripcion.isBlank()) {
                vibratePhone()
                shakeView(descripcionLayout)
                hayError = true
            }

            //Validación del campo importe para comprobar que no tiene errores y no esta vacío
            if (importeLayout.error != null || importeStr.isBlank()) {
                vibratePhone()
                shakeView(importeLayout)
                hayError = true
            }

            //Validar que la fecha haya sido seleccionada
            if (fechaStr.isBlank()) {
                vibratePhone()
                shakeView(fechaLayout)
                hayError = true
            }

            //Validar que se haya escogido un pagador
            if (participanteSeleccionado == null) {
                vibratePhone()
                shakeView(pagadorLayout)
                hayError = true
            }

            //Si sucediera algo de lo anterior no creamos el gasto
            if (hayError) return@setOnClickListener

            //Formateamos la fecha
            val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val fechaDate = try {
                formato.parse(fechaStr)
            } catch (e: Exception) {
                null
            }

            //Creamos el gasto con los datos recogidos y creamos petición de crear gasto
            val gasto = Gasto(fechaDate, descripcion, importeStr.toDouble(), participanteSeleccionado!!, 0)
            val peticionGasto = Peticion(Peticion.TipoOperacion.CREATE_GASTO, gasto)

            //Lógica de envío y manejo de peticiones al servidor
            lifecycleScope.launch(Dispatchers.IO) {
                val participantesConImporte = obtenerParticipantesConImporte()
                if (participantesConImporte.isEmpty()) {
                    val colorFondo = Color.parseColor("#F44336")
                    withContext(Dispatchers.Main) {
                        val snackbar = Snackbar.make(findViewById(R.id.layoutCrearGasto), "Selecciona al menos un participante con importe", Snackbar.LENGTH_SHORT)
                        snackbar.setBackgroundTint(colorFondo)
                        snackbar.setTextColor(Color.WHITE)
                        snackbar.setAction("Cerrar") {
                            snackbar.dismiss() //
                        }
                        snackbar.show()
                        shakeView(recyclerViewParticipantes)
                        vibratePhone()
                    }
                    return@launch
                }

                //Se comprueba que los importes sumados sean igual al importe total y si no, se muestra mensaje y no se crea el gasto
                val importeCalculado = participantesConImporte.sumOf { it.second }
                when {
                    importeCalculado < gasto.importeTotal -> {
                        withContext(Dispatchers.Main) {
                            shakeView(importeLayout)
                            vibratePhone()
                            showError("Falta ${gasto.importeTotal - importeCalculado} € por repartir")
                        }
                        return@launch
                    }

                    importeCalculado > gasto.importeTotal -> {
                        withContext(Dispatchers.Main) {
                            shakeView(importeLayout)
                            vibratePhone()
                            showError("Te has excedido en ${importeCalculado - gasto.importeTotal} €")
                        }
                        return@launch
                    }
                }

                //Llegados a este punto enviamos la petición de crear gasto al servidor
                val respuestaGasto = ClienteSocket(ServerConfig.HOST, ServerConfig.PORT).enviarPeticion(peticionGasto)

                //Si da error la creacíon del gasto no se hace más nada
                if (!respuestaGasto.isExito) return@launch
                var exitoInsDist = true
                participantesConImporte.forEachIndexed { index, (participante, importe) ->
                    val distribucionGasto = DistribucionGasto(importe, participante, respuestaGasto.gasto, index + 1)
                    val peticionCrearDist = Peticion(Peticion.TipoOperacion.CREATE_DISTRIBUCION, distribucionGasto)
                    val respuestaCrearDist = ClienteSocket(ServerConfig.HOST, ServerConfig.PORT).enviarPeticion(peticionCrearDist)

                    if (!respuestaCrearDist.isExito) {
                        exitoInsDist = false
                        return@forEachIndexed
                    }
                }

                //Mostramos mensaje de respuesta del servidor
                if (exitoInsDist) {
                    val colorFondo = Color.parseColor("#4FC3F7")
                    withContext(Dispatchers.Main) {
                        // Creamos y mostramos el Snackbar
                        val snackbar = Snackbar.make(findViewById(R.id.layoutCrearGasto), respuestaGasto.mensaje, Snackbar.LENGTH_SHORT)
                        snackbar.setBackgroundTint(colorFondo)
                        snackbar.setTextColor(Color.WHITE)
                        snackbar.setAction("Cerrar") {
                            snackbar.dismiss() //
                        }
                        snackbar.show()
                        delay(1500)

                        val intent = Intent(this@CrearGastoActivity, GastosActivity::class.java)
                        intent.putExtra("grupoId", grupoId)
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        startActivity(intent)
                        finish()
                    }
                }
            }
        }

        //Regresamos a la pantalla de gastos
        botonVolver.setOnClickListener {
            val intent = Intent(this, GastosActivity::class.java)
            intent.putExtra("grupoId", grupoId)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
            finish()
        }
    }

    //Método para mostrar mensaje de error
    private fun showError(message: String) {
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
    }

    //Método para mostrar Calendario
    private fun mostrarDatePicker(editText: EditText) {
        val calendario = Calendar.getInstance()
        val datePicker = DatePickerDialog(this, { _, year, month, dayOfMonth ->
            val fechaSeleccionada = Calendar.getInstance().apply {
                set(year, month, dayOfMonth)
            }

            val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            val fechaSeleccionadaStr = formato.format(fechaSeleccionada.time)
            editText.setText(fechaSeleccionadaStr)

            // Compara contra la fecha de creación del grupo
            val fechaGrupoStr = getSharedPreferences("datos", Context.MODE_PRIVATE).getString("fechaGrupo", null)
            fechaGrupoStr?.let {
                try {
                    val fechaGrupoDate = formato.parse(it)
                    if (fechaGrupoDate != null && fechaSeleccionada.time.before(fechaGrupoDate)) {
                        Toast.makeText(
                            this,
                            "⚠️ Esta fecha es anterior a la creación del grupo ($it)",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } catch (_: Exception) {}
            }
        }, calendario.get(Calendar.YEAR), calendario.get(Calendar.MONTH), calendario.get(Calendar.DAY_OF_MONTH))

        // ✅ CAMBIAR COLOR DE FONDO DEL DATEPICKER
        datePicker.setOnShowListener {
            // Aplica color personalizado (ejemplo: azul claro)
            var colorFondo:Int
            if (modoOscuro){
                colorFondo = ContextCompat.getColor(this, R.color.custom_dark_background)
            }else{
                colorFondo = ContextCompat.getColor(this, R.color.white)
            }
            datePicker.window?.setBackgroundDrawable(ColorDrawable(colorFondo))
        }

        datePicker.show()
    }
    private fun obtenerParticipantesConImporte(): List<Pair<Participante, Double>> {
        return listaParticipantesListView.mapNotNull { item ->
            val participante = participantes.find { it.alias == item.nombre }
            val importe = item.importe.toDoubleOrNull()
            if (item.isChecked && importe != null && importe > 0 && participante != null) {
                Pair(participante, importe)
            } else null
        }
    }

    // Vibra el dispositivo
    private fun vibratePhone() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(150)
        }
    }

    // Anima una vista con efecto de "sacudida"
    private fun shakeView(view: View) {
        val anim = TranslateAnimation(0f, 10f, 0f, 0f).apply {
            duration = 100
            repeatMode = Animation.REVERSE
            repeatCount = 3
        }
        view.startAnimation(anim)
    }

    //Verificación de validez de todos los campos de la pantalla (devuelve true o false en dependencia)
    private fun verificarCamposValidos(): Boolean {
        val descripcion = editDescripcion.text.toString().trim()
        val importeStr = editImporte.text.toString().trim()
        val fechaStr = editFecha.text.toString().trim()

        val descripcionValida = descripcion.isNotBlank() && descripcion.length >= 2
        val importeValido = importeStr.isNotBlank() && importeStr.toDoubleOrNull() != null && importeStr.toDouble() > 0
        val fechaValida = fechaStr.isNotBlank()
        val participanteValido = participanteSeleccionado != null

        return descripcionValida || importeValido || fechaValida || participanteValido
    }

    //Método para actualizar el estado del botón de crear gasto
    private fun actualizarBotonCrearGasto() {
        btnCrearGasto.isEnabled = verificarCamposValidos()
        btnCrearGasto.alpha = if (verificarCamposValidos()) 1f else 0.5f
    }
}



