package fr.ceri.amiibo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.text.Html
import android.text.Spanned
import android.util.Log
import android.view.GestureDetector
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import fr.ceri.amiibo.data.Amiibo
import fr.ceri.amiibo.data.AmiiboQuestion
import fr.ceri.amiibo.data.TypeQuestion
import fr.ceri.amiibo.databinding.ActivityGameBinding
import fr.ceri.amiibo.utils.OnSwipeTouchListener
import io.realm.Realm

class GameActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGameBinding
    private lateinit var realm: Realm
    private var currentQuestion: AmiiboQuestion? = null
    private var score = 0
    private lateinit var mediaPlayer: MediaPlayer
    private lateinit var scoreTextView: TextView


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        scoreTextView = TextView(this).apply {
            text = "Score: $score"
            setTextColor(Color.WHITE)
            textSize = 18f
            setPadding(16, 0, 16, 0)
        }

        binding.toolbar.addView(scoreTextView)



        // Realm & musique
        realm = Realm.getDefaultInstance()
        mediaPlayer = MediaPlayer.create(this, R.raw.music) // music.mp3 dans res/raw
        mediaPlayer.isLooping = true
        mediaPlayer.start()

        // Gestion swipe
        OnSwipeTouchListener(
            mainView = binding.layoutGame,
            gestureDetector = GestureDetector(
                this,
                OnSwipeTouchListener.GestureListener(this)
            )
        )

        // Récepteurs écran
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenReceiver, filter)

        // Écouteur commun
        val listener = View.OnClickListener { view ->
            val text = (view as TextView).text.toString()
            if (text == currentQuestion?.bonneRéponse) {
                score += 2
                Toast.makeText(this, "Bonne réponse !", Toast.LENGTH_SHORT).show()
            } else {
                score -= 2
                Toast.makeText(this, "Mauvaise réponse", Toast.LENGTH_SHORT).show()
            }
            loadNewQuestion(currentQuestion?.typeQuestion ?: TypeQuestion.NOM)

        }

        binding.option1.setOnClickListener(listener)
        binding.option2.setOnClickListener(listener)
        binding.option3.setOnClickListener(listener)


        loadNewQuestion(TypeQuestion.NOM)
    }

    fun loadNewQuestion(type: TypeQuestion) {



        val realmAmiibos = realm.where(Amiibo::class.java).findAll()

        if (realmAmiibos.size < 3) return

        val amiibos = realm.copyFromRealm(realmAmiibos)
        Log.d("DEBUG", "Amiibos récupéres pour quiz : ${amiibos.size}")
        if (amiibos.isEmpty()) {
            Toast.makeText(this, "Aucun amiibo ", Toast.LENGTH_SHORT).show()
            return
        }

        val correct = amiibos.random()
        val options = mutableSetOf<String>()

        val answer = if (type == TypeQuestion.NOM) correct.name else correct.gameSeries
        options.add(answer)

        while (options.size < 3) {
            val other = amiibos.random()
            val value = if (type == TypeQuestion.NOM) other.name else other.gameSeries
            options.add(value)
        }


        // Création de la question
        currentQuestion = AmiiboQuestion(
            imageUrl = correct.image,
            propositions = options.shuffled(),
            bonneRéponse = answer,
            typeQuestion = type
        )

        // Affichage
        runOnUiThread {
            val questionText = when (type) {
                TypeQuestion.NOM -> getString(R.string.question_nom)
                TypeQuestion.GAMESERIE -> getString(R.string.question_game_serie)
            }
            binding.questionText.text = questionText
            Glide.with(this).load(currentQuestion!!.imageUrl).into(binding.imageAmiibo)

            binding.option1.text = currentQuestion!!.propositions[0]
            binding.option2.text = currentQuestion!!.propositions[1]
            binding.option3.text = currentQuestion!!.propositions[2]

            invalidateOptionsMenu()
        }
    }



    fun updateScore(value: Int) {
        score += value
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater

            .inflate(R.menu.menu_game, menu)
        updateScoreColor(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_reset -> {
                score = 0
                Toast.makeText(this, "Score réinitialisé", Toast.LENGTH_SHORT).show()
                invalidateOptionsMenu()
                true
            }
            R.id.menu_back -> {
                finish() // Ferme l'activité et retourne à MainActivity
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        updateScoreColor(menu)
        return super.onPrepareOptionsMenu(menu)
    }

    private fun updateScoreColor(menu: Menu?) {
        val color = when {
            score > 0 -> Color.GREEN
            score == 0 -> Color.BLACK
            else -> Color.RED
        }
        scoreTextView.text = "Score: $score"
        scoreTextView.setTextColor(color)

    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> mediaPlayer.pause()
                Intent.ACTION_USER_PRESENT -> mediaPlayer.start()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(screenReceiver)
        mediaPlayer.release()
        realm.close()
    }

    fun String.parseAsHtml(): Spanned {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Html.fromHtml(this, Html.FROM_HTML_MODE_LEGACY)
        } else {
            Html.fromHtml(this)
        }
    }

    fun MenuItem.setTitleColor(color: Int) {
        val hexColor = String.format("#%06X", 0xFFFFFF and color)
        val html = "<font color='$hexColor'>$title</font>"
        this.title = html.parseAsHtml()
    }


}


