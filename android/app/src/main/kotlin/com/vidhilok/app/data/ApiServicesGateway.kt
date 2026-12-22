package com.vidhilok.app.data

import com.vidhilok.core.network.ApiException
import com.vidhilok.core.network.VidhilokApi
import com.vidhilok.feature.home.PujaService
import com.vidhilok.feature.home.ServicesGateway
import com.vidhilok.feature.home.ServicesState
import java.io.IOException

/** Loads the public price list from our server. */
class ApiServicesGateway(private val api: VidhilokApi) : ServicesGateway {
    override suspend fun services(tier: String): ServicesState = try {
        val list = api.services(tier).services.map {
            PujaService(
                id = it.id,
                kind = it.kind,
                nameMai = it.name.mai,
                nameHi = it.name.hi,
                nameEn = it.name.en,
                durationMin = it.durationMin,
                size = it.size,
                dakshinaPaise = it.dakshinaPaise,
                kitPaise = it.kitPaise,
            )
        }
        ServicesState.Ready(list)
    } catch (e: ApiException) {
        if (e.code == "unknown_tier") ServicesState.NotInYourCity else ServicesState.Error
    } catch (e: IOException) {
        ServicesState.NoNetwork
    }
}
