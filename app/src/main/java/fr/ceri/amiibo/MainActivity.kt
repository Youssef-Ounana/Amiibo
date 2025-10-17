package fr.ceri.amiibo

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import fr.ceri.amiibo.api.ApiClient
import fr.ceri.amiibo.api.ApiService
import fr.ceri.amiibo.data.Amiibo
import fr.ceri.amiibo.data.AmiiboGame
import fr.ceri.amiibo.data.GameSeriesRealm
import fr.ceri.amiibo.databinding.ActivityMainBinding
import io.realm.Realm
import io.realm.RealmConfiguration
import kotlinx.coroutines.*
import androidx.core.content.ContextCompat


class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var apiService: ApiService
    private lateinit var realm: Realm

    private var gameSeriesList = mutableListOf<AmiiboGame>()
    private lateinit var adapter: ArrayAdapter<String>

    private var isAllSelected = false
    private var selectAllMenuItem: MenuItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ViewBinding
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        // Init Realm + Retrofit
        Realm.init(applicationContext)
        val config = RealmConfiguration.Builder()
            .deleteRealmIfMigrationNeeded() // détruit la base si structure change
            .build()
        Realm.setDefaultConfiguration(config)
        realm = Realm.getDefaultInstance()
        apiService = ApiClient.getApiService()

        // Appel API pour charger les gameseries
        loadGameSeries()
    }

    private fun loadGameSeries() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = apiService.getGameseries()
                if (response.isSuccessful) {
                    val apiList = response.body()?.amiibo ?: emptyList()

                    // Supprime les doublons API par name
                    val uniqueGames = apiList.distinctBy { it.name }

                    //  Nettoyage et ajout à la liste à afficher
                    gameSeriesList.clear()
                    gameSeriesList.addAll(uniqueGames)

                    val names = gameSeriesList.map { it.name }

                    Log.d("DEBUG", "Séries  à afficher : ${gameSeriesList.map { it.name }}")

                    withContext(Dispatchers.Main) {
                        adapter = ArrayAdapter(
                            this@MainActivity,
                            android.R.layout.simple_list_item_multiple_choice,
                            names
                        )
                        binding.listViewGameSeries.choiceMode = android.widget.ListView.CHOICE_MODE_MULTIPLE
                        binding.listViewGameSeries.adapter = adapter

                    }
                } else {
                    Log.e("API", "Erreur API: ${response.code()}")
                }
            } catch (e: Exception) {
                Log.e("API", "Exception: ${e.message}")
            }
        }
    }





    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_getamiibos, menu)
        selectAllMenuItem = menu?.findItem(R.id.menu_select_all)
        updateSelectAllIcon()
        return true
    }

    private fun updateSelectAllIcon() {
        selectAllMenuItem?.apply {
            icon = if (isAllSelected) {
                ContextCompat.getDrawable(this@MainActivity, R.drawable.baseline_remove_done_24)

            } else {
                ContextCompat.getDrawable(this@MainActivity, R.drawable.ic_select_all)
            }
            title = if (isAllSelected) {
                getString(R.string.desectioner)
            } else {
                getString(R.string.tout_s_lectionner)
            }
        }
    }


    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_select_all -> {
                val count = adapter.count
                isAllSelected = (0 until count).all { binding.listViewGameSeries.isItemChecked(it) }.not()

                for (i in 0 until count) {
                    binding.listViewGameSeries.setItemChecked(i, isAllSelected)
                }
                updateSelectAllIcon()
                true
            }

            R.id.menu_validate -> {
                val selected = mutableListOf<AmiiboGame>()
                val checkedItems = binding.listViewGameSeries.checkedItemPositions

                for (i in 0 until adapter.count) {
                    if (checkedItems.get(i)) {
                        val raw = gameSeriesList[i]
                        selected.add(AmiiboGame(raw.key, raw.name))
                    }
                }

                if (selected.size < 4) {
                    Toast.makeText(this, "Vous devez sélectionner au moins 4 gameseries", Toast.LENGTH_SHORT).show()
                } else {
                    val safeSelected = selected.map { AmiiboGame(it.key, it.name) }

                    saveToRealm(safeSelected) {
                        // Callback vide maintenant, c'est traité dans saveToRealm()
                    }
                }
                true
            }


            else -> super.onOptionsItemSelected(item)
        }
    }


    private fun saveToRealm(selected: List<AmiiboGame>, onFinished: () -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            val realm = Realm.getDefaultInstance() // Obtenez une instance dans le bon thread

            try {
                selected.forEach { game ->
                    val key = game.key
                    try {
                        val exists = realm.where(GameSeriesRealm::class.java).equalTo("key", key).findFirst()
                        if (exists != null) {
                            Log.d("SAVE", "Série $key déjà présente, on saute.")
                            return@forEach
                        }

                        val response = apiService.getAmiibosBySeries(key)
                        if (response.isSuccessful) {
                            val result = response.body()?.amiibo ?: emptyList()

                            realm.executeTransaction { transactionRealm ->
                                transactionRealm.insert(GameSeriesRealm(key, game.name))

                                for (item in result) {
                                    val amiibo = Amiibo(
                                        head = item.head,
                                        name = item.name,
                                        image = item.image,
                                        gameSeries = item.gameSeries
                                    )
                                    if (transactionRealm.where(Amiibo::class.java).equalTo("head", amiibo.head).findFirst() == null) {
                                        transactionRealm.insert(amiibo)
                                    }
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("API", "Erreur série $key : ${e.message}")
                    }
                }

                val count = realm.where(Amiibo::class.java).count().toInt()

                withContext(Dispatchers.Main) {
                    if (count < 3) {
                        Toast.makeText(this@MainActivity, "Pas assez d'amiibos pour jouer !", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this@MainActivity, "Amiibos chargés, bon jeu !", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this@MainActivity, GameActivity::class.java))
                    }
                    onFinished()
                }
            } finally {
                realm.close() // Fermez toujours l'instance Realm
            }
        }
    }




    override fun onDestroy() {
        super.onDestroy()
        realm.close()
    }
}
