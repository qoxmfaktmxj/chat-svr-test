package com.example.ktorchat.plugins

import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.statuspages.exception
import io.ktor.server.plugins.autohead.AutoHeadResponse
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respondText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException

fun Application.configureHTTP() {
    val appEnvironment = environment

    install(AutoHeadResponse)
    install(StatusPages) {
        exception<Throwable> { call, cause ->
            if (cause is CancellationException) {
                throw cause
            }

            appEnvironment.log.error("Unhandled server error", cause)
            call.respondText("Internal server error", status = HttpStatusCode.InternalServerError)
        }
    }
}
