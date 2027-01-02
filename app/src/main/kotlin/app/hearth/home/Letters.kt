package app.hearth.home

import app.hearth.home.ui.firelight.FireLetters

/** Which button confirms and what is printed on it, for the hints and the sentences. Hearth names its buttons by what they do: "A" confirms, "B" goes back, "X" opens the options, "Y" marks a favorite. */
class Letters(private val real: FireLetters, private val answered: Boolean) {
    /** The letter on the button that does what [name] stands for. Whoever was never asked sees the names themselves, as before. */
    fun of(name: String): String = if (!answered) name else when (name) {
        "A" -> real.confirm
        "B" -> real.back
        // with B as the confirm button X and Y change places too, see MainActivity
        "X" -> real.printed(if (real.confirmIsB) "Y" else "X")
        "Y" -> real.printed(if (real.confirmIsB) "X" else "Y")
        else -> name
    }
    /** The value of "Button layout": the letter printed on the button that confirms. */
    val confirms: String get() = real.confirm
    /** The button layout for which the button with [letter] confirms. The print stays what it is. */
    fun layout(letter: String): Boolean = real.printed(letter) == "B"

    companion object {
        fun of(s: Settings): Letters {
            val answered = s.confirmLetter.isNotBlank()
            return Letters(if (answered) FireLetters.from(s.nintendoLayout, s.confirmLetter) else FireLetters(s.nintendoLayout), answered)
        }
    }
}
