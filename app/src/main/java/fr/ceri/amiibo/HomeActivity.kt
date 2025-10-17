package fr.ceri.amiibo

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.widget.Button

class HomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // Récupérer le bouton
        val playButton: Button = findViewById(R.id.playButton)

        // Configurer le clic sur le bouton
        playButton.setOnClickListener {
            // Lancer l'activité du jeu lorsque l'on appuie sur "Jouer"
            val intent = Intent(this@HomeActivity, MainActivity::class.java)
            startActivity(intent)
            finish() // Fermer la page d'accueil après le lancement
        }
    }
}
