package ir.sitophil.drkhaste.pc

import android.content.Context
import android.content.SharedPreferences

/** Persisted relay connection settings for the Dr Khaste PC Control app. */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("drkhaste_pc_cfg", Context.MODE_PRIVATE)

    var relayUrl: String
        get() = sp.getString("relayUrl", "") ?: ""
        set(v) = sp.edit().putString("relayUrl", v.trim()).apply()

    var relayToken: String
        get() = sp.getString("relayToken", "") ?: ""
        set(v) = sp.edit().putString("relayToken", v.trim()).apply()

    fun isConfigured(): Boolean = relayUrl.isNotBlank() && relayToken.isNotBlank()
}
