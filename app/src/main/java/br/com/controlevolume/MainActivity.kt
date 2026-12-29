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

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(28))
            setBackgroundColor(Color.rgb(225, 239, 255))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setBackgroundColor(Color.rgb(225, 239, 255))
            isVerticalScrollBarEnabled = true
        }

        val heading = TextView(this).apply {
            text = "CONTROLE DE VOLUME"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(blue)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(14))
        }
        page.addView(heading, LinearLayout.LayoutParams(-1, -2))

        // Mantém a arte original aprovada como referência visual, sem campos
        // sobrepostos. Os controles passam a ficar em cartões independentes.
        val referenceImage = ImageView(this).apply {
            setImageResource(R.drawable.controle_volume_layout)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            contentDescription = "Imagem original do layout dos reservatórios"
        }
        page.addView(referenceImage, LinearLayout.LayoutParams(-1, dp(190)).apply {
            bottomMargin = dp(16)
        })

        fun addSection(title: String): LinearLayout {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(14))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(16).toFloat()
                    setStroke(dp(1), Color.rgb(170, 198, 230))
                }
            }
            val label = TextView(this).apply {
                text = title
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(blue)
            }
            card.addView(label, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(10)
            })
            page.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(12)
            })
            return card
        }

        fun addFieldRow(card: LinearLayout, label: String, field: EditText) {
            val column = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                val caption = TextView(this@MainActivity).apply {
                    text = label
                    textSize = 13f
                    setTextColor(Color.rgb(70, 85, 105))
                }
                addView(caption, LinearLayout.LayoutParams(-1, -2))
                addView(field, LinearLayout.LayoutParams(-1, dp(52)))
            }
            card.addView(column, LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginEnd = dp(8)
            })
        }

        fun addValue(card: LinearLayout, key: String, label: String) {
            val value = TextView(this).apply {
                text = "0,00 L"
                textSize = 19f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(green)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), 0, dp(8), 0)
                background = GradientDrawable().apply {
                    setColor(Color.rgb(226, 246, 233))
                    cornerRadius = dp(10).toFloat()
                }
            }
            results[key] = value
            val wrap = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                val caption = TextView(this@MainActivity).apply {
                    text = label
                    textSize = 13f
                    setTextColor(Color.rgb(70, 85, 105))
                }
                addView(caption, LinearLayout.LayoutParams(-1, -2))
                addView(value, LinearLayout.LayoutParams(-1, dp(52)))
            }
            card.addView(wrap, LinearLayout.LayoutParams(0, -2, 1f))
        }

        for (unit in 1..2) {
            val unitCard = addSection("UNIDADE $unit")
            for (n in 1..3) {
                val id = "u${unit}_ibc${n}"
                val ibcCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    background = GradientDrawable().apply {
                        setColor(Color.rgb(242, 248, 255))
                        cornerRadius = dp(12).toFloat()
                        setStroke(dp(1), Color.rgb(205, 220, 240))
                    }
                }
                val ibcTitle = TextView(this).apply {
                    text = "IBC $n"
                    textSize = 16f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(blue)
                }
                ibcCard.addView(ibcTitle, LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(8)
                })
                val fields = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                addFieldRow(fields, "Última faixa (L)", edit(id + "_base", "Litros", false, 19f))
                addFieldRow(fields, "Altura (cm)", edit(id + "_height", "0,0", true, 19f))
                ibcCard.addView(fields, LinearLayout.LayoutParams(-1, -2))
                val resultRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                addValue(resultRow, id, "Volume calculado")
                val calibrate = TextView(this).apply {
                    text = "Calibrar"
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                    setPadding(dp(12), 0, dp(12), 0)
                    background = GradientDrawable().apply {
                        setColor(blue)
                        cornerRadius = dp(10).toFloat()
                    }
                    setOnClickListener { calibrationDialog(id) }
                }
                resultRow.addView(calibrate, LinearLayout.LayoutParams(dp(94), dp(48)).apply {
                    marginStart = dp(8)
                })
                ibcCard.addView(resultRow, LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = dp(10)
                })
                unitCard.addView(ibcCard, LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(9)
                })
            }
            val subtotal = TextView(this).apply {
                text = "Subtotal da unidade: 0,00 L"
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(green)
                gravity = Gravity.END
                setPadding(0, dp(4), 0, dp(2))
            }
            unitTotals[unit] = subtotal
            unitCard.addView(subtotal, LinearLayout.LayoutParams(-1, -2))
        }

        val tankCard = addSection("TANQUE HORIZONTAL")
        val tankFields = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        addFieldRow(tankFields, "Altura do produto (cm)", edit("tank_height", "0,0", true, 20f))
        tankCard.addView(tankFields, LinearLayout.LayoutParams(-1, -2))
        tankResult = TextView(this).apply {
            text = "0,00 L"
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(green)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(4))
        }
        tankCard.addView(tankResult, LinearLayout.LayoutParams(-1, -2))

        val consumptionCard = addSection("CAMINHÃO / CONSUMO")
        val truckRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val truck = ImageView(this).apply {
            setImageResource(R.drawable.consumo_caminhao)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Caminhão-tanque"
        }
        truckRow.addView(truck, LinearLayout.LayoutParams(dp(112), dp(76)).apply {
            marginEnd = dp(12)
        })
        val consumptionColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val consumptionLabel = TextView(this).apply {
            text = "Consumo (litros)"
            textSize = 14f
            setTextColor(Color.rgb(70, 85, 105))
        }
        consumptionColumn.addView(consumptionLabel, LinearLayout.LayoutParams(-1, -2))
        consumptionColumn.addView(edit("consumo_litros", "0", true, 20f),
            LinearLayout.LayoutParams(-1, dp(52)))
        truckRow.addView(consumptionColumn, LinearLayout.LayoutParams(0, -2, 1f))
        consumptionCard.addView(truckRow, LinearLayout.LayoutParams(-1, -2))

        val totalCard = addSection("TOTAL GERAL")
        grandTotal = TextView(this).apply {
            text = "0,00 litros"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(14), dp(8), dp(14))
            background = GradientDrawable().apply {
                setColor(green)
                cornerRadius = dp(14).toFloat()
            }
        }
        totalCard.addView(grandTotal, LinearLayout.LayoutParams(-1, -2))

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val clear = TextView(this).apply {
            text = "LIMPAR MEDIÇÕES"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.rgb(170, 55, 55))
                cornerRadius = dp(12).toFloat()
            }
            setOnClickListener { clearMeasurements() }
        }
        val settings = TextView(this).apply {
            text = "CONFIGURAÇÕES"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply {
                setColor(blue)
                cornerRadius = dp(12).toFloat()
            }
            setOnClickListener { showSettings() }
        }
        actions.addView(clear, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginEnd = dp(6)
        })
        actions.addView(settings, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginStart = dp(6)
        })
        page.addView(actions, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(4)
            bottomMargin = dp(12)
        })

        scroll.addView(page, ViewGroup.LayoutParams(-1, -2))
        setContentView(scroll)
        calculateAll()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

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
