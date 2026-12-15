package app.teajudo.ui.components

/** "1 curtida" / "2 curtidas". Zero usa o plural, como em português. */
fun plural(n: Int, one: String, many: String) = if (n == 1) "$n $one" else "$n $many"
