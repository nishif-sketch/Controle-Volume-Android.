package br.com.controlevolume

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import kotlin.math.acos
import kotlin.math.sqrt

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private lateinit var root: LinearLayout
    private val blue = Color.rgb(8, 66, 119)
    private val blue2 = Color.rgb(0, 103, 190)
    private val pale = Color.rgb(239, 245, 253)
    private val green = Color.rgb(0, 137, 67)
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
            setPadding(10, 12, 10, 18)
            setBackgroundColor(Color.rgb(247, 249, 252))
        }
        scroll.addView(root)
        setContentView(scroll)
        buildScreen()
        calculateAll()
    }

    private fun buildScreen() {
        root.removeAllViews()
        root.setPadding(6, 8, 6, 12)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 7, 12, 7); background(blue, 16)
        }
        header.addView(TextView(this).apply { text = "◉"; textSize = 30f; setTextColor(Color.WHITE); gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(42, 54))
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(label("Controle de Volume", 20f, Color.WHITE, true))
        titles.addView(label("Cálculo de Quantidade de Produto", 10f, Color.WHITE, true))
        header.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(TextView(this).apply {
            text = "⚙"; textSize = 27f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setOnClickListener { showSettings() }
        }, LinearLayout.LayoutParams(40, 50))
        root.addView(header, LinearLayout.LayoutParams(-1, 68))

        val summaries = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 5, 0, 5) }
        for (unit in 1..2) {
            val summary = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(5, 5, 5, 5); background(pale, 11); elevation = 1.5f
            }
            summary.addView(UnitDrawing(this), LinearLayout.LayoutParams(68, 54))
            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
            info.addView(label("Unidade " + unit, 12f, blue, true).apply {
                gravity = Gravity.CENTER; setPadding(2, 1, 2, 1); background(Color.rgb(215, 229, 248), 7)
            })
            val total = label("0,00 L", 18f, green, true).apply { gravity = Gravity.CENTER }
            unitTotals[unit] = total
            info.addView(total)
            info.addView(label("(3 IBCs)", 10f, Color.rgb(12, 31, 65), true).apply { gravity = Gravity.CENTER })
            summary.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            summaries.addView(summary, LinearLayout.LayoutParams(0, 78, 1f).apply {
                if (unit == 1) rightMargin = 4 else leftMargin = 4
            })
        }
        root.addView(summaries)

        for (unit in 1..2) {
            val card = panel()
            card.addView(sectionTitle("Unidade " + unit + " - IBCs"))
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP; setPadding(0, 2, 0, 0)
            }
            for (n in 1..3) {
                val id = "u" + unit + "_ibc" + n
                val item = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(2, 2, 2, 3)
                }
                item.addView(label("IBC " + n, 13f, Color.WHITE, true).apply {
                    gravity = Gravity.CENTER; setPadding(8, 1, 8, 1); background(blue, 18)
                    setOnClickListener { calibrationDialog(id) }
                    setOnLongClickListener { calibrationDialog(id); true }
                }, LinearLayout.LayoutParams(-1, 27))
                val art = FrameLayout(this)
                art.addView(IBCDrawing(this), FrameLayout.LayoutParams(-1, 132))
                val overlay = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(4, 3, 4, 3)
                    background(Color.rgb(250, 252, 255), 9); elevation = 3f
                }
                overlay.addView(label("Litros da Faixa", 9f, Color.rgb(12, 31, 65), true).apply { gravity = Gravity.CENTER })
                overlay.addView(edit(id + "_base", "Litros", false, 14f), LinearLayout.LayoutParams(-1, 34))
                overlay.addView(label("Cm Acima", 9f, Color.rgb(12, 31, 65), true).apply { gravity = Gravity.CENTER })
                overlay.addView(edit(id + "_height", "0,0", true, 14f), LinearLayout.LayoutParams(-1, 34))
                art.addView(overlay, FrameLayout.LayoutParams(
                    (resources.displayMetrics.widthPixels / resources.displayMetrics.density / 3f * .73f).toInt(), -2, Gravity.CENTER
                ))
                item.addView(art, LinearLayout.LayoutParams(-1, 132))
                val value = label("✓  0,00 L", 14f, Color.rgb(0, 83, 39), true).apply {
                    gravity = Gravity.CENTER; setPadding(1, 5, 1, 5); background(Color.rgb(194, 242, 211), 8)
                }
                results[id] = value
                item.addView(value, LinearLayout.LayoutParams(-1, 32))
                item.setOnLongClickListener { calibrationDialog(id); true }
                row.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
                if (n < 3) row.addView(View(this).apply { setBackgroundColor(Color.rgb(139, 177, 224)) },
                    LinearLayout.LayoutParams(1, 190))
            }
            card.addView(row)
            root.addView(card)
        }

        val tankCard = panel()
        tankCard.addView(sectionTitle("Tanque Horizontal"))
        val tankRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 5, 0, 2)
        }
        tankRow.addView(TankDrawing(this), LinearLayout.LayoutParams(0, 100, 1.08f))
        val tankFields = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(4, 4, 4, 4); background(pale, 9)
        }
        tankFields.addView(label("Altura do Produto (cm)", 10f, blue, true).apply { gravity = Gravity.CENTER })
        tankFields.addView(edit("tank_height", "0,0", true, 17f), LinearLayout.LayoutParams(-1, 42))
        tankRow.addView(tankFields, LinearLayout.LayoutParams(0, -2, .92f))
        tankResult = label("✓  0,00 L", 18f, Color.rgb(0, 83, 39), true).apply {
            gravity = Gravity.CENTER; background(Color.rgb(194, 242, 211), 9); setPadding(3, 16, 3, 16)
        }
        tankRow.addView(tankResult, LinearLayout.LayoutParams(0, -2, .90f).apply { leftMargin = 5 })
        tankCard.addView(tankRow)
        root.addView(tankCard)

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 8, 8, 8); background(Color.rgb(0, 105, 62), 13)
        }
        footer.addView(TextView(this).apply {
            text = "▦"; textSize = 32f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(43, 60))
        val totalBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        totalBox.addView(label("VOLUME TOTAL GERAL", 13f, Color.WHITE, true).apply { gravity = Gravity.CENTER })
        grandTotal = label("0,00 litros", 25f, Color.WHITE, true).apply { gravity = Gravity.CENTER }
        totalBox.addView(grandTotal)
        footer.addView(totalBox, LinearLayout.LayoutParams(0, -2, 1f))
        footer.addView(Button(this).apply {
            text = "⟳\nLimpar\nMedições"; textSize = 10f; isAllCaps = false; setTextColor(blue)
            background(Color.rgb(239, 245, 253), 10); setPadding(5, 2, 5, 2)
            setOnClickListener { clearMeasurements() }
        }, LinearLayout.LayoutParams(82, 62))
        root.addView(footer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 7; bottomMargin = 5 })
    }

    private fun showSettings() {
        AlertDialog.Builder(this)
            .setTitle("Configurações")
            .setMessage("Cada IBC possui sua própria tabela de calibração. Use o botão de calibração do IBC para editar as faixas.")
            .setPositiveButton("OK", null).show()
    }

    private fun sectionTitle(text: String) = TextView(this).apply {
        this.text = text
        textSize = 14f
        setTextColor(Color.WHITE)
        typeface = Typeface.DEFAULT_BOLD
        setPadding(8, 4, 8, 4)
        background(blue, 7)
    }

    private fun panel() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(7, 7, 7, 7)
        background(Color.WHITE, 10)
        elevation = 1.5f
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 5; bottomMargin = 5 }
    }

    private fun background(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = radius.toFloat() }

    private fun label(text: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(2, 2, 2, 2)
        }

    private fun edit(key: String, hintText: String, decimal: Boolean, size: Float): EditText {
        val e = EditText(this).apply {
            hint = hintText
            textSize = size
            setSingleLine(true)
            gravity = Gravity.CENTER
            inputType = InputType.TYPE_CLASS_NUMBER or
                (if (decimal) InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED else 0)
            setText(prefs.getString(key, ""))
            setPadding(4, 1, 4, 1)
            background( Color.WHITE, 6)
        }
        inputs[key] = e
        e.addTextChangedListener(SimpleWatcher { value ->
            prefs.edit().putString(key, value).apply()
            calculateAll()
        })
        return e
    }

    private fun actionButton(textValue: String, color: Int, action: () -> Unit) =
        Button(this).apply {
            text = textValue
            textSize = 12f
            setTextColor(if (color == blue2) Color.WHITE else blue)
            background(color, 10)
            setOnClickListener { action() }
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
                    AlertDialog.Builder(this).setMessage("Informe pelo menos duas faixas válidas.").setPositiveButton("OK", null).show()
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
            else -> { val i = bands.indexOfFirst { it.second >= cm }.coerceAtLeast(1); bands[i - 1] to bands[i] }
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
                results[id]?.text = "${fmt(volume)} L"
                subtotal += volume
            }
            unitTotals[unit]?.text = "${fmt(subtotal)} L"
            all += subtotal
        }
        val h = number(inputs["tank_height"]?.text?.toString() ?: prefs.getString("tank_height", "") ?: "") ?: 0.0
        val tank = tankLiters(h)
        tankResult.text = "${fmt(tank)} L"
        all += tank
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

    private class IBCDrawing(context: Context) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val l = w * .19f
            val r = w * .81f
            val t = h * .10f
            val b = h * .84f

            // Reservatório interno translúcido do IBC
            p.style = Paint.Style.FILL
            p.color = Color.rgb(218, 235, 242)
            canvas.drawRoundRect(RectF(l + 4, t + 5, r - 4, b - 3), 7f, 7f, p)
            p.color = Color.rgb(239, 248, 250)
            canvas.drawRoundRect(RectF(l + 9, t + 10, l + 17, b - 12), 4f, 4f, p)
            p.color = Color.rgb(174, 207, 220)
            canvas.drawRect(l + 7, b - 26, r - 7, b - 8, p)

            // Estrutura metálica externa e travessas da gaiola
            p.style = Paint.Style.STROKE
            p.strokeWidth = 2.2f
            p.color = Color.rgb(91, 111, 126)
            canvas.drawRoundRect(RectF(l, t, r, b), 3f, 3f, p)
            for (i in 1..4) {
                val y = t + (b - t) * i / 5f
                canvas.drawLine(l, y, r, y, p)
            }
            for (i in 1..3) {
                val x = l + (r - l) * i / 4f
                canvas.drawLine(x, t, x, b, p)
            }
            p.strokeWidth = 3f
            canvas.drawLine(l - 2, t + 2, l - 2, b, p)
            canvas.drawLine(r + 2, t + 2, r + 2, b, p)
            canvas.drawLine(l - 2, t, r + 2, t, p)
            canvas.drawLine(l - 2, b, r + 2, b, p)

            // Tampa superior, bocal e pallet/base
            p.style = Paint.Style.FILL
            p.color = Color.rgb(75, 94, 108)
            canvas.drawRoundRect(RectF(w*.43f, h*.045f, w*.57f, h*.13f), 3f, 3f, p)
            p.color = Color.rgb(190, 201, 208)
            canvas.drawRoundRect(RectF(w*.29f, h*.83f, w*.71f, h*.90f), 3f, 3f, p)
            p.color = Color.rgb(92, 108, 119)
            canvas.drawRect(w*.24f, h*.90f, w*.76f, h*.95f, p)
            canvas.drawRect(w*.29f, h*.95f, w*.39f, h*.985f, p)
            canvas.drawRect(w*.61f, h*.95f, w*.71f, h*.985f, p)

            // Válvula de saída frontal
            p.color = Color.rgb(72, 88, 99)
            canvas.drawRoundRect(RectF(w*.44f, h*.78f, w*.56f, h*.87f), 3f, 3f, p)
            p.color = Color.rgb(188, 199, 205)
            canvas.drawRect(w*.46f, h*.81f, w*.54f, h*.84f, p)
            p.color = Color.rgb(72, 88, 99)
            canvas.drawRect(w*.48f, h*.85f, w*.52f, h*.90f, p)
        }
    }

    private class TankDrawing(context: Context) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val left = w * .07f
            val right = w * .93f
            val top = h * .24f
            val bottom = h * .73f
            val endW = (right - left) * .12f
            val body = RectF(left + endW*.55f, top, right - endW*.55f, bottom)

            // Sombras e suportes
            p.style = Paint.Style.FILL
            p.color = Color.rgb(115, 129, 140)
            canvas.drawRoundRect(RectF(w*.25f, bottom-2, w*.34f, h*.88f), 3f, 3f, p)
            canvas.drawRoundRect(RectF(w*.66f, bottom-2, w*.75f, h*.88f), 3f, 3f, p)
            canvas.drawRect(w*.22f, h*.87f, w*.37f, h*.91f, p)
            canvas.drawRect(w*.63f, h*.87f, w*.78f, h*.91f, p)

            // Corpo cilíndrico e tampos arredondados
            p.color = Color.rgb(202, 214, 223)
            canvas.drawRoundRect(body, 18f, 18f, p)
            canvas.drawOval(RectF(left, top, left + endW*1.45f, bottom), p)
            canvas.drawOval(RectF(right - endW*1.45f, top, right, bottom), p)

            // Reflexo superior para dar volume ao cilindro
            p.color = Color.rgb(235, 241, 245)
            canvas.drawRoundRect(RectF(body.left+5, top+5, body.right-5, top+13), 5f, 5f, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 2f
            p.color = Color.rgb(91, 111, 126)
            canvas.drawRoundRect(body, 18f, 18f, p)
            canvas.drawOval(RectF(left, top, left + endW*1.45f, bottom), p)
            canvas.drawOval(RectF(right - endW*1.45f, top, right, bottom), p)

            // Anéis de reforço, soldas e tampa de inspeção
            p.strokeWidth = 1.6f
            p.color = Color.rgb(139, 155, 166)
            canvas.drawLine(body.left + body.width()*.28f, top+3, body.left + body.width()*.28f, bottom-3, p)
            canvas.drawLine(body.left + body.width()*.72f, top+3, body.left + body.width()*.72f, bottom-3, p)
            p.style = Paint.Style.FILL
            p.color = Color.rgb(95, 112, 124)
            canvas.drawRoundRect(RectF(w*.47f, h*.10f, w*.55f, h*.27f), 3f, 3f, p)
            p.color = Color.rgb(177, 190, 199)
            canvas.drawOval(RectF(w*.465f, h*.08f, w*.555f, h*.15f), p)
            p.color = Color.rgb(95, 112, 124)
            canvas.drawRect(w*.49f, h*.77f, w*.53f, h*.83f, p)
        }
    }

    private class UnitDrawing(context: Context) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat(); val h = height.toFloat()
            p.color = Color.rgb(190, 205, 218); p.style = Paint.Style.FILL
            canvas.drawRect(w*.12f,h*.38f,w*.88f,h*.92f,p)
            val roof = android.graphics.Path().apply {
                moveTo(w*.08f,h*.40f); lineTo(w*.5f,h*.08f); lineTo(w*.92f,h*.40f); close()
            }
            p.color = Color.rgb(105,125,142); canvas.drawPath(roof,p)
            p.color = Color.rgb(245,249,252); canvas.drawRect(w*.20f,h*.45f,w*.80f,h*.90f,p)
            p.color = Color.rgb(75,95,110); p.style = Paint.Style.STROKE; p.strokeWidth = 2f
            for (i in 1..3) canvas.drawLine(w*(.20f+i*.15f),h*.48f,w*(.20f+i*.15f),h*.89f,p)
            canvas.drawLine(w*.20f,h*.68f,w*.80f,h*.68f,p)
        }
    }

    private class SimpleWatcher(val changed: (String) -> Unit) : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { changed(s?.toString() ?: "") }
        override fun afterTextChanged(s: android.text.Editable?) {}
    }
}
