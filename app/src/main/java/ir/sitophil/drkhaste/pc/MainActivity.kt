package ir.sitophil.drkhaste.pc

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.text.InputType
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private lateinit var cfg: Prefs
    private lateinit var executor: java.util.concurrent.ExecutorService
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var log: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var micButton: TextView
    private lateinit var statusText: TextView
    private var typingBubble: TextView? = null

    @Volatile
    private var busy = false
    private var listening = false
    private var lastCheck = 0L

    // Palette
    private val bg = 0xFFE7EEF5.toInt()
    private val primary = 0xFF5135C9.toInt()
    private val textPrimary = 0xFF17213D.toInt()
    private val secondary = 0xFF8994AA.toInt()
    private val danger = 0xFFE5484D.toInt()

    private val vazirRegular: Typeface by lazy { resources.getFont(R.font.vazirmatn_regular) }
    private val vazirMedium: Typeface by lazy { resources.getFont(R.font.vazirmatn_medium) }
    private val vazirSemi: Typeface by lazy { resources.getFont(R.font.vazirmatn_semibold) }
    private val vazirBold: Typeface by lazy { resources.getFont(R.font.vazirmatn_bold) }

    private fun typeface(weight: Int): Typeface = when (weight) {
        500 -> vazirMedium
        600 -> vazirSemi
        700 -> vazirBold
        else -> vazirRegular
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    // ---- lifecycle --------------------------------------------------------------------------

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.decorView.setBackgroundColor(bg)
        cfg = Prefs(this)
        executor = Executors.newSingleThreadExecutor()
        buildUi()
        showWelcome()
        if (cfg.isConfigured()) {
            mainHandler.postDelayed({ checkConnection(false) }, 600)
        } else {
            setStatus("اتصال لپ‌تاپ تنظیم نشده")
        }
    }

    override fun onResume() {
        super.onResume()
        if (cfg.isConfigured() && !busy && System.currentTimeMillis() - lastCheck > 5000) {
            checkConnection(false)
        } else if (!cfg.isConfigured()) {
            setStatus("اتصال لپ‌تاپ تنظیم نشده")
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
        super.onDestroy()
    }

    // ---- UI helpers -------------------------------------------------------------------------

    private fun pill(
        label: String,
        bgRes: Int,
        color: Int,
        weight: Int = 600,
        size: Float = 13f,
        action: () -> Unit
    ): TextView = TextView(this).apply {
        text = label
        textSize = size
        setTextColor(color)
        typeface = typeface(weight)
        gravity = Gravity.CENTER
        background = getDrawable(bgRes)
        setPadding(dp(16), dp(10), dp(16), dp(10))
        elevation = dp(2).toFloat()
        setOnClickListener { action() }
    }

    private fun circleButton(label: String, sizeDp: Int, action: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 17f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        background = getDrawable(R.drawable.bg_circle_translucent)
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
        setOnClickListener { action() }
    }

    private fun fadeInUp(view: View, delay: Long = 0L) {
        view.alpha = 0f
        view.translationY = dp(10).toFloat()
        view.animate()
            .alpha(1f).translationY(0f)
            .setStartDelay(delay).setDuration(320)
            .setInterpolator(DecelerateInterpolator()).start()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            fitsSystemWindows = true
            setBackgroundColor(bg)
            setPadding(dp(16), dp(8), dp(16), dp(10))
        }

        // Dashboard gradient card
        val dashboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = getDrawable(R.drawable.bg_dashboard)
            elevation = dp(6).toFloat()
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBox.addView(TextView(this).apply {
            text = "دکتر خسته"
            textSize = 12.5f
            setTextColor(0xD9FFFFFF.toInt())
            typeface = vazirMedium
        })
        titleBox.addView(TextView(this).apply {
            text = "کنترل لپ‌تاپ"
            textSize = 21f
            setTextColor(Color.WHITE)
            typeface = vazirBold
            setPadding(0, dp(1), 0, dp(2))
        })
        statusText = TextView(this).apply {
            text = "اتصال بررسی نشده"
            textSize = 11.5f
            setTextColor(0xD9FFFFFF.toInt())
            typeface = vazirRegular
            maxLines = 1
        }
        titleBox.addView(statusText)
        topRow.addView(titleBox, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topRow.addView(circleButton("؟", 38) { showGuide() })
        topRow.addView(circleButton("⚙", 38) {
            startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(8)
        })
        dashboard.addView(topRow)

        val dashActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        }
        dashActions.addView(
            pill("🔄 بررسی اتصال", R.drawable.bg_pill_cyan, textPrimary, 700) { checkConnection(true) }
        )
        dashActions.addView(
            pill("🗑 پاک کردن صفحه", R.drawable.bg_pill_translucent, Color.WHITE, 600) { newChat() },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(8)
            }
        )
        dashboard.addView(dashActions)
        root.addView(dashboard)
        fadeInUp(dashboard)

        // Quick task cards (purple surfaces)
        val sectionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14); bottomMargin = dp(8) }
        }
        sectionRow.addView(TextView(this).apply {
            text = "دسترسی سریع"
            textSize = 14.5f
            setTextColor(textPrimary)
            typeface = vazirSemi
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        sectionRow.addView(TextView(this).apply {
            text = "برای اجرا لمس کن"
            textSize = 11f
            setTextColor(secondary)
            typeface = vazirRegular
        })
        root.addView(sectionRow)

        val taskScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val taskRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val tasks = listOf(
            Quad("📸", "اسکرین‌شات", "از صفحه لپ‌تاپ", "اسکرین‌شات بگیر"),
            Quad("🖥", "ترمینال", "باز کردن پنجره", "ترمینال رو باز کن"),
            Quad("🤖", "ایجنت‌ها", "لیست و مدیریت", "لیست ایجنت‌ها"),
            Quad("📊", "اطلاعات سیستم", "CPU، RAM، دیسک", "اطلاعات سیستم رو بگو"),
            Quad("⌨️", "اجرای دستور", "مثلاً ls -la", "/cmd "),
            Quad("🚀", "باز کردن برنامه", "مثلاً Firefox", "/open ")
        )
        tasks.forEachIndexed { i, t ->
            val cardView = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = getDrawable(R.drawable.bg_purple_card)
                elevation = dp(3).toFloat()
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(dp(146), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    if (i > 0) marginEnd = dp(10)
                }
                setOnClickListener {
                    if (t.prompt.startsWith("/cmd") || t.prompt.startsWith("/open")) {
                        prefillInput(t.prompt)
                    } else {
                        sendText(t.prompt)
                    }
                }
            }
            cardView.addView(TextView(this).apply { text = t.icon; textSize = 21f })
            cardView.addView(TextView(this).apply {
                text = t.title
                textSize = 13.5f
                setTextColor(Color.WHITE)
                typeface = vazirSemi
                setPadding(0, dp(6), 0, dp(1))
            })
            cardView.addView(TextView(this).apply {
                text = t.subtitle
                textSize = 11f
                setTextColor(0xCFFFFFFF.toInt())
                typeface = vazirRegular
            })
            taskRow.addView(cardView)
            fadeInUp(cardView, delay = 60L * (i + 1))
        }
        taskScroll.addView(taskRow)
        root.addView(taskScroll)

        // Chat / console log
        log = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(2), dp(4), dp(2), dp(10))
        }
        scroll = ScrollView(this).apply {
            isFillViewport = false
            addView(log)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply { topMargin = dp(6); bottomMargin = dp(8) })

        // Composer
        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = getDrawable(R.drawable.bg_composer)
            elevation = dp(4).toFloat()
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        micButton = TextView(this).apply {
            text = "🎤"
            textSize = 19f
            setTextColor(textPrimary)
            gravity = Gravity.CENTER
            background = getDrawable(R.drawable.bg_circle_cyan)
            elevation = dp(2).toFloat()
            contentDescription = "ضبط صدا"
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
            setOnClickListener { startListening() }
        }
        composer.addView(micButton)

        input = EditText(this).apply {
            hint = "دستور لپ‌تاپ را بنویس یا بگو…"
            textSize = 14.5f
            setTextColor(textPrimary)
            setHintTextColor(secondary)
            typeface = vazirRegular
            background = null
            setPadding(dp(12), dp(10), dp(12), dp(10))
            maxLines = 4
            minHeight = dp(44)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            imeOptions = EditorInfo.IME_ACTION_SEND
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    sendText(text.toString())
                    true
                } else {
                    false
                }
            }
        }
        composer.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(4)
            marginEnd = dp(4)
        })
        val sendBtn = pill("ارسال", R.drawable.bg_pill_primary, Color.WHITE, 700) {
            sendText(input.text.toString())
        }
        sendBtn.setPadding(dp(16), dp(11), dp(16), dp(11))
        composer.addView(sendBtn)
        root.addView(composer)

        setContentView(root)
        updateMicUi()
    }

    private data class Quad(val icon: String, val title: String, val subtitle: String, val prompt: String)

    // ---- chat / console ---------------------------------------------------------------------

    private fun makeBubble(content: CharSequence, mine: Boolean): TextView = TextView(this).apply {
        text = content
        textSize = 14.5f
        setTextColor(if (mine) Color.WHITE else textPrimary)
        typeface = if (mine) vazirMedium else vazirRegular
        setTextIsSelectable(true)
        setLineSpacing(0f, 1.3f)
        gravity = Gravity.START
        textDirection = View.TEXT_DIRECTION_RTL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        background = getDrawable(
            if (mine) R.drawable.bg_bubble_user else R.drawable.bg_bubble_assistant
        )
        setPadding(dp(14), dp(11), dp(14), dp(11))
        maxWidth = (resources.displayMetrics.widthPixels * 0.88).toInt()
        elevation = dp(1).toFloat()
    }

    private fun bubble(content: CharSequence, mine: Boolean) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { bubble(content, mine) }
            return
        }
        val v = makeBubble(content, mine)
        log.addView(v, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = if (mine) Gravity.START else Gravity.END
            topMargin = dp(8)
        })
        v.alpha = 0f
        v.scaleX = 0.96f
        v.scaleY = 0.96f
        v.translationY = dp(8).toFloat()
        v.animate()
            .alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
            .setDuration(230).setInterpolator(DecelerateInterpolator()).start()
        scrollToBottom()
    }

    private fun scrollToBottom() {
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun setTyping(text: String?) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { setTyping(text) }
            return
        }
        if (text == null) {
            typingBubble?.let {
                log.removeView(it)
                typingBubble = null
            }
            return
        }
        val existing = typingBubble
        if (existing != null) {
            existing.text = text
        } else {
            val v = makeBubble(text, false).apply {
                setTextIsSelectable(false)
                setTextColor(secondary)
                textSize = 13.5f
                typeface = vazirMedium
            }
            log.addView(v, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.END
                topMargin = dp(8)
            })
            v.alpha = 0f
            v.animate().alpha(1f).setDuration(200).start()
            typingBubble = v
        }
        scrollToBottom()
    }

    private fun addImage(bitmap: Bitmap) {
        val iv = ImageView(this).apply {
            setImageBitmap(bitmap)
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = getDrawable(R.drawable.bg_card)
            elevation = dp(2).toFloat()
            setPadding(dp(6), dp(6), dp(6), dp(6))
            maxWidth = (resources.displayMetrics.widthPixels * 0.88).toInt()
            maxHeight = dp(520)
        }
        log.addView(iv, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.END
            topMargin = dp(8)
        })
        iv.alpha = 0f
        iv.animate().alpha(1f).setDuration(260).start()
        scrollToBottom()
    }

    private fun setStatus(text: String) {
        if (::statusText.isInitialized) statusText.text = text
    }

    private fun showWelcome() {
        bubble(
            "سلام! من کنترل لپ‌تاپ «دکتر خسته» هستم. 💻\n\n" +
                "برای شروع، در ⚙ تنظیمات آدرس رله Worker و توکن را بگذار و PC Agent را روی لپ‌تاپ اجرا کن.\n\n" +
                "نمونه دستورها:\n" +
                "• «اسکرین‌شات بگیر»\n" +
                "• «دستور df -h رو تو لپ‌تاپ اجرا کن»\n" +
                "• «برنامه Firefox رو باز کن»\n" +
                "• «ترمینال رو باز کن»\n" +
                "• «لیست ایجنت‌ها»\n" +
                "• «یه ایجنت opencode اجرا کن که تست‌ها رو چک کنه»\n\n" +
                "راهنمای کامل دستورها: /help",
            false
        )
        if (!cfg.isConfigured()) {
            bubble("⚙ هنوز اتصال لپ‌تاپ تنظیم نشده. از دکمه تنظیمات، آدرس رله و توکن Worker را وارد کن.", false)
        }
    }

    private fun newChat() {
        log.removeAllViews()
        typingBubble = null
        showWelcome()
    }

    private fun prefillInput(text: String) {
        input.setText(text)
        input.setSelection(text.length)
        input.requestFocus()
        try {
            val imm = getSystemService(InputMethodManager::class.java)
            imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
        } catch (_: Exception) {
        }
    }

    private fun hideKeyboard() {
        try {
            val imm = getSystemService(InputMethodManager::class.java)
            imm.hideSoftInputFromWindow(input.windowToken, 0)
        } catch (_: Exception) {
        }
    }

    private fun sendText(raw: String) {
        val t = raw.trim()
        if (t.isEmpty()) return
        if (t == "/settings") {
            input.setText("")
            startActivity(Intent(this, SettingsActivity::class.java))
            return
        }
        if (t == "/clear" || t == "/new") {
            input.setText("")
            newChat()
            return
        }
        if (busy) {
            Toast.makeText(this, "صبر کن، هنوز در حال اجرای دستور قبلی هستم…", Toast.LENGTH_SHORT).show()
            return
        }
        val action = PcCommands.parse(t)
        if (action.prefill != null) {
            prefillInput(action.prefill)
            return
        }
        input.setText("")
        hideKeyboard()
        if (action.type == null) {
            bubble(t, true)
            bubble(action.text ?: PcCommands.HELP, false)
            return
        }
        if (action.needsConfirm) {
            AlertDialog.Builder(this, R.style.DialogTheme)
                .setTitle(action.confirmTitle)
                .setMessage(action.confirmMessage)
                .setPositiveButton("تأیید") { _, _ ->
                    bubble(t, true)
                    executeAction(action)
                }
                .setNegativeButton("لغو") { _, _ ->
                    bubble("لغو شد.", false)
                }
                .show()
        } else {
            bubble(t, true)
            executeAction(action)
        }
    }

    private fun checkConnection(showResult: Boolean) {
        if (!cfg.isConfigured()) {
            setStatus("اتصال لپ‌تاپ تنظیم نشده")
            if (showResult) {
                bubble("⚙ اول از تنظیمات، آدرس رله Worker و توکن را وارد کن.", false)
            }
            return
        }
        if (busy && showResult) {
            Toast.makeText(this, "صبر کن، در حال اجرای دستور هستم…", Toast.LENGTH_SHORT).show()
            return
        }
        lastCheck = System.currentTimeMillis()
        setStatus("در حال بررسی اتصال لپ‌تاپ…")
        executor.execute {
            val res = PcClient.call(cfg.relayUrl, cfg.relayToken, "sysinfo", org.json.JSONObject())
            val error = res.optString("error")
            val ok = error.isBlank() && res.optBoolean("ok", true)
            mainHandler.post {
                if (ok) {
                    setStatus("متصل به لپ‌تاپ ✅")
                    if (showResult) bubble(res.optString("out").ifBlank { "اتصال برقرار است ✅" }, false)
                } else {
                    setStatus("لپ‌تاپ در دسترس نیست ❌")
                    if (showResult) bubble("❌ " + (error.ifBlank { res.optString("out").ifBlank { "پاسخی از لپ‌تاپ نرسید." } }), false)
                }
            }
        }
    }

    private fun executeAction(action: PcAction) {
        if (!cfg.isConfigured()) {
            bubble("⚙ اتصال لپ‌تاپ تنظیم نشده. از تنظیمات آدرس رله و توکن را وارد کن.", false)
            return
        }
        val type = action.type ?: return
        busy = true
        updateMicUi()
        setTyping("⏳ ${action.label.ifBlank { "در حال ارتباط با لپ‌تاپ" }}…")
        executor.execute {
            val res = PcClient.call(cfg.relayUrl, cfg.relayToken, type, action.payload)
            var bitmap: Bitmap? = null
            val image = res.optString("image")
            if (image.isNotBlank()) {
                try {
                    val bytes = Base64.decode(image, Base64.DEFAULT)
                    bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } catch (_: Exception) {
                }
            }
            mainHandler.post { finishAction(res, bitmap) }
        }
    }

    private fun finishAction(res: org.json.JSONObject, bitmap: Bitmap?) {
        setTyping(null)
        busy = false
        updateMicUi()
        val error = res.optString("error")
        val ok = error.isBlank() && res.optBoolean("ok", true)
        if (!ok) {
            setStatus("لپ‌تاپ در دسترس نیست ❌")
            bubble("❌ " + (error.ifBlank { res.optString("out").ifBlank { "انجام نشد." } }), false)
            return
        }
        setStatus("متصل به لپ‌تاپ ✅")
        if (bitmap != null) {
            addImage(bitmap)
            bubble("📸 اسکرین‌شات لپ‌تاپ ارسال شد.", false)
            return
        }
        val out = res.optString("out")
        bubble(out.ifBlank { "✅ انجام شد." }, false)
    }

    private fun updateMicUi() {
        if (!::micButton.isInitialized) return
        val (label, bgRes, color) = when {
            listening -> Triple("🎙", R.drawable.bg_circle_danger, Color.WHITE)
            busy -> Triple("…", R.drawable.bg_circle_soft, secondary)
            else -> Triple("🎤", R.drawable.bg_circle_cyan, textPrimary)
        }
        micButton.text = label
        micButton.setTextColor(color)
        micButton.background = getDrawable(bgRes)
    }

    private fun showGuide() {
        val msg = buildString {
            appendLine("۱) روی لپ‌تاپ Worker را دیپلوی کن:")
            appendLine("   Linux/macOS:  cd pc/worker && ./setup.sh")
            appendLine("   Windows:      cd pc\\worker && setup.bat")
            appendLine("۲) تنظیمات لپ‌تاپ: فایل pc/.env را از .env.example بساز و DRKHAS_URL و DRKHAS_TOKEN را بگذار، سپس:")
            appendLine("   Linux/macOS:  ./pc/run-agent-linux-macos.sh")
            appendLine("   Windows:      pc\\run-agent-windows.bat")
            appendLine("   تا پیام connected to relay صبر کن.")
            appendLine("۳) در این اپ: ⚙ تنظیمات ← آدرس رله https://<worker>.workers.dev و توکن رله TOKEN ← تست اتصال.")
            appendLine("۴) دستورها: «اسکرین‌شات بگیر»، «دستور ls رو تو لپ‌تاپ اجرا کن»، «ترمینال رو باز کن»، «لیست ایجنت‌ها»، «یه ایجنت opencode اجرا کن که ...».")
            appendLine()
            append("راهنمای کامل در README.md و پوشه docs مخزن گیت‌هاب موجود است.")
        }
        AlertDialog.Builder(this, R.style.DialogTheme)
            .setTitle("راهنمای سریع کنترل لپ‌تاپ")
            .setMessage(msg)
            .setPositiveButton("متوجه شدم", null)
            .show()
    }

    // ---- system speech recognition ----------------------------------------------------------

    private fun startListening() {
        if (listening) return
        if (busy) {
            Toast.makeText(this, "صبر کن، در حال اجرای دستور هستم…", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fa-IR")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "دستور لپ‌تاپ را بگو…")
        try {
            listening = true
            updateMicUi()
            startActivityForResult(intent, REQ_SPEECH)
        } catch (e: Exception) {
            listening = false
            updateMicUi()
            bubble("سرویس تشخیص گفتار روی گوشی پیدا نشد؛ از موتور گفتار گوگل استفاده کن یا متن بنویس.", false)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_SPEECH) {
            listening = false
            updateMicUi()
            val text = if (resultCode == RESULT_OK) {
                data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            } else null
            if (!text.isNullOrBlank()) {
                input.setText(text)
                sendText(text)
            }
        }
    }

    companion object {
        private const val REQ_SPEECH = 3001
    }
}
