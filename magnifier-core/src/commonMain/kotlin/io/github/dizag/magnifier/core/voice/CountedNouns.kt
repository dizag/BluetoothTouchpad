package io.github.dizag.magnifier.core.voice

/**
 * A noun that recipes count.
 *
 * @property one how it is written after 1
 * @property many how it is written after 2. It is empty where the number itself would be another word: "двама души"
 */
internal class CountedNoun(val gender: Gender, val one: String, vararg val many: String)

private fun he(one: String, vararg many: String) = CountedNoun(Gender.MASCULINE, one, *many)

private fun she(one: String, vararg many: String) = CountedNoun(Gender.FEMININE, one, *many)

/** Those whose endings do not show the gender for sure. A neuter noun is not here: the other rules read it well. */
private val nounsOfRecipes = listOf(
    he("ананас", "ананаса"),
    he("артишок", "артишока"),
    he("бадем", "бадема"),
    he("бакпулвер", "бакпулвера"),
    he("банан", "банана"),
    he("белтък", "белтъка"),
    he("блат", "блата"),
    he("бульон", "бульона"),
    he("буркан", "буркана"),
    he("бут", "бута"),
    he("врат", "врата"),
    he("геврек", "геврека"),
    he("гост"),
    he("грейпфрут", "грейпфрута"),
    he("ден", "дни", "дена"),
    he("джоб", "джоба"),
    he("домат", "домата"),
    he("дроб", "дроба"),
    he("жълтък", "жълтъка"),
    he("заек", "заека"),
    he("калмар", "калмара"),
    he("карамфил", "карамфила"),
    he("картоф", "картофа"),
    he("кекс", "кекса"),
    he("колбас", "колбаса"),
    he("корен", "корена"),
    he("котлет", "котлета"),
    he("кочан", "кочана"),
    he("кренвирш", "кренвирша"),
    he("кромид", "кромида"),
    he("куб", "куба"),
    he("лимон", "лимона"),
    he("лист", "листа"),
    he("лук", "лука"),
    he("месец", "месеца"),
    he("морков", "моркова"),
    he("нар", "нара"),
    he("октопод", "октопода"),
    he("орех", "ореха"),
    he("патладжан", "патладжана"),
    he("пипер", "пипера"),
    he("пласт", "пласта"),
    he("плик", "плика"),
    he("плод", "плода"),
    he("портокал", "портокала"),
    he("праз", "праза"),
    he("пръст", "пръста"),
    he("пъпеш", "пъпеша"),
    he("път", "пъти"),
    he("ред", "реда"),
    he("резен", "резена"),
    he("салам", "салама"),
    he("сандвич", "сандвича"),
    he("слой", "слоя"),
    he("стрък", "стръка"),
    he("суджук", "суджука"),
    he("съд", "съда"),
    he("тиган", "тигана"),
    he("фъстък", "фъстъка"),
    he("хляб", "хляба"),
    he("човек"),
    he("шаран", "шарана"),
    he("шиш", "шиша"),
    he("шоколад", "шоколада"),
    she("бутилка", "бутилки"),
    she("ванилия", "ванилии"),
    she("вечер", "вечери"),
    she("вода", "води"),
    she("глава", "глави"),
    she("гъба", "гъби"),
    she("есен", "есени"),
    she("захар", "захари"),
    she("кайсия", "кайсии"),
    she("кифла", "кифли"),
    she("консерва", "консерви"),
    she("кора", "кори"),
    she("кост", "кости"),
    she("круша", "круши"),
    she("купа", "купи"),
    she("кутия", "кутии"),
    she("маруля", "марули"),
    she("маслина", "маслини"),
    she("нощ", "нощи"),
    she("персона", "персони"),
    she("песен", "песни"),
    she("пита", "пити"),
    she("питка", "питки"),
    she("праскова", "праскови"),
    she("пържола", "пържоли"),
    she("риба", "риби"),
    she("ряпа", "репи"),
    she("салата", "салати"),
    she("слива", "сливи"),
    she("смокиня", "смокини"),
    she("сол", "соли"),
    she("степен", "степени"),
    she("страна", "страни"),
    she("супа", "супи"),
    she("тава", "тави"),
    she("тенджера", "тенджери"),
    she("тиква", "тикви"),
    she("торта", "торти"),
    she("филия", "филии"),
    she("форма", "форми"),
    she("фурма", "фурми"),
    she("част", "части"),
    she("череша", "череши"),
    she("шепа", "шепи"),
    she("ягода", "ягоди"),
)

/** The units are counted too, when they are written in full. Of "супена лъжица" the noun is the last word. */
private val countedUnits = (unitNames.values + kitchenUnits.map { it.name })
    .filterNot { " в " in it.one }
    .map { CountedNoun(it.gender, it.one.substringAfterLast(" "), it.many.substringAfterLast(" ")) }

private val nouns = countedUnits + nounsOfRecipes

/** The known gender of a noun after 1. */
internal val genderOfOne: Map<String, Gender> = nouns.associate { it.one to it.gender }

/** The known gender of a noun after 2 and more. */
internal val genderOfMany: Map<String, Gender> =
    nouns.flatMap { noun -> noun.many.map { it to noun.gender } }.toMap()
