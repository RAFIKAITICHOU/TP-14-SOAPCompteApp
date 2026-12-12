package ma.projet.soapclient

import ma.projet.soapclient.beans.TypeCompte
import ma.projet.soapclient.ws.Service
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class ServiceIntegrationTest {

    private val localSoapUrl = System.getProperty("soap.url", "http://localhost:8082/services/ws")

    private fun isServerUp(): Boolean {
        return try {
            val conn = URL("$localSoapUrl?wsdl").openConnection() as HttpURLConnection
            conn.connectTimeout = 1500
            conn.readTimeout = 1500
            conn.requestMethod = "GET"
            conn.responseCode == 200
        } catch (_: Exception) {
            false
        }
    }

    @Test
    fun ksoapClientShouldCommunicateWithSpringBootBackend() {
        assumeTrue("TP 13 SOAP backend is not running at $localSoapUrl", isServerUp())

        val service = Service(localSoapUrl)

        // 1. Créer un compte via KSOAP2
        val created = service.createCompte(4000.0, TypeCompte.COURANT)
        assertTrue("createCompte devrait retourner true", created)

        // 2. Récupérer la liste des comptes via KSOAP2
        val comptes = service.getComptes()
        assertTrue("La liste des comptes ne devrait pas être vide", comptes.isNotEmpty())
        val target = comptes.last()
        assertEquals(4000.0, target.solde, 0.001)
        assertEquals(TypeCompte.COURANT, target.type)

        // 3. Modifier le compte via KSOAP2
        val updated = service.updateCompte(target.id!!, 7500.25, TypeCompte.EPARGNE)
        assertTrue("updateCompte devrait retourner true", updated)

        val afterUpdate = service.getComptes().first { it.id == target.id }
        assertEquals(7500.25, afterUpdate.solde, 0.001)
        assertEquals(TypeCompte.EPARGNE, afterUpdate.type)

        // 4. Supprimer le compte via KSOAP2
        val deleted = service.deleteCompte(target.id!!)
        assertTrue("deleteCompte devrait retourner true", deleted)
    }
}
