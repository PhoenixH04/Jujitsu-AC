package vn.matlanh

import android.app.Activity
import android.hardware.ConsumerIrManager
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    private var temp = 26
    private var mode = 1
    private var fan = 0
    private var swing = 0
    private var on = false
    private val modes = listOf("Tự động", "Làm lạnh", "Hút ẩm", "Quạt", "Sưởi")
    private val fans = listOf("Tự động", "Mạnh", "Vừa", "Nhẹ", "Êm")
    private lateinit var screen: TextView

    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        val p = getPreferences(MODE_PRIVATE)
        temp = p.getInt("temp", 26); mode = p.getInt("mode", 1)
        fan = p.getInt("fan", 0); swing = p.getInt("swing", 0); on = p.getBoolean("on", false)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        }
        screen = TextView(this).apply { textSize = 28f; gravity = Gravity.CENTER }
        root.addView(screen)
        fun button(label: String, action: () -> Unit) {
            root.addView(Button(this).apply {
                text = label; textSize = 20f
                setOnClickListener { action(); show() }
            }, LinearLayout.LayoutParams(-1, -2))
        }
        button("BẬT") { if (send(state(true))) on = true }
        button("TẮT") { if (send(intArrayOf(0x14, 0x63, 0x00, 0x10, 0x10, 0x02, 0xFD))) on = false }
        button("Nhiệt độ +") { if (temp < 30) temp++; update() }
        button("Nhiệt độ −") { if (temp > 18) temp--; update() }
        button("Chế độ") { mode = (mode + 1) % 5; update() }
        button("Tốc độ quạt") { fan = (fan + 1) % 5; update() }
        button("Đảo gió lên xuống") { swing = swing xor 1; update() }
        setContentView(root)
        show()
    }

    private fun update() { if (on) send(state(false)) }

    private fun show() {
        screen.text = "$temp°C • ${if (on) "Đang bật" else "Đang tắt"}\n${modes[mode]} • Quạt ${fans[fan]}" +
            if (swing == 1) "\nĐảo gió" else ""
        getPreferences(MODE_PRIVATE).edit().putInt("temp", temp).putInt("mode", mode)
            .putInt("fan", fan).putInt("swing", swing).putBoolean("on", on).apply()
    }

    // Khung 16 byte kiểu remote Fujitsu AR-RAH2E
    private fun state(turnOn: Boolean): IntArray {
        val b = intArrayOf(0x14, 0x63, 0x00, 0x10, 0x10, 0xFE, 0x09, 0x30,
            ((temp - 16) shl 4) or (if (turnOn) 1 else 0), mode, fan or (swing shl 4),
            0, 0, 0, 0x20, 0)
        b[15] = (-b.slice(7..14).sum()) and 0xFF
        return b
    }

    private fun send(data: IntArray): Boolean {
        val ir = getSystemService(CONSUMER_IR_SERVICE) as? ConsumerIrManager
        if (ir == null || !ir.hasIrEmitter()) {
            Toast.makeText(this, "Máy không có cổng hồng ngoại", Toast.LENGTH_LONG).show()
            return false
        }
        val t = mutableListOf(3324, 1574)
        for (byte in data) for (i in 0 until 8) {
            t.add(448)
            t.add(if ((byte shr i) and 1 == 1) 1182 else 390)
        }
        t.add(448); t.add(8100)
        ir.transmit(38000, t.toIntArray())
        return true
    }
}
