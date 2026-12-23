package com.example

import com.example.ai.FoodNutritionAnalyzer
import com.example.ui.formatFoodAnalysisErrorMessage
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.SerializationException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.UnsupportedUserLocationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

class FoodAnalysisErrorHandlingTest {

    private val analyzer = FoodNutritionAnalyzer()
    private val fallback = "Si è verificato un errore durante l'analisi della descrizione."

    private fun unknownException(message: String, cause: Throwable? = null): UnknownException =
        UnknownException::class.java
            .getConstructor(String::class.java, Throwable::class.java)
            .newInstance(message, cause)

    private fun serializationException(message: String, cause: Throwable? = null): SerializationException =
        SerializationException::class.java
            .getConstructor(String::class.java, Throwable::class.java)
            .newInstance(message, cause)

    private fun serverException(message: String, cause: Throwable? = null): ServerException =
        ServerException::class.java
            .getConstructor(String::class.java, Throwable::class.java)
            .newInstance(message, cause)

    private fun invalidApiKeyException(message: String, cause: Throwable? = null): InvalidAPIKeyException =
        InvalidAPIKeyException::class.java
            .getConstructor(String::class.java, Throwable::class.java)
            .newInstance(message, cause)

    private fun serviceDisabledException(message: String, cause: Throwable? = null): ServiceDisabledException =
        ServiceDisabledException::class.java
            .getConstructor(String::class.java, Throwable::class.java)
            .newInstance(message, cause)

    private fun unsupportedUserLocationException(): UnsupportedUserLocationException =
        UnsupportedUserLocationException::class.java
            .getConstructor()
            .newInstance()

    @Test
    fun transientFailureClassificationHandlesUnknownAndSerializationErrors() {
        assertTrue(analyzer.isTransientAiFailure(unknownException("Something unexpected happened.", IOException("reset"))))
        assertTrue(analyzer.isTransientAiFailure(serializationException("Bad JSON payload")))
        assertTrue(analyzer.isTransientAiFailure(serverException("HTTP 503 Service Unavailable")))

        assertFalse(
            analyzer.isTransientAiFailure(
                unknownException("Something unexpected happened.", IllegalStateException("App Check token invalid"))
            )
        )
        assertFalse(
            analyzer.isTransientAiFailure(
                unknownException("Something unexpected happened.", RuntimeException("HTTP 403 Forbidden"))
            )
        )
        assertFalse(analyzer.isTransientAiFailure(serverException("HTTP 400 Bad Request")))
    }

    @Test
    fun formatErrorMessageUnwrapsUnknownExceptionCause() {
        val appCheckWrapped = unknownException(
            "Something unexpected happened.",
            IllegalStateException("App Check token expired")
        )
        assertTrue(formatFoodAnalysisErrorMessage(appCheckWrapped, fallback).contains("App Check"))

        val dnsWrapped = unknownException(
            "Something unexpected happened.",
            UnknownHostException("firebasevertexai.googleapis.com")
        )
        assertEquals(
            "Problema di connessione durante l'analisi. Controlla la rete Internet e riprova.",
            formatFoodAnalysisErrorMessage(dnsWrapped, fallback)
        )

        val sslWrapped = unknownException(
            "Something unexpected happened.",
            SSLException("SSL handshake aborted")
        )
        assertTrue(formatFoodAnalysisErrorMessage(sslWrapped, fallback).contains("Connessione sicura"))

        val timeoutWrapped = unknownException(
            "Something unexpected happened.",
            SocketTimeoutException("timeout")
        )
        assertTrue(formatFoodAnalysisErrorMessage(timeoutWrapped, fallback).contains("troppo tempo"))

        val genericWrapped = unknownException(
            "Something unexpected happened.",
            IllegalStateException("Unexpected field foo")
        )
        assertEquals(
            "$fallback\nDettaglio: IllegalStateException: Unexpected field foo",
            formatFoodAnalysisErrorMessage(genericWrapped, fallback)
        )

        val noCause = unknownException("Something unexpected happened.")
        assertEquals(fallback, formatFoodAnalysisErrorMessage(noCause, fallback))
    }

    @Test
    fun formatErrorMessageTranslatesKnownFirebaseErrors() {
        assertTrue(
            formatFoodAnalysisErrorMessage(invalidApiKeyException("bad key"), fallback).contains("chiave API")
        )
        assertTrue(
            formatFoodAnalysisErrorMessage(serviceDisabledException("disabled"), fallback).contains("disabilitato")
        )
        assertTrue(
            formatFoodAnalysisErrorMessage(unsupportedUserLocationException(), fallback).contains("area geografica")
        )
    }
}
