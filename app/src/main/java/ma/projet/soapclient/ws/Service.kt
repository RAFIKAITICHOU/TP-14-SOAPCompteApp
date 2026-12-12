package ma.projet.soapclient.ws

import ma.projet.soapclient.beans.Compte
import ma.projet.soapclient.beans.TypeCompte
import org.ksoap2.SoapEnvelope
import org.ksoap2.serialization.MarshalFloat
import org.ksoap2.serialization.SoapObject
import org.ksoap2.serialization.SoapSerializationEnvelope
import org.ksoap2.transport.HttpTransportSE
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Service(
    private val url: String = DEFAULT_URL
) {
    companion object {
        // Namespace aligné avec le package com.example.demo.ws de TP 13 (BanqueWS)
        const val NAMESPACE = "http://ws.demo.example.com/"
        const val DEFAULT_URL = "http://10.0.2.2:8082/services/ws"
        private const val METHOD_GET_COMPTES = "getComptes"
        private const val METHOD_CREATE_COMPTE = "createCompte"
        private const val METHOD_UPDATE_COMPTE = "updateCompte"
        private const val METHOD_DELETE_COMPTE = "deleteCompte"
    }

    /**
     * Récupère la liste des comptes via le service SOAP.
     */
    fun getComptes(): List<Compte> {
        val request = SoapObject(NAMESPACE, METHOD_GET_COMPTES)
        val envelope = SoapSerializationEnvelope(SoapEnvelope.VER11).apply {
            dotNet = false
            setOutputSoapObject(request)
        }
        val transport = HttpTransportSE(url)
        val comptes = mutableListOf<Compte>()

        transport.call("", envelope)
        val response = envelope.bodyIn as? SoapObject ?: return comptes
        for (i in 0 until response.propertyCount) {
            val property = response.getProperty(i)
            if (property is SoapObject) {
                val compte = Compte(
                    id = property.getPropertySafelyAsString("id").toLongOrNull(),
                    solde = property.getPropertySafelyAsString("solde").toDoubleOrNull() ?: 0.0,
                    dateCreation = parseDate(property.getPropertySafelyAsString("dateCreation")),
                    type = parseTypeCompte(property.getPropertySafelyAsString("type"))
                )
                comptes.add(compte)
            }
        }
        return comptes
    }

    /**
     * Crée un nouveau compte via le service SOAP.
     * @param solde Solde initial du compte.
     * @param type Type du compte (COURANT ou EPARGNE).
     */
    fun createCompte(solde: Double, type: TypeCompte): Boolean {
        val request = SoapObject(NAMESPACE, METHOD_CREATE_COMPTE).apply {
            addProperty("solde", solde)
            addProperty("type", type.name)
        }
        val envelope = SoapSerializationEnvelope(SoapEnvelope.VER11).apply {
            dotNet = false
            setOutputSoapObject(request)
        }
        MarshalFloat().register(envelope)
        val transport = HttpTransportSE(url)

        return try {
            transport.call("", envelope)
            envelope.response != null
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Met à jour un compte existant via le service SOAP.
     * @param id Identifiant du compte à modifier.
     * @param solde Nouveau solde du compte.
     * @param type Nouveau type du compte (COURANT ou EPARGNE).
     */
    fun updateCompte(id: Long, solde: Double, type: TypeCompte): Boolean {
        val request = SoapObject(NAMESPACE, METHOD_UPDATE_COMPTE).apply {
            addProperty("id", id)
            addProperty("solde", solde)
            addProperty("type", type.name)
        }
        val envelope = SoapSerializationEnvelope(SoapEnvelope.VER11).apply {
            dotNet = false
            setOutputSoapObject(request)
        }
        MarshalFloat().register(envelope)
        val transport = HttpTransportSE(url)

        return try {
            transport.call("", envelope)
            envelope.response != null
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Supprime un compte en fonction de son ID via le service SOAP.
     * @param id Identifiant du compte à supprimer.
     */
    fun deleteCompte(id: Long): Boolean {
        val request = SoapObject(NAMESPACE, METHOD_DELETE_COMPTE).apply {
            addProperty("id", id)
        }
        val envelope = SoapSerializationEnvelope(SoapEnvelope.VER11).apply {
            dotNet = false
            setOutputSoapObject(request)
        }
        val transport = HttpTransportSE(url)

        return try {
            transport.call("", envelope)
            val result = envelope.response
            when (result) {
                is Boolean -> result
                else -> result?.toString().equals("true", ignoreCase = true)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun parseDate(rawDate: String?): Date {
        if (rawDate.isNullOrBlank()) return Date()
        val datePrefix = if (rawDate.length >= 10) rawDate.substring(0, 10) else rawDate
        return try {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(datePrefix) ?: Date()
        } catch (_: Exception) {
            Date()
        }
    }

    private fun parseTypeCompte(rawType: String?): TypeCompte {
        return try {
            TypeCompte.valueOf(rawType ?: TypeCompte.COURANT.name)
        } catch (_: Exception) {
            TypeCompte.COURANT
        }
    }
}
