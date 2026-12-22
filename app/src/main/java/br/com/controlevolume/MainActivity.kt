package br.com.controlevolume

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.content.Context
import android.content.SharedPreferences
import java.util.Locale
import kotlin.math.acos
import kotlin.math.sqrt

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private lateinit var root: LinearLayout
    private val blue = Color.rgb(20, 75, 130)
    private val pale = Color.rgb(239, 245, 251)
    private val green = Color.rgb(30, 135, 75)
    private val inputs = mutableMapOf<String, EditText>()
    private val results = mutableMapOf<String, TextView>()
    private val unitTotals = mutableMapOf<Int, TextView>()
    private lateinit var tankResult: TextView
    private lateinit var grandTotal: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("controle_volume", Context.MODE_PRIVATE)
        val scroll = ScrollView(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 18, 16, 24)
            setBackgroundColor(Color.rgb(246, 248, 251))
        }
        scroll.addView(root)
        setContentView(scroll)
        buildScreen()
        calculateAll()
    }

    private fun buildScreen() {
        root.addView(label("CONTROLE DE VOLUME", 23f, blue, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 4)
        })
        root.addView(label("Medição de IBCs e tanque horizontal", 13f, Color.DKGRAY, false).apply {
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 18)
        })
        for (unit in 1..2) {
            val card = panel()
            card.addView(label("UNIDADE $unit", 19f, blue, true))
            for (n in 1..3) {
                val id = "u${unit}_ibc$n"
                val ibc = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(10, 10, 10, 10)
                    setBackgroundColor(Color.WHITE)
                }
                val heading = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                heading.addView(IBCDrawing(this), LinearLayout.LayoutParams(76, 82))
                val details = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(10, 0, 0, 0)
                }
                details.addView(label("IBC $n", 16f, blue, true))
                val base = edit(id + "_base", "Litros da faixa de referência", false)
                val height = edit(id + "_height", "Altura adicional (cm)", true)
                details.addView(base)
                details.addView(height)
                heading.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
                ibc.addView(heading)
                val bottom = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val value = label("Volume: 0,00 L", 15f, green, true)
                results[id] = value
                bottom.addView(value, LinearLayout.LayoutParams(0, -2, 1f))
                bottom.addView(Button(this).apply {
                    text = "CALIBRAR"
                    textSize = 11f
                    setOnClickListener { calibrationDialog(id) }
                })
                ibc.addView(bottom)
                card.addView(ibc, LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = 8
                })
                card.addView(separator())
            }
            val total = label("Subtotal unidade $unit: 0,00 L", 17f, blue, true)
            unitTotals[unit] = total
            card.addView(total)
            root.addView(card)
        }

        val tankCard = panel()
        tankCard.addView(label("TANQUE HORIZONTAL", 19f, blue, true))
        tankCard.addView(TankDrawing(this), LinearLayout.LayoutParams(-1, 125))
        tankCard.addView(label("Comprimento: 3,07 m  |  Diâmetro: 1,57 m", 13f, Color.DKGRAY, false))
        tankCard.addView(edit("tank_height", "Altura do produto (cm)", true))
        tankResult = label("Volume do tanque: 0,00 L", 17f, green, true)
        tankCard.addView(tankResult)
        root.addView(tankCard)

        val totalCard = panel()
        totalCard.addView(label("VOLUME TOTAL GERAL", 18f, blue, true))
        grandTotal = label("0,00 L", 30f, green, true).apply { gravity = Gravity.CENTER }
        totalCard.addView(grandTotal)
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.addView(Button(this).apply {
            text = "ATUALIZAR"
            setOnClickListener { calculateAll() }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        buttons.addView(Button(this).apply {
            text = "LIMPAR"
            setOnClickListener { clearMeasurements() }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        totalCard.addView(buttons)
        root.addView(totalCard)
        root.addView(label("Os valores são salvos automaticamente neste aparelho.", 12f, Color.GRAY, false).apply {
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 0)
        })
    }

    private fun panel() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(14, 14, 14, 14)
        setBackgroundColor(pale)
        elevation = 3f
        val p = LinearLayout.LayoutParams(-1, -2)
        p.bottomMargin = 14
        layoutParams = p
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(2, 5, 2, 5)
        }

    private fun edit(key: String, hintText: String, decimal: Boolean): EditText {
        val e = EditText(this).apply {
            hint = hintText
            textSize = 14f
            singleLine = true
            inputType = InputType.TYPE_CLASS_NUMBER or
                (if (decimal) InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED else 0)
            setText(prefs.getString(key, ""))
            setPadding(10, 4, 10, 4)
        }
        inputs[key] = e
        e.addTextChangedListener(SimpleWatcher { value ->
            prefs.edit().putString(key, value).apply()
            calculateAll()
        })
        return e
    }

    private fun separator() = View(this).apply {
        setBackgroundColor(Color.rgb(220, 228, 236))
        layoutParams = LinearLayout.LayoutParams(-1, 1).apply {
            topMargin = 6
            bottomMargin = 4
        }
    }

    private fun calibrationDialog(id: String) {
        val default = "0;0\n100;9,1"
        val text = EditText(this).apply {
            setText(prefs.getString("cal_" + id, default))
            hint = "Litros;centímetros"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 4
            gravity = Gravity.TOP
            setPadding(18, 12, 18, 12)
        }
        AlertDialog.Builder(this)
            .setTitle("Faixas de calibração - ${id.uppercase(Locale.ROOT)}")
            .setMessage("Uma faixa por linha, no formato litros;centímetros. Exemplo:\n0;0\n100;9,1\n200;18,2")
            .setView(text)
            .setNegativeButton("CANCELAR", null)
            .setPositiveButton("SALVAR") { _, _ ->
                val parsed = parseBands(text.text.toString())
                if (parsed.size >= 2) {
                    prefs.edit().putString("cal_" + id, text.text.toString()).apply()
                    calculateAll()
                } else {
                    AlertDialog.Builder(this).setMessage("Informe pelo menos duas faixas válidas, com valores crescentes.").setPositiveButton("OK", null).show()
                }
            }.show()
    }

    private fun parseBands(raw: String): List<Pair<Double, Double>> =
        raw.lines().mapNotNull { line ->
            val parts = line.trim().split(';', ',', limit = 2).let { p ->
                if (p.size == 2 && line.contains(';')) p else emptyList()
            }
            if (parts.size != 2) null else {
                val liters = number(parts[0])
                val cm = number(parts[1])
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
                val id = "u${unit}_ibc$n"
                val base = number(inputs[id + "_base"]?.text?.toString() ?: prefs.getString(id + "_base", "") ?: "") ?: 0.0
                val height = number(inputs[id + "_height"]?.text?.toString() ?: prefs.getString(id + "_height", "") ?: "") ?: 0.0
                val bands = parseBands(prefs.getString("cal_" + id, "0;0\n100;9,1") ?: "0;0\n100;9,1")
                val delta = interpolate(bands, height) - interpolate(bands, 0.0)
                val volume = (base + delta).coerceAtLeast(0.0)
                results[id]?.text = "Volume: ${fmt(volume)} L"
                subtotal += volume
            }
            unitTotals[unit]?.text = "Subtotal unidade $unit: ${fmt(subtotal)} L"
            all += subtotal
        }
        val h = number(inputs["tank_height"]?.text?.toString() ?: prefs.getString("tank_height", "") ?: "") ?: 0.0
        val tank = tankLiters(h)
        tankResult.text = "Volume do tanque: ${fmt(tank)} L"
        all += tank
        grandTotal.text = "${fmt(all)} L"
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
            if (key.startsWith("tank_") || key.endsWith("_base") || key.endsWith("_height")) {
                field.setText("")
                prefs.edit().remove(key).apply()
            }
        }
        calculateAll()
    }

    private fun number(value: String): Double? =
        value.trim().replace(",", ".").toDoubleOrNull()

    private fun fmt(value: Double) = String.format(Locale("pt", "BR"), "%,.2f", value)

    private class IBCDrawing(context: Context) : View(context) {
        private val p = Paint(3)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            p.color = Color.rgb(215, 226, 235)
            p.style = Paint.Style.FILL
            canvas.drawRoundRect(RectF(w*.18f,h*.08f,w*.82f,h*.91f),8f,8f,p)
            p.color = Color.rgb(105, 125, 140)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 2f
            canvas.drawRoundRect(RectF(w*.18f,h*.08f,w*.82f,h*.91f),8f,8f,p)
            for (i in 1..3) canvas.drawLine(w*.18f,h*(.08f+i*.21f),w*.82f,h*(.08f+i*.21f),p)
            canvas.drawLine(w*.5f,h*.08f,w*.5f,h*.91f,p)
            p.style = Paint.Style.FILL
            p.color = blueColor
            canvas.drawCircle(w*.5f,h*.08f,4f,p)
        }
        private val blueColor = Color.rgb(20,75,130)
    }

    private class TankDrawing(context: Context) : View(context) {
        private val p = Paint(3)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val left = width*.12f
            val right = width*.88f
            val top = height*.22f
            val bottom = height*.78f
            p.color = Color.rgb(218,230,240)
            p.style = Paint.Style.FILL
            canvas.drawRoundRect(RectF(left,top,right,bottom),28f,28f,p)
            p.color = Color.rgb(20,75,130)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 4f
            canvas.drawRoundRect(RectF(left,top,right,bottom),28f,28f,p)
            p.strokeWidth = 2f
            canvas.drawLine(left+20,top+8,right-20,top+8,p)
            canvas.drawLine(left+20,bottom-8,right-20,bottom-8,p)
            p.style = Paint.Style.FILL
            canvas.drawRect(left+30,bottom+3,right-30,bottom+9,p)
        }
    }

    private class SimpleWatcher(val changed: (String) -> Unit) : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { changed(s?.toString() ?: "") }
        override fun afterTextChanged(s: android.text.Editable?) {}
    }
}
