package ir.sitophil.drkhaste.pc

import org.json.JSONObject

data class PcAction(
    val type: String? = null,
    val payload: JSONObject = JSONObject(),
    val text: String? = null,
    val needsConfirm: Boolean = false,
    val confirmTitle: String = "",
    val confirmMessage: String = "",
    val label: String = "",
    val prefill: String? = null
)

/** Offline Persian/slash command parser for controlling the laptop (no LLM needed). */
object PcCommands {

    const val HELP = """💻 دستورات کنترل لپ‌تاپ

دستورات اسلش:
/help — همین راهنما
/shot — اسکرین‌شات از صفحه لپ‌تاپ
/cmd <دستور> — اجرای دستور شل روی لپ‌تاپ (با تأیید)
/open <برنامه|فایل|لینک> — باز کردن برنامه/فایل/لینک
/term [دستور] — باز کردن ترمینال گرافیکی
/agents — لیست ایجنت‌ها و ابزارها
/start <نوع> [پرامپت] — اجرای ایجنت (opencode, hermes, claude, codex, ...)
/stop <شناسه> — توقف ایجنت
/log <شناسه> — لاگ ایجنت
/sys — اطلاعات سیستم
/clear — پاک کردن صفحه

نمونه‌های فارسی:
«اسکرین‌شات بگیر»
«دستور df -h رو تو لپ‌تاپ اجرا کن»
«برنامه Firefox رو باز کن»
«ترمینال رو باز کن»
«لیست ایجنت‌ها»
«یه ایجنت opencode اجرا کن که تست‌ها رو چک کنه»
«لاگ ایجنت a1b2c3d4»"""

    private val knownKinds = listOf("opencode", "hermes", "claude", "codex", "aider", "gemini", "shell", "open-code")

    private fun normalize(input: String): String = buildString {
        for (c in input.trim()) {
            append(
                when (c) {
                    in '۰'..'۹' -> '0' + (c - '۰')
                    in '٠'..'٩' -> '0' + (c - '٠')
                    'ي' -> 'ی'
                    'ك' -> 'ک'
                    'ۀ' -> 'ه'
                    else -> c
                }
            )
        }
    }

    private fun cleanArg(s: String): String =
        s.trim().trim('"', '\'', '`', '«', '»').trim()

    private fun cleanCommand(raw: String): String {
        var c = cleanArg(raw)
        c = c.removePrefix("دستور ").removePrefix("این دستور ").removePrefix("دستورِ ").trim()
        return cleanArg(c)
    }

    private fun runAction(cmd: String): PcAction = PcAction(
        type = "run",
        payload = JSONObject().put("command", cmd),
        needsConfirm = true,
        confirmTitle = "اجرای دستور روی لپ‌تاپ",
        confirmMessage = cmd,
        label = "اجرای دستور"
    )

    private fun startAction(kind: String, prompt: String): PcAction {
        val desc = "ایجنت: $kind" + (if (prompt.isNotBlank()) "\nکار: $prompt" else "")
        return PcAction(
            type = "start_agent",
            payload = JSONObject().put("kind", kind).put("prompt", prompt),
            needsConfirm = true,
            confirmTitle = "اجرای ایجنت روی لپ‌تاپ",
            confirmMessage = desc,
            label = "اجرای ایجنت"
        )
    }

    fun parse(input: String): PcAction {
        val s = normalize(input).trim()
        if (s.isEmpty()) return PcAction(text = HELP)

        // ---- slash commands -----------------------------------------------------------------
        if (s.startsWith("/")) {
            val parts = s.split(Regex("\\s+"), limit = 2)
            val cmd = parts[0].lowercase()
            val rest = parts.getOrElse(1) { "" }.trim()
            return when (cmd) {
                "/help", "/?" -> PcAction(text = HELP)
                "/shot", "/screenshot", "/screen" -> PcAction(
                    type = "shot", label = "اسکرین‌شات"
                )
                "/sys", "/sysinfo" -> PcAction(type = "sysinfo", label = "اطلاعات سیستم")
                "/agents", "/list" -> PcAction(type = "list_agents", label = "لیست ایجنت‌ها")
                "/cmd", "/run" -> if (rest.isBlank()) PcAction(text = "مثال: /cmd df -h") else runAction(cleanArg(rest))
                "/open" -> if (rest.isBlank()) PcAction(text = "مثال: /open firefox یا /open https://example.com")
                else PcAction(type = "open_app", payload = JSONObject().put("app", cleanArg(rest)), label = "باز کردن برنامه")
                "/term", "/terminal" -> PcAction(
                    type = "open_terminal",
                    payload = JSONObject().put("command", cleanArg(rest)),
                    label = "باز کردن ترمینال"
                )
                "/start", "/startagent" -> {
                    if (rest.isBlank()) {
                        PcAction(text = "مثال: /start opencode تست‌ها را بررسی کن")
                    } else {
                        val sp = rest.split(Regex("\\s+"), limit = 2)
                        startAction(sp[0], sp.getOrElse(1) { "" }.trim())
                    }
                }
                "/stop", "/stopagent" -> if (rest.isBlank()) PcAction(text = "مثال: /stop a1b2c3d4")
                else PcAction(type = "stop_agent", payload = JSONObject().put("id", cleanArg(rest)), label = "توقف ایجنت")
                "/log" -> if (rest.isBlank()) PcAction(text = "مثال: /log a1b2c3d4")
                else PcAction(type = "agent_log", payload = JSONObject().put("id", cleanArg(rest)), label = "خواندن لاگ ایجنت")
                "/ping" -> PcAction(type = "ping", label = "تست اتصال")
                else -> PcAction(text = "دستور اسلش ناشناخته: $cmd\n\n$HELP")
            }
        }

        val text = s.replace(Regex("[؟?!.،,]+$"), "").trim()

        // ---- simple intents -----------------------------------------------------------------
        if (Regex("(اسکرین\\s*شات|اسکرین‌شات|screen\\s*shot|screenshot|عکس\\s+از\\s+صفحه|از\\s+صفحه\\s+عکس)").containsMatchIn(text)) {
            return PcAction(type = "shot", label = "اسکرین‌شات")
        }
        if (Regex("(اطلاعات\\s+سیستم|مشخصات\\s+سیستم|مشخصات\\s+لپ|اطلاعات\\s+لپ|sysinfo)").containsMatchIn(text)) {
            return PcAction(type = "sysinfo", label = "اطلاعات سیستم")
        }
        if (Regex("(لیست\\s+ایجنت|ایجنت\\s*ها|ایجنتها|چه\\s+ایجنت|ایجنت\\s+های)").containsMatchIn(text) &&
            Regex("(لیست|نشون|نشان|ببینم|چیا|چی|چه|بگو)").containsMatchIn(text)
        ) {
            return PcAction(type = "list_agents", label = "لیست ایجنت‌ها")
        }

        // ---- stop / log ---------------------------------------------------------------------
        Regex("^(?:ایجنت\\s+)?([a-zA-Z0-9_-]{4,})\\s+(?:رو\\s+|را\\s+)?(?:متوقف|استاپ|قطع)\\s*کن$")
            .matchEntire(text)?.let {
                return PcAction(type = "stop_agent", payload = JSONObject().put("id", it.groupValues[1]), label = "توقف ایجنت")
            }
        Regex("^(?:متوقف|استاپ|قطع)\\s+کن\\s+(?:ایجنت\\s+)?([a-zA-Z0-9_-]{4,})$")
            .matchEntire(text)?.let {
                return PcAction(type = "stop_agent", payload = JSONObject().put("id", it.groupValues[1]), label = "توقف ایجنت")
            }
        Regex("^(?:لاگ|گزارش|خروجی)\\s+(?:ایجنت\\s+)?([a-zA-Z0-9_-]{4,})$")
            .matchEntire(text)?.let {
                return PcAction(type = "agent_log", payload = JSONObject().put("id", it.groupValues[1]), label = "خواندن لاگ ایجنت")
            }

        // ---- start agent --------------------------------------------------------------------
        if (text.contains("ایجنت") && Regex("(اجرا|شروع|بزن|باز\\s*کن|استارت)").containsMatchIn(text)) {
            val low = text.lowercase()
            val kind = knownKinds.firstOrNull { low.contains(Regex("(^|[^a-z0-9-])${Regex.escape(it)}([^a-z0-9-]|$)")) }
                ?: Regex("ایجنت\\s+([a-zA-Z][a-zA-Z0-9_-]+)").find(text)?.groupValues?.get(1)
            if (kind != null) {
                val prompt = Regex("(?:\\sکه\\s|\\sبا\\s+پرامپت\\s+|\\sبرای\\s+)(.+)$").find(text)?.groupValues?.get(1)?.trim() ?: ""
                return startAction(kind, prompt)
            }
        }

        // ---- terminal -----------------------------------------------------------------------
        if (text.contains("ترمینال") && Regex("(باز|اجرا|بزن)").containsMatchIn(text)) {
            var cmd = ""
            Regex("(?:\\s+و\\s+|\\s+با\\s+دستور\\s+|\\s+دستور\\s+)(.+)$").find(text)?.let { m ->
                cmd = m.groupValues[1].trim()
                cmd = cmd.removeSuffix(" رو اجرا کن").removeSuffix(" اجرا کن").removeSuffix(" بزن").trim()
            }
            return PcAction(
                type = "open_terminal",
                payload = JSONObject().put("command", cleanArg(cmd)),
                label = "باز کردن ترمینال"
            )
        }

        // ---- open app / file / url ----------------------------------------------------------
        Regex("^(?:برنامه|اپ|فایل|لینک|آدرس|پوشه)\\s+(.+?)\\s*(?:رو|را)?\\s*(?:باز کن|باز کنه|اجرا کن|باز بکن)$")
            .matchEntire(text)?.let {
                return PcAction(type = "open_app", payload = JSONObject().put("app", cleanArg(it.groupValues[1])), label = "باز کردن برنامه")
            }
        Regex("^باز کن\\s+(.+)$").matchEntire(text)?.let {
            return PcAction(type = "open_app", payload = JSONObject().put("app", cleanArg(it.groupValues[1])), label = "باز کردن برنامه")
        }
        if (!text.contains("ترمینال")) {
            Regex("^(.+?)\\s+(?:رو|را)\\s+(?:باز کن|باز کنه|اجرا کن)$").matchEntire(text)?.let {
                val target = cleanArg(it.groupValues[1])
                if (target.isNotBlank() && target.length <= 80) {
                    return PcAction(type = "open_app", payload = JSONObject().put("app", target), label = "باز کردن برنامه")
                }
            }
        }

        // ---- run shell command --------------------------------------------------------------
        val runPatterns = listOf(
            Regex("^(?:دستور|کامند)\\s+(.+?)\\s*(?:رو|را)?\\s*(?:اجرا|بزن|بزنش)\\s*(?:کن|کنه)?$"),
            Regex("^(?:توی|تو|در|روی)\\s+(?:لپ\\s*تاپ|کامپیوتر|سیستم)\\s+(?:این\\s+دستور\\s+)?(?:رو\\s+)?(?:اجرا|بزن|بزنش)\\s*کن\\s*[:؛-]\\s*(.+)$"),
            Regex("^(?:توی|تو|در|روی)\\s+(?:لپ\\s*تاپ|کامپیوتر|سیستم)\\s+(?:این\\s+دستور\\s+)?(.+?)\\s*(?:رو|را)?\\s*(?:اجرا|بزن|بزنش)\\s*(?:کن|کنه)?$"),
            Regex("^(.+?)\\s+(?:رو|را)\\s+(?:توی|تو|در|روی)\\s+(?:لپ\\s*تاپ|کامپیوتر|سیستم)\\s+(?:اجرا|بزن|بزنش)\\s*(?:کن|کنه)?$"),
            Regex("^(?:اجرا کن|بزن)[: ]+(.+)$"),
            Regex("^(?:bash|sh|shell|cmd)[: ]+(.+)$")
        )
        for (p in runPatterns) {
            p.matchEntire(text)?.let { m ->
                val cmd = cleanCommand(m.groupValues[1])
                if (cmd.isNotBlank()) return runAction(cmd)
            }
        }

        return PcAction(text = "این دستور را متوجه نشدم. /help را بزن یا از کارت‌های بالا استفاده کن.")
    }
}
