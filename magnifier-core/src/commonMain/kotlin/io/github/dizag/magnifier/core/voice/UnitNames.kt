package io.github.dizag.magnifier.core.voice

/**
 * How a unit is said.
 *
 * @property alone the name for many of them with no number before it, where the unit is also read by itself
 * @property cents the hundredth of a currency
 */
internal class UnitName(
    val one: String,
    val many: String,
    val gender: Gender,
    val alone: String? = null,
    val cents: UnitName? = null,
) {
    fun of(number: Long): String = "${cardinal(number, gender)} ${if (number == 1L) one else many}"
}

internal fun masculine(one: String, many: String, alone: String? = null, cents: UnitName? = null) =
    UnitName(one, many, Gender.MASCULINE, alone, cents)

internal fun feminine(one: String, many: String) = UnitName(one, many, Gender.FEMININE)

private val stotinka = feminine("стотинка", "стотинки")
private val cent = masculine("цент", "цента")

/** The units by the way they are written. */
internal val unitNames: Map<String, UnitName> = listOf(
    masculine("процент", "процента") to listOf("%"),
    masculine("лев", "лева", cents = stotinka) to listOf("лв.", "лв"),
    UnitName("евро", "евро", Gender.NEUTER, cents = cent) to listOf("€", "евро"),
    masculine("долар", "долара", cents = cent) to listOf("$"),
    masculine("километър", "километра") to listOf("км"),
    masculine("килограм", "килограма") to listOf("кг"),
    masculine("метър", "метра") to listOf("м"),
    masculine("сантиметър", "сантиметра") to listOf("см"),
    masculine("милиметър", "милиметра") to listOf("мм"),
    feminine("година", "години") to listOf("г."),
    masculine("часа", "часа") to listOf("ч."),
    feminine("минута", "минути") to listOf("мин."),
    feminine("секунда", "секунди") to listOf("сек."),
    masculine("градус", "градуса") to listOf("°C", "°"),
    masculine("милион", "милиона") to listOf("млн."),
    masculine("милиард", "милиарда") to listOf("млрд."),
    masculine("литър", "литра") to listOf("л"),
    masculine("милилитър", "милилитра") to listOf("мл"),
    masculine("грам", "грама") to listOf("гр.", "гр"),
    masculine("милиграм", "милиграма") to listOf("мг"),
    masculine("хектар", "хектара") to listOf("ха"),
    masculine("декар", "декара") to listOf("дка"),
    masculine("квадратен метър", "квадратни метра", "квадратни метри") to
        listOf("м²", "м2", "кв. м.", "кв.м.", "кв. м", "кв.м"),
    masculine("квадратен километър", "квадратни километра", "квадратни километри") to
        listOf("км²", "км2", "кв. км", "кв.км"),
    masculine("квадратен сантиметър", "квадратни сантиметра", "квадратни сантиметри") to listOf("см²", "см2"),
    masculine("кубичен метър", "кубични метра", "кубични метри") to listOf("м³", "м3", "куб. м", "куб.м"),
    masculine("кубичен сантиметър", "кубични сантиметра", "кубични сантиметри") to listOf("см³", "см3"),
    masculine("километър в час", "километра в час", "километри в час") to listOf("км/ч", "km/h"),
    masculine("метър в секунда", "метра в секунда", "метри в секунда") to listOf("м/с", "м/сек"),
    masculine("киловат", "киловата", "киловати") to listOf("кВт", "kW"),
    masculine("киловатчас", "киловатчаса", "киловатчаса") to listOf("кВтч", "kWh"),
).flatMap { (name, spellings) -> spellings.map { it to name } }.toMap()
