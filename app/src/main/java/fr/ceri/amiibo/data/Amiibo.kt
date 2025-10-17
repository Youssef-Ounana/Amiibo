package fr.ceri.amiibo.data

import io.realm.RealmObject
import io.realm.annotations.PrimaryKey

open class Amiibo(
    @PrimaryKey var head: String = "",
    var name: String = "",
    var image: String = "",
    var gameSeries: String = ""
) : RealmObject()
