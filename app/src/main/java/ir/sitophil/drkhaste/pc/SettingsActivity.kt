package ir.sitophil.drkhaste.pc

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject

class SettingsActivity : Activity() {

    private lateinit var cfg: Prefs
    private var built = false
    private var lastTestStatus = "تست نشده"

    private lateinit var relayUrl: EditText
    private lateinit var relayToken: EditText
    private lateinit var summaryStatus: TextView

    private val bg = 0xFFE7EEF5.toInt()
    private val surface2 = 0xFFFFFFFF.toInt()
    private val accent = 0xFF5135C9.toInt()
    private val teal = 0xFF19C5E8.toInt()
    private val textColor = 0xFF17213D.toInt()
    private val muted = 0xFF8994AA.toInt()

    private val vazirRegular: Typeface by lazy { resources.getFont(R.font.vazirmatn_regular) }
    private val vazirMedium: Typeface by lazy { resources.getFont(R.font.vazirmatn_medium) }
    private val vazirSemi: Typeface by lazy { resources.getFont(R.font.vazirmatn_semibold) }
    private val vazirBold: Typeface by lazy { resources.getFont(R.font.vazirmatn_bold) }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        cfg = Prefs(this)
        window.decorView.setBackgroundColor(bg)
        buildUi()
        built = true
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (built) refresh()
    }

    override fun onPause() {
        if (built) saveFields()
        super.onPause()
    }

    // ---- helpers ----------------------------------------------------------------------------

    private fun chip(label: String, primary: Boolean, action: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 12.5f
        typeface = vazirSemi
        gravity = Gravity.CENTER
        if (primary) {
            setTextColor(Color.WHITE)
            background = getDrawable(R.drawable.bg_pill_primary)
        } else {
            setTextColor(textColor)
            background = getDrawable(R.drawable.bg_pill_white)
        }
        elevation = dp(2).toFloat()
        setPadding(dp(14), dp(9), dp(14), dp(9))
        setOnClickListener { action() }
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = getDrawable(R.drawable.bg_card)
        elevation = dp(2).toFloat()
        setPadding(dp(16), dp(16), dp(16), dp(16))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(14) }
        alpha = 0f
        translationY = dp(10).toFloat()
        post {
            animate().alpha(1f).translationY(0f)
                .setDuration(320).setInterpolator(DecelerateInterpolator()).start()
        }
    }

    private fun title(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 16f
        setTextColor(textColor)
        typeface = vazirBold
        setPadding(0, 0, 0, dp(8))
    }

    private fun label(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 12.5f
        setTextColor(muted)
        typeface = vazirMedium
        setPadding(0, dp(8), 0, dp(4))
    }

    private fun help(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 12f
        setTextColor(muted)
        typeface = vazirRegular
        setLineSpacing(0f, 1.3f)
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun field(hint: String, value: String, password: Boolean = false): EditText = EditText(this).apply {
        this.hint = hint
        setText(value)
        textSize = 14f
        setTextColor(textColor)
        setHintTextColor(muted)
        typeface = vazirRegular
        background = getDrawable(R.drawable.bg_input)
        setPadding(dp(14), dp(11), dp(14), dp(11))
        inputType = if (password) {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        } else {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        }
        maxLines = 1
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }

    private fun button(text: String, primary: Boolean, action: () -> Unit): TextView = TextView(this).apply {
        this.text = text
        textSize = 13.5f
        typeface = vazirSemi
        gravity = Gravity.CENTER
        if (primary) {
            setTextColor(Color.WHITE)
            background = getDrawable(R.drawable.bg_pill_primary)
        } else {
            setTextColor(textColor)
            background = getDrawable(R.drawable.bg_pill_white)
        }
        elevation = dp(2).toFloat()
        setPadding(dp(14), dp(11), dp(14), dp(11))
        setOnClickListener { action() }
    }

    // ---- UI ---------------------------------------------------------------------------------

    private fun buildUi() {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(bg)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            fitsSystemWindows = true
            setPadding(dp(16), dp(10), dp(16), dp(28))
        }
        scroll.addView(root)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }
        header.addView(TextView(this).apply {
            text = "تنظیمات کنترل لپ‌تاپ"
            textSize = 21f
            setTextColor(textColor)
            typeface = vazirBold
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(chip("ذخیره", true) {
            saveFields()
            Toast.makeText(this@SettingsActivity, "ذخیره شد", Toast.LENGTH_SHORT).show()
            refresh()
        })
        header.addView(chip("بستن", false) { saveFields(); finish() },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(8)
            })
        root.addView(header)

        // Purple summary card
        val summary = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = getDrawable(R.drawable.bg_dashboard)
            elevation = dp(4).toFloat()
            setPadding(dp(18), dp(16), dp(18), dp(16))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
        }
        summary.addView(TextView(this).apply {
            text = "💻 اتصال لپ‌تاپ دکتر خسته"
            textSize = 17f
            setTextColor(Color.WHITE)
            typeface = vazirBold
        })
        summaryStatus = TextView(this).apply {
            textSize = 12.5f
            setTextColor(0xD9FFFFFF.toInt())
            typeface = vazirRegular
            setLineSpacing(0f, 1.35f)
            setPadding(0, dp(6), 0, 0)
        }
        summary.addView(summaryStatus)
        root.addView(summary)

        // Relay card
        val relayCard = card()
        relayCard.addView(title("☁️ رله Cloudflare"))
        relayCard.addView(help("آدرس رله Worker و توکن را از خروجی اسکریپت setup.sh / setup.bat بردار."))
        relayCard.addView(label("آدرس رله Worker"))
        relayUrl = field("https://drkhaste-relay.xxx.workers.dev", cfg.relayUrl)
        relayCard.addView(relayUrl, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        relayCard.addView(label("توکن رله (TOKEN)"))
        relayToken = field("توکن رله ۳۲+ کاراکتری", cfg.relayToken, password = true)
        relayCard.addView(relayToken, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        relayCard.addView(help("روی لپ‌تاپ، PC Agent باید با همان DRKHAS_URL (wss://...) و DRKHAS_TOKEN (همین TOKEN) در حال اجرا باشد."))
        val relayRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, 0) }
        relayRow.addView(button("🔌 تست اتصال لپ‌تاپ", false) { testConnection() },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f))
        relayRow.addView(button("📋 کپی راهنما", false) {
            copyToClipboard("راهنما: docs/PC_AGENT_FA.md و docs/CLOUDFLARE_FA.md در مخزن Drkhaste/drkhaste-pc-control — لینوکس/مک: ./pc/run-agent-linux-macos.sh — ویندوز: pc\\run-agent-windows.bat")
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(8) })
        relayCard.addView(relayRow)
        root.addView(relayCard)

        // Docs card
        val docsCard = card()
        docsCard.addView(title("📚 راهنما و آموزش‌ها"))
        docsCard.addView(help("راهنمای گام‌به‌گام دیپلوی Worker، اجرای PC Agent روی لینوکس/مک/ویندوز، ربات تلگرام و دستورها."))
        fun addDocButton(label: String, action: () -> Unit) {
            val b = button(label, false, action)
            docsCard.addView(b, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) })
        }
        addDocButton("☁️ دیپلوی Worker با یک دستور") {
            showGuideDialog(
                "دیپلوی Worker",
                "لینوکس / مک:\\ncd pc/worker && ./setup.sh\\n\\nویندوز:\\ncd pc\\\\worker && setup.bat\\n\\n" +
                    "اسکریپت لاگین می‌کند، توکن می‌سازد، Worker را دیپلوی می‌کند و secret را ذخیره می‌کند.\\n\\n" +
                    "یا دستی:\\ncd pc/worker\\nnpx wrangler deploy\\nnpx wrangler secret put TOKEN\\n\\n" +
                    "راهنمای کامل: docs/CLOUDFLARE_FA.md"
            )
        }
        addDocButton("💻 اجرای PC Agent (لینوکس / مک / ویندوز)") {
            showGuideDialog(
                "اجرای PC Agent",
                "۱) فایل pc/.env را از pc/.env.example بساز.\\n" +
                    "۲) مقدار DRKHAS_URL=wss://<worker>.workers.dev و DRKHAS_TOKEN=<TOKEN> را بگذار.\\n" +
                    "۳) لینوکس/مک: ./pc/run-agent-linux-macos.sh\\n   ویندوز: pc\\\\run-agent-windows.bat\\n" +
                    "۴) تا پیام connected to relay صبر کن.\\n\\n" +
                    "اجرای همیشگی در لینوکس: pc/drkhaste-agent.service (systemd user).\\n\\n" +
                    "جزئیات: docs/PC_AGENT_FA.md"
            )
        }
        addDocButton("🤖 ربات تلگرام") {
            showGuideDialog(
                "ربات تلگرام دکتر خسته",
                "۱) از @BotFather توکن ربات بگیر.\\n" +
                    "۲) در pc/.env مقادیر TELEGRAM_BOT_TOKEN و TELEGRAM_ALLOWED_CHAT_IDS را بگذار.\\n" +
                    "۳) لینوکس/مک: ./pc/run-telegram-linux-macos.sh\\n   ویندوز: pc\\\\run-telegram-windows.bat\\n\\n" +
                    "برای زبان طبیعی فارسی GEMINI_API_KEY را هم بگذار؛ بدون آن دستورات /run /shot /agents کار می‌کنند.\\n\\n" +
                    "جزئیات: docs/PC_AGENT_FA.md"
            )
        }
        addDocButton("🌐 مشاهده مستندات کامل در گیت‌هاب") {
            try {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/Drkhaste/drkhaste-pc-control/tree/main/docs")
                    )
                )
            } catch (_: Exception) {
                Toast.makeText(this, "مرورگر پیدا نشد.", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(docsCard)

        val saveBtn = button("💾 ذخیره تنظیمات", true) {
            saveFields()
            Toast.makeText(this@SettingsActivity, "تنظیمات ذخیره شد", Toast.LENGTH_SHORT).show()
            refresh()
        }
        saveBtn.textSize = 15f
        saveBtn.setPadding(dp(14), dp(14), dp(14), dp(14))
        root.addView(saveBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(4) })

        setContentView(scroll)
    }

    // ---- functions --------------------------------------------------------------------------

    private fun saveFields() {
        if (!::relayUrl.isInitialized) return
        cfg.relayUrl = relayUrl.text.toString().trim()
        cfg.relayToken = relayToken.text.toString().trim()
    }

    private fun refresh() {
        if (!built) return
        val configured = cfg.isConfigured()
        summaryStatus.text = "وضعیت: ${if (configured) "تنظیم شده ✅" else "تنظیم نشده ❌"}\n" +
            "آدرس: ${cfg.relayUrl.ifBlank { "—" }}\n" +
            "آخرین تست: $lastTestStatus"
    }

    private fun testConnection() {
        saveFields()
        val url = cfg.relayUrl
        val token = cfg.relayToken
        if (url.isBlank() || token.isBlank()) {
            Toast.makeText(this, "اول آدرس رله و توکن را وارد کن.", Toast.LENGTH_SHORT).show()
            return
        }
        lastTestStatus = "در حال تست…"
        refresh()
        Thread {
            val res = PcClient.call(url, token, "sysinfo", JSONObject())
            val error = res.optString("error")
            val ok = error.isBlank() && res.optBoolean("ok", true)
            val msg = if (ok) "✅ اتصال برقرار است:\n${res.optString("out").ifBlank { "پاسخ دریافت شد" }.take(900)}"
            else "❌ ${error.ifBlank { res.optString("out").ifBlank { "لپ‌تاپ در دسترس نیست." } }}"
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                lastTestStatus = if (ok) "موفق ✅" else "ناموفق ❌"
                refresh()
                AlertDialog.Builder(this, R.style.DialogTheme)
                    .setTitle("تست اتصال لپ‌تاپ")
                    .setMessage(msg)
                    .setPositiveButton("باشه", null)
                    .show()
            }
        }, "TestRelay").start()
    }

    private fun showGuideDialog(titleText: String, message: String) {
        AlertDialog.Builder(this, R.style.DialogTheme)
            .setTitle(titleText)
            .setMessage(message)
            .setPositiveButton("باشه", null)
            .show()
    }

    private fun copyToClipboard(text: String) {
        val cm = getSystemService(android.content.ClipboardManager::class.java)
        cm.setPrimaryClip(android.content.ClipData.newPlainText("drkhaste", text))
        Toast.makeText(this, "کپی شد", Toast.LENGTH_SHORT).show()
    }
}
