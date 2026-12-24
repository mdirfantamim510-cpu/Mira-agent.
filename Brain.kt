package com.mira.agent

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class Brain(private val context: Context) {

    private val controller = DeviceController(context)
    private val prefs = context.getSharedPreferences("MiraPrefs", Context.MODE_PRIVATE)

    suspend fun processCommand(rawCommand: String) {
        val cmd = rawCommand.lowercase().trim()
        val apiKey = prefs.getString("GEMINI_API_KEY", "") ?: ""

        if (apiKey.isNotBlank()) {
            val aiAction = askGemini(apiKey, cmd)
            if (aiAction != null) {
                executeLocalCommand(aiAction)
                return
            }
        }
        executeLocalCommand(cmd)
    }

    private fun executeLocalCommand(cmd: String) {
        val acc = AgentAccessibilityService.instance

        when {
            cmd.contains("ফ্ল্যাশ") && (cmd.contains("অন") || cmd.contains("জ্বালাও")) -> controller.setFlashlight(true)
            cmd.contains("ফ্ল্যাশ") && (cmd.contains("অফ") || cmd.contains("বন্ধ")) -> controller.setFlashlight(false)
            cmd.contains("কল রিসিভ") || cmd.contains("কল ধরো") -> controller.answerCall()
            cmd.contains("স্ক্রল নিচে") || cmd.contains("নিচে যাও") -> acc?.scroll(down = true)
            cmd.contains("স্ক্রল উপরে") || cmd.contains("উপরে যাও") -> acc?.scroll(down = false)
            cmd.contains("শাটার") -> acc?.openNotificationShutter()
            cmd.contains("ভলিউম বাড়াও") -> controller.adjustVolume(true)
            cmd.contains("ভলিউম কমাও") -> controller.adjustVolume(false)
            cmd.contains("ওয়াইফাই") -> controller.openSetting("wifi")
            cmd.contains("ব্লুটুথ") -> controller.openSetting("bluetooth")
            cmd.contains("টাইপ করো ") -> acc?.typeText(cmd.substringAfter("টাইপ করো ").trim())
            cmd.contains("প্লে করো ") -> {
                val song = cmd.substringAfter("প্লে করো ").trim()
                val targetApp = if (cmd.contains("ম্যাক্স") || cmd.contains("mx")) "mx" else null
                controller.playSong(song, targetApp)
            }
            cmd.contains("ওপেন করো") -> {
                val appName = cmd.replace("ওপেন করো", "").trim()
                controller.openAppByName(appName)
            }
        }
    }

    private suspend fun askGemini(apiKey: String, userText: String): String? = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.doOutput = true

            val prompt = """
                Convert this user request into one short Bengali command from these options only:
                "ফ্ল্যাশ অন করো", "ফ্ল্যাশ অফ করো", "কল রিসিভ", "স্ক্রল নিচে", "স্ক্রল উপরে", "শাটার", "ভলিউম বাড়াও", "ভলিউম কমাও", "ওয়াইফাই", "ব্লুটুথ", "<app_name> ওপেন করো", "টাইপ করো <text>", "প্লে করো <song_name>".
                User said: "$userText"
            """.trimIndent()

            val body = JSONObject().apply {
                put("contents", JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(
                        JSONObject().put("text", prompt)
                    ))
                ))
            }

            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
            val responseText = conn.inputStream.bufferedReader().readText()
            val json = JSONObject(responseText)
            json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text").trim()
        } catch (e: Exception) {
            null
        }
    }
}
