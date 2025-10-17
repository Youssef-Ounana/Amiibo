package fr.ceri.amiibo.data

import io.realm.RealmObject
import io.realm.annotations.PrimaryKey

open class GameSeriesRealm(
    @PrimaryKey var key: String = "",
    var name: String = ""
) : RealmObject()
