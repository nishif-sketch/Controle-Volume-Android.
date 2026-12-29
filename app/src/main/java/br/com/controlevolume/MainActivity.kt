package br.com.controlevolume

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.text.TextWatcher
import android.text.Editable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.util.TypedValue
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import kotlin.math.acos
import kotlin.math.sqrt

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private val inputs = mutableMapOf<String, EditText>()
    private val results = mutableMapOf<String, TextView>()
    private val unitTotals = mutableMapOf<Int, TextView>()
    private lateinit var tankResult: TextView
    private lateinit var grandTotal: TextView
    private val blue = Color.rgb(8, 66, 119)
    private val green = Color.rgb(0, 105, 62)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("controle_volume", Context.MODE_PRIVATE)
        // Mantém a área de conteúdo abaixo da barra de status/recorte da câmera.
        window.statusBarColor = blue
        window.navigationBarColor = Color.rgb(225, 239, 255)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        // Fundo azul-claro contínuo para harmonizar com o painel.
        val panelBackground = Color.rgb(225, 239, 255)
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            fitsSystemWindows = true
            setBackgroundColor(panelBackground)
            isVerticalScrollBarEnabled = true
            clipToPadding = false
        }
        // Layout responsivo: arte e painéis ocupam a largura útil do celular.
        // A navegação é vertical, sem rolagem horizontal ou ampliação lateral.
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            setBackgroundColor(panelBackground)
        }
        val design = SketchFrame(this).apply {
            setBackgroundColor(panelBackground)
        }
        val image = ImageView(this).apply {
            setImageResource(R.drawable.controle_volume_layout)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            setBackgroundColor(panelBackground)
            contentDescription = "Layout original do Controle de Volume"
        }
        design.addView(image, SketchFrame.spec(0, 0, 1224, 1285))
        // Valores das duas unidades no resumo superior
        for (unit in 1..2) {
            val x = if (unit == 1) 330 else 945
            // Mascara o valor de exemplo impresso na arte para não duplicar
            // o total calculado pelo aplicativo.
            val mask = View(this).apply {
                background = GradientDrawable().apply {
                    setColor(Color.rgb(225, 239, 255))
                    cornerRadius = 10f
                }
            }
            design.addView(mask, SketchFrame.spec(x - 8, 160, 256, 62))
            val view = overlayText("0,00 L", 39f, Color.rgb(0, 105, 45))
            unitTotals[unit] = view
            design.addView(view, SketchFrame.spec(x, 163, 240, 56))
        }
        // Campos e resultados dos seis IBCs: coordenadas da arte original 1224 x 1285.
        for (unit in 1..2) {
            for (n in 1..3) {
                val id = "u${unit}_ibc${n}"
                val col = n - 1
                val left = 137 + col * 400
                val baseY = if (unit == 1) 410 else 752
                val heightY = if (unit == 1) 487 else 824
                val resultY = if (unit == 1) 552 else 887
                val base = edit(id + "_base", "Litros", false, 30f)
                val height = edit(id + "_height", "0,0", true, 30f)
                design.addView(base, SketchFrame.spec(left, baseY, 148, 45))
                design.addView(height, SketchFrame.spec(left, heightY, 148, 45))
                // Oculta o número fixo que veio na imagem original; o resultado
                // variável fica por cima, no mesmo local e com fonte proporcional.
                val resultMask = View(this).apply {
                    background = GradientDrawable().apply {
                        setColor(Color.rgb(181, 239, 199))
                        cornerRadius = 12f
                    }
                }
                design.addView(resultMask, SketchFrame.spec(165 + col * 400, resultY - 2, 210, 48))
                val value = overlayText("0,00 L", 34f, Color.rgb(0, 83, 39))
                results[id] = value
                design.addView(value, SketchFrame.spec(150 + col * 400, resultY, 230, 44))
                // A etiqueta IBC abre a calibração sem alterar a arte.
                val calibrate = View(this).apply { setOnClickListener { calibrationDialog(id) } }
                design.addView(calibrate, SketchFrame.spec(140 + col * 400, if (unit == 1) 320 else 665, 150, 42))
            }
        }
        val tankHeight = edit("tank_height", "0,0", true, 34f)
        design.addView(tankHeight, SketchFrame.spec(538, 1040, 268, 55))
        val tankMask = View(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.rgb(181, 239, 199))
                cornerRadius = 14f
            }
        }
        design.addView(tankMask, SketchFrame.spec(945, 1022, 220, 66))
        tankResult = overlayText("0,00 L", 43f, Color.rgb(0, 83, 39))
        design.addView(tankResult, SketchFrame.spec(945, 1022, 220, 66))

        // Nova seção de consumo, posicionada imediatamente abaixo do tanque.
        val consumptionPanel = View(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.rgb(210, 232, 255))
                cornerRadius = 22f
                setStroke(3, Color.rgb(45, 135, 220))
            }
        }
        design.addView(consumptionPanel, SketchFrame.spec(18, 1094, 1188, 76))
        val consumptionLabel = overlayText("Consumo (L)", 34f, blue)
        design.addView(consumptionLabel, SketchFrame.spec(28, 1100, 225, 62))
        val consumptionInput = edit("consumo_litros", "0", true, 34f)
        design.addView(consumptionInput, SketchFrame.spec(245, 1103, 250, 58))
        val truck = ImageView(this).apply {
            setImageResource(R.drawable.consumo_caminhao)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Caminhão-tanque"
        }
        design.addView(truck, SketchFrame.spec(610, 1088, 570, 86))

        val totalMask = View(this).apply {
            setBackgroundColor(Color.rgb(0, 105, 62))
        }
        design.addView(totalMask, SketchFrame.spec(375, 1175, 500, 82))
        grandTotal = overlayText("0,00 litros", 58f, Color.WHITE)
        design.addView(grandTotal, SketchFrame.spec(385, 1178, 470, 76))
        val clear = TextView(this).apply {
            text = ""
            setOnClickListener { clearMeasurements() }
        }
        design.addView(clear, SketchFrame.spec(970, 1154, 220, 92))
        val settings = View(this).apply { setOnClickListener { showSettings() } }
        design.addView(settings, SketchFrame.spec(1080, 5, 135, 95))
        // Redimensiona imagem, campos e resultados em conjunto para caber
        // exatamente na largura disponível, preservando suas posições relativas.
        content.addView(design, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            // Espaço adicional depois da barra superior: a arte nunca encosta
            // no recorte da câmera ou nos ícones do sistema.
            topMargin = (22 * resources.displayMetrics.density).toInt()
        })
        scroll.addView(content, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        setContentView(scroll)
        calculateAll()
    }

    private fun overlayText(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        includeFontPadding = false
        setShadowLayer(1.5f, 0f, 1f, Color.WHITE)
        setBackgroundColor(Color.TRANSPARENT)
        isSingleLine = true
    }

    private fun edit(key: String, hintText: String, decimal: Boolean, size: Float): EditText {
        val field = EditText(this).apply {
            hint = hintText
            textSize = size
            setTextColor(Color.rgb(20, 35, 60))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setSingleLine(true)
            includeFontPadding = false
            inputType = InputType.TYPE_CLASS_NUMBER or
                (if (decimal) InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED else 0)
            setText(prefs.getString(key, "") ?: "")
            setPadding(2, 0, 2, 0)
            background = GradientDrawable().apply {
                setColor(Color.argb(248, 255, 255, 255))
                cornerRadius = 12f
                setStroke(2, Color.rgb(140, 170, 220))
            }
        }
        inputs[key] = field
        field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val value = s?.toString() ?: ""
                prefs.edit().putString(key, value).apply()
                calculateAll()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        return field
    }

    private fun showSettings() {
        AlertDialog.Builder(this)
            .setTitle("Configurações")
            .setMessage("Toque no rótulo de cada IBC para editar sua tabela de calibração. Cada IBC possui uma tabela independente.")
            .setPositiveButton("OK", null).show()
    }

    private fun calibrationDialog(id: String) {
        val default = "0;0\n100;9,1"
        val field = EditText(this).apply {
            setText(prefs.getString("cal_" + id, default) ?: default)
            hint = "Litros;centímetros"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 4
            gravity = Gravity.TOP
            setPadding(18, 12, 18, 12)
        }
        AlertDialog.Builder(this)
            .setTitle("Calibração - ${id.uppercase(Locale.ROOT)}")
            .setMessage("Uma faixa por linha: litros;centímetros. Exemplo:\n0;0\n100;9,1\n200;18,2")
            .setView(field)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Salvar") { _, _ ->
                if (parseBands(field.text.toString()).size >= 2) {
                    prefs.edit().putString("cal_" + id, field.text.toString()).apply()
                    calculateAll()
                } else {
                    AlertDialog.Builder(this).setMessage("Informe pelo menos duas faixas válidas.")
                        .setPositiveButton("OK", null).show()
                }
            }.show()
    }

    private fun parseBands(raw: String): List<Pair<Double, Double>> =
        raw.lines().mapNotNull { line ->
            val parts = line.trim().split(';', limit = 2)
            if (parts.size != 2) null else {
                val liters = number(parts[0]); val cm = number(parts[1])
                if (liters == null || cm == null) null else liters to cm
            }
        }.sortedBy { it.second }.distinctBy { it.second }

    private fun interpolate(bands: List<Pair<Double, Double>>, cm: Double): Double {
        if (bands.size < 2) return cm * 100.0 / 9.1
        val pair = when {
            cm <= bands.first().second -> bands[0] to bands[1]
            cm >= bands.last().second -> bands[bands.size - 2] to bands.last()
            else -> {
                val i = bands.indexOfFirst { it.second >= cm }.coerceAtLeast(1)
                bands[i - 1] to bands[i]
            }
        }
        val (a, b) = pair
        if (b.second == a.second) return 0.0
        return a.first + (cm - a.second) * (b.first - a.first) / (b.second - a.second)
    }

    private fun calculateAll() {
        var all = 0.0
        for (unit in 1..2) {
            var subtotal = 0.0
            for (n in 1..3) {
                val id = "u${unit}_ibc${n}"
                val base = number(inputs[id + "_base"]?.text?.toString()
                    ?: prefs.getString(id + "_base", "") ?: "") ?: 0.0
                val height = number(inputs[id + "_height"]?.text?.toString()
                    ?: prefs.getString(id + "_height", "") ?: "") ?: 0.0
                val raw = prefs.getString("cal_" + id, "0;0\n100;9,1") ?: "0;0\n100;9,1"
                val bands = parseBands(raw)
                val delta = interpolate(bands, height) - interpolate(bands, 0.0)
                val volume = (base + delta).coerceAtLeast(0.0)
                results[id]?.text = "${fmt(volume)} L"
                subtotal += volume
            }
            unitTotals[unit]?.text = "${fmt(subtotal)} L"
            all += subtotal
        }
        val h = number(inputs["tank_height"]?.text?.toString()
            ?: prefs.getString("tank_height", "") ?: "") ?: 0.0
        val tank = tankLiters(h)
        tankResult.text = "${fmt(tank)} L"
        all += tank
        val consumption = number(inputs["consumo_litros"]?.text?.toString()
            ?: prefs.getString("consumo_litros", "") ?: "") ?: 0.0
        all += consumption.coerceAtLeast(0.0)
        grandTotal.text = "${fmt(all)} litros"
    }

    private fun tankLiters(heightCm: Double): Double {
        val radius = 1.57 / 2.0
        val h = (heightCm / 100.0).coerceIn(0.0, 2.0 * radius)
        if (h <= 0.0) return 0.0
        if (h >= 2.0 * radius) return Math.PI * radius * radius * 3.07 * 1000.0
        val x = (radius - h) / radius
        val area = radius * radius * acos(x) - (radius - h) * sqrt(2.0 * radius * h - h * h)
        return area * 3.07 * 1000.0
    }

    private fun clearMeasurements() {
        inputs.forEach { (key, field) ->
            field.setText("")
            prefs.edit().remove(key).apply()
        }
        calculateAll()
    }

    private fun number(value: String): Double? = value.trim().replace(",", ".").toDoubleOrNull()
    private fun fmt(value: Double) = String.format(Locale("pt", "BR"), "%,.2f", value)

    private class SketchFrame(context: Context) : FrameLayout(context) {
        data class Position(val x: Int, val y: Int, val w: Int, val h: Int)
        companion object {
            fun spec(x: Int, y: Int, w: Int, h: Int): LayoutParams =
                LayoutParams(w, h).apply { leftMargin = x; topMargin = y }
        }
        private val sourceWidth = 1224f
        private val sourceHeight = 1285f
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val availableWidth = MeasureSpec.getSize(widthMeasureSpec)
            // Ajuste proporcional à largura real do aparelho: sem zoom lateral,
            // todos os painéis ficam distribuídos dentro da tela.
            val scale = (availableWidth / sourceWidth).coerceAtLeast(0.01f)
            val width = availableWidth
            val height = (sourceHeight * scale).toInt()
            setMeasuredDimension(width, height)
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                val p = child.layoutParams as LayoutParams
                val w = (p.width * scale).toInt().coerceAtLeast(1)
                val h = (p.height * scale).toInt().coerceAtLeast(1)
                // Redimensiona também a tipografia na mesma proporção da arte.
                // Sem isso, textos de 30-58sp ficam grandes demais nos campos
                // reduzidos para a largura do celular e acabam se sobrepondo.
                if (child is TextView) {
                    val baseTextSize = (child.tag as? Float)
                        ?: (child.textSize / resources.displayMetrics.scaledDensity).also {
                            child.tag = it
                        }
                    // As coordenadas da arte são medidas em pixels. Aplicar a escala em PX
                    // evita multiplicar novamente pela densidade do aparelho (DP/SP),
                    // que deixava os números maiores que os campos.
                    child.setTextSize(TypedValue.COMPLEX_UNIT_PX, baseTextSize * scale)
                }
                child.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
            }
        }
        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            val scale = width / sourceWidth
            for (i in 0 until childCount) {
                val child = getChildAt(i)
                val p = child.layoutParams as LayoutParams
                val x = (p.leftMargin * scale).toInt()
                val y = (p.topMargin * scale).toInt()
                child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
            }
        }
        override fun addView(child: View, params: ViewGroup.LayoutParams) {
            val p = params as LayoutParams
            // O helper usa margins para armazenar x/y originais.
            super.addView(child, p)
        }
    }
}
