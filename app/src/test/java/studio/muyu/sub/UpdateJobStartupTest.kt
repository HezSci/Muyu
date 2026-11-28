package studio.muyu.sub
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
class UpdateJobStartupTest {
    @Test fun manifestDeclaresConnectivityPermission(){val f=listOf(File("src/main/AndroidManifest.xml"),File("app/src/main/AndroidManifest.xml")).first{it.isFile};val xml=DocumentBuilderFactory.newInstance().apply{isNamespaceAware=true}.newDocumentBuilder().parse(f);val ps=xml.getElementsByTagName("uses-permission");assertTrue((0 until ps.length).any{ps.item(it).attributes.getNamedItemNS("http://schemas.android.com/apk/res/android","name")?.nodeValue=="android.permission.ACCESS_NETWORK_STATE"})}
    @Test fun registrationDenialDoesNotBreakStartup(){assertFalse(optionalBackgroundJob{throw SecurityException("ACCESS_NETWORK_STATE required")});assertFalse(optionalBackgroundJob{throw IllegalStateException("job scheduler unavailable")})}
    @Test fun schedulerResultIsPreserved(){assertFalse(optionalBackgroundJob{false});assertTrue(optionalBackgroundJob{true})}
}
