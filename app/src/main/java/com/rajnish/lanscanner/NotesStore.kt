package com.rajnish.lanscanner

import android.content.Context
import android.content.SharedPreferences

class NotesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("lan_scanner_notes", Context.MODE_PRIVATE)

    fun getNote(ip: String, hostname: String, mac: String): String {
        val keys = buildKeys(ip, hostname, mac)
        for (k in keys) {
            val v = prefs.getString(k, null)
            if (!v.isNullOrBlank()) return v
        }
        return ""
    }

    fun saveNote(ip: String, hostname: String, mac: String, note: String) {
        val primaryKey = buildKeys(ip, hostname, mac).first()
        prefs.edit().apply {
            if (note.isBlank()) {
                buildKeys(ip, hostname, mac).forEach { remove(it) }
            } else {
                putString(primaryKey, note.trim())
            }
        }.apply()
    }

    private fun buildKeys(ip: String, hostname: String, mac: String): List<String> {
        val list = mutableListOf<String>()
        if (mac.isNotBlank() && !mac.startsWith("Restricted") && mac != "—") {
            list.add("mac:${mac.lowercase()}")
        }
        if (hostname.isNotBlank() && hostname != "Unknown") {
            list.add("host:${hostname.lowercase()}")
        }
        list.add("ip:$ip")
        return list
    }
}
