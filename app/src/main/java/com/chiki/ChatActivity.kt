package com.chiki

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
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

    private fun askQuestion(question: String) {
        val apiKey = ApiKeyStore.get(this)
        if (apiKey.isNullOrEmpty()) {
            chatBox.append("\n\nपहले Settings में API key डालें।")
            return
        }

        chatBox.append("\n\nआप: $question")
        chatBox.append("\nChiki: सोच रहा हूँ...")

        thread {
            val answer = GeminiClient.ask(apiKey, question)
            runOnUiThread {
                chatBox.append("\nChiki: $answer")
                speak(answer)
            }
        }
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
