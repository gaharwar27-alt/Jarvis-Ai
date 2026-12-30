package ai.jarvis.assistant

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.net.Uri
import android.widget.*
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private lateinit var log: TextView
    private lateinit var entry: EditText
    private val reqVoice = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 32, 22, 22) }
        root.setBackgroundColor(0xFF08111F.toInt())
        val title = TextView(this).apply { text = "JARVIS AI"; textSize = 30f; setTextColor(0xFF55D6FF.toInt()) }
        val subtitle = TextView(this).apply { text = "Your personal voice + chat assistant"; setTextColor(0xFFB7C7D8.toInt()) }
        log = TextView(this).apply { text = "JARVIS: Hello! Type a command or tap Voice."; textSize = 17f; setTextColor(0xFFFFFFFF.toInt()); setPadding(0,28,0,24) }
        entry = EditText(this).apply { hint = "Type a message or command"; setTextColor(-1); setHintTextColor(0xFF9AAABC.toInt()) }
        val send = Button(this).apply { text = "Send" }
        val voice = Button(this).apply { text = "🎙  Voice command" }
        val actions = Button(this).apply { text = "Open WhatsApp" }
        root.addView(title); root.addView(subtitle); root.addView(log)
        root.addView(entry); root.addView(send); root.addView(voice); root.addView(actions)
        setContentView(root)
        send.setOnClickListener { handle(entry.text.toString()); entry.setText("") }
        voice.setOnClickListener { startVoice() }
        actions.setOnClickListener { openWhatsApp() }
    }

    override fun onInit(status: Int) { if (status == TextToSpeech.SUCCESS) tts.language = Locale("en", "IN") }

    private fun startVoice() {
        try {
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
            }
            startActivityForResult(i, reqVoice)
        } catch (_: Exception) { reply("Voice recognition is not available on this phone.") }
    }

    @Deprecated("Legacy callback for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == reqVoice && resultCode == RESULT_OK) {
            val said = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            entry.setText(said); handle(said)
        }
    }

    private fun handle(raw: String) {
        val s = raw.trim()
        if (s.isEmpty()) return
        log.text = "YOU: $s"
        val lower = s.lowercase(Locale.ROOT)
        when {
            lower.startsWith("call ") -> {
                val number = s.substringAfter("call ").trim()
                if (number.matches(Regex("[+0-9*# -]{3,20}"))) {
                    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number))))
                    reply("Opening phone dialer. Please review and tap call.")
                } else reply("Please say a phone number after call.")
            }
            lower.startsWith("sms ") -> {
                val number = s.substringAfter("sms ").substringBefore(" ").trim()
                if (number.matches(Regex("[+0-9]{5,15}"))) {
                    startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")))
                    reply("Opening messages. Review and send your message.")
                } else reply("Use: SMS followed by a phone number.")
            }
            lower.contains("whatsapp") -> openWhatsApp()
            lower.startsWith("remind me") -> reply("I can help phrase the reminder, but reminders are not scheduled in this first version.")
            lower.contains("aadhaar") || lower.contains("aadhar") || lower.contains("pan card") ->
                reply("For Aadhaar or PAN, use the official UIDAI or Income Tax portal. I cannot retrieve identity documents without your secure login and consent.")
            else -> reply("I heard: $s. Basic phone actions are available: say call followed by a number, SMS followed by a number, or open WhatsApp.")
        }
    }

    private fun openWhatsApp() {
        val i = packageManager.getLaunchIntentForPackage("com.whatsapp")
        if (i != null) startActivity(i) else reply("WhatsApp is not installed.")
    }

    private fun reply(message: String) {
        log.text = "JARVIS: $message"
        if (::tts.isInitialized) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    override fun onDestroy() { if (::tts.isInitialized) { tts.stop(); tts.shutdown() }; super.onDestroy() }
}
