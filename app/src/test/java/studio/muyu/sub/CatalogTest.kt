package studio.muyu.sub
import org.junit.Assert.*
import org.junit.Test
class CatalogTest {
 private val g=mapOf("东" to mapOf("澪" to "小澪","蓮" to "莲"),"西" to mapOf("蓮" to "阿莲"))
 @Test fun editBothSides(){val n=Catalog.edit(g,"东","蓮","蓮君","小莲");assertEquals("小莲",n.getValue("东")["蓮君"]);assertFalse("蓮" in n.getValue("东"));assertEquals("莲",g.getValue("东")["蓮"])}
 @Test fun conflicts(){assertThrows(IllegalArgumentException::class.java){Catalog.edit(g,"东","蓮","澪","小莲")};assertThrows(IllegalArgumentException::class.java){Catalog.rename(g,"东"," 西 ")}}
 @Test fun scopedDelete(){val n=Catalog.removeTerms(g,"东",setOf("澪","蓮"));assertTrue(n.getValue("东").isEmpty());assertEquals("阿莲",n.getValue("西")["蓮"])}
 @Test fun groups(){val n=Catalog.rename(g,"东"," 东方 ");assertEquals(g["东"],n["东方"]);assertFalse("东" in n);assertTrue(Catalog.removeGroups(n,setOf("东方","西")).isEmpty())}
}