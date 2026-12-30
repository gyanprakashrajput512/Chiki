package com.chiki

import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.content.Intent
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale
import kotlin.concurrent.thread

class ChatActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var chatBox: TextView
    private lateinit var input: EditText
    private var tts: TextToSpeech? = null
    private val speechRequest = 101

    private val wakeWords = listOf("chiki", "चिकी", "चीकी", "jarvis", "जार्विस", "जारविस")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GeminiClient.init(this)
        tts = TextToSpeech(this, this)

        chatBox = TextView(this)
        chatBox.textSize = 16f
        chatBox.setPadding(32, 32, 32, 32)

        val scroll = ScrollView(this)
        scroll.addView(chatBox)

        input = EditText(this)
        input.hint = "सवाल लिखें या माइक दबाएँ..."

        val micBtn = Button(this)
        micBtn.text = "🎤 बोलें"
        micBtn.setOnClickListener { startListening() }

        val sendBtn = Button(this)
        sendBtn.text = "Send"
        sendBtn.setOnClickListener {
            val q = input.text.toString().trim()
            if (q.isNotEmpty()) {
                input.setText("")
                askQuestion(q)
            }
        }

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.addView(micBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(sendBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(24, 24, 24, 24)
        layout.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        layout.addView(input)
        layout.addView(row)

        setContentView(layout)
    }

    private fun reply(text: String) {
        chatBox.append("\nChiki: $text")
        speak(text)
    }

    private fun askQuestion(raw: String) {
        val question = stripWake(raw)
        chatBox.append("\n\nआप: $raw")

        if (question.isEmpty()) {
            reply("जी बोलिए, मैं सुन रही हूँ।")
            return
        }

        if (handleDeviceCommand(question)) return

        val apiKey = ApiKeyStore.get(this)
        if (apiKey.isNullOrEmpty()) {
            reply("पहले Settings में API key डालें।")
            return
        }

        chatBox.append("\nChiki: सोच रहा हूँ...")

        thread {
            val answer = GeminiClient.ask(apiKey, question)
            runOnUiThread {
                reply(answer)
            }
        }
    }

    // "Chiki" या "जार्विस" से शुरू हो तो वो शब्द हटा दें
    private fun stripWake(s: String): String {
        val trimmed = s.trim()
        val lower = trimmed.lowercase()
        for (w in wakeWords) {
            if (lower.startsWith(w)) {
                return trimmed.substring(w.length).trim().trimStart(',', '।', '.', '!')
            }
        }
        return trimmed
    }

    // फ़ोन के काम: back, home, recents। काम हुआ तो true लौटाएँ।
    private fun handleDeviceCommand(q: String): Boolean {
        val c = q.lowercase()
        val isBack = listOf("back karo", "back jao", "वापस जाओ", "वापस जाओ", "पीछे जाओ").any { c.contains(it) }
        val isHome = listOf("home jao", "home karo", "होम जाओ", "होम पर जाओ", "home screen").any { c.contains(it) }
        val isRecent = listOf("recent kholo", "recents kholo", "recent apps", "हाल में चली ऐप्स").any { c.contains(it) }

        if (!isBack && !isHome && !isRecent) return false

        val service = JarvisAccessibilityService.instance
        if (service == null) {
            reply("यह काम करने के लिए पहले Screen control चालू करें।")
            return true
        }

        if (isBack) {
            service.goBack()
            reply("ठीक है, वापस जा रही हूँ।")
        } else if (isHome) {
            service.goHome()
            reply("ठीक है, होम स्क्रीन पर जा रही हूँ।")
        } else {
            service.openRecents()
            reply("ठीक है, हाल में चली ऐप्स खोल रही हूँ।")
        }
        return true
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "बोलिए...")
        try {
            startActivityForResult(intent, speechRequest)
        } catch (e: Exception) {
            chatBox.append("\n\nइस फ़ोन पर बोलने वाली सुविधा नहीं मिली।")
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == speechRequest && resultCode == RESULT_OK && data != null) {
            val spoken = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                askQuestion(spoken)
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("hi", "IN"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US)
            }
        }
    }

    private fun speak(text: String) {
        val clean = text.replace(Regex("[*#]"), "")
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "chiki")
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
