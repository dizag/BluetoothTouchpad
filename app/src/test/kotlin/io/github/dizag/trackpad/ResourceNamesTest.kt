package io.github.dizag.trackpad

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A resource of the application silently takes the place of one of the magnifier that has the same name. */
class ResourceNamesTest {
    @Test
    fun theMagnifierAndTheApplicationShareNoName() {
        val application = namesIn(File("src/main/res"))
        val magnifier = namesIn(File("../magnifier/src/main/res"))
        assertTrue("string/settings" in application && "layout/activity_magnifier" in magnifier)
        assertEquals(emptySet(), application intersect magnifier)
    }

    @Test
    fun namesAreReadAsTheTypeTheyBecome() {
        val res = createTempDirectory().toFile()
        try {
            res.resolve("values-bg").mkdir()
            res.resolve("values-bg/all.xml").writeText(
                """<resources><item type="dimen" name="gap"/><string-array name="units"/><integer-array name="grams"/>
                <declare-styleable name="Pan"><attr name="depth"/><attr name="android:text"/></declare-styleable>
                </resources>""",
            )
            res.resolve("drawable").mkdir()
            res.resolve("drawable/ic_pan.xml").writeText("<vector/>")
            for (folder in listOf("", "drawable/", "values-bg/")) res.resolve("$folder.DS_Store").writeText("no resource")
            val expected = setOf("dimen/gap", "array/units", "array/grams", "styleable/Pan", "attr/depth", "drawable/ic_pan")
            assertEquals(expected, namesIn(res))
        } finally {
            res.deleteRecursively()
        }
    }

    /**
     * As "type/name", whatever the language or the size of the screen. The ids in the layouts are left out: an id only
     * names a view inside its own layout, so two views with the same one do not replace each other.
     */
    private fun namesIn(res: File): Set<String> = res.walk().filter { it.isFile && !it.isHidden }.flatMap { file ->
        val type = file.toRelativeString(res).substringBefore('/').substringBefore('-')
        if (type == "values") valuesIn(file) else listOf("$type/${file.name.substringBefore('.')}")
    }.toSet()

    private fun valuesIn(file: File): List<String> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val declared = root.elements().flatMap { listOf(it) + if (it.tagName == STYLEABLE) it.elements() else emptyList() }
        return declared.filterNot { it.getAttribute("name").startsWith("android:") }
            .map { "${typeOf(it)}/${it.getAttribute("name")}" }
    }

    private fun Element.elements() = (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }

    private fun typeOf(element: Element): String = when (val tag = element.tagName) {
        "item" -> element.getAttribute("type")
        "string-array", "integer-array" -> "array"
        STYLEABLE -> "styleable"
        else -> tag
    }

    private companion object {
        const val STYLEABLE = "declare-styleable"
    }
}
