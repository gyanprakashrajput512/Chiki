package com.chiki

import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlin.concurrent.thread

class ChatActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GeminiClient.init(this)
        val chatBox = TextView(this)
        chatBox.textSize = 16f
        chatBox.setPadding(32, 32, 32, 32)

        val scroll = ScrollView(this)
        scroll.addView(chatBox)

        val input = EditText(this)
        input.hint = "सवाल लिखें..."

        val sendBtn = Button(this)
        sendBtn.text = "Send"

        sendBtn.setOnClickListener {
            val question = input.text.toString().trim()
            val apiKey = ApiKeyStore.get(this)

            if (question.isEmpty()) return@setOnClickListener
            if (apiKey.isNullOrEmpty()) {
                chatBox.append("\n\nपहले Settings में API key डालें।")
                return@setOnClickListener
            }

            chatBox.append("\n\nआप: $question")
            input.setText("")
            chatBox.append("\nChiki: सोच रहा हूँ...")

            thread {
                val answer = GeminiClient.ask(apiKey, question)
                runOnUiThread {
                    chatBox.append("\nChiki: $answer")
                }
            }
        }

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(24, 24, 24, 24)
        layout.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        layout.addView(input)
        layout.addView(sendBtn)

        setContentView(layout)
    }
}
