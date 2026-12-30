package io.github.dizag.trackpad

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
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

    /** As "type/name", whatever the language or the size of the screen. */
    private fun namesIn(res: File): Set<String> = res.walk().filter { it.isFile }.flatMap { file ->
        val type = file.toRelativeString(res).substringBefore('/').substringBefore('-')
        if (type == "values") valuesIn(file) else listOf("$type/${file.name.substringBefore('.')}")
    }.toSet()

    private fun valuesIn(file: File): List<String> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val nodes = root.childNodes
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
            .map { "${it.tagName}/${it.getAttribute("name")}" }
    }
}
