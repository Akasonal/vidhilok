package com.vidhilok.app.data

import com.vidhilok.core.network.ApiException
import com.vidhilok.core.network.VidhilokApi
import com.vidhilok.feature.onboarding.AccountGateway
import com.vidhilok.feature.onboarding.AccountStatus
import com.vidhilok.feature.onboarding.AuthService
import java.io.IOException

/** Asks the Vidhilok server "who am I?" using the Firebase login token. */
class ApiAccountGateway(
    private val api: VidhilokApi,
    private val auth: AuthService,
) : AccountGateway {

    override suspend fun me(): AccountStatus {
        val token = auth.idToken() ?: return AccountStatus.Error("not_signed_in")
        return try {
            val me = try {
                api.me(token)
            } catch (e: ApiException) {
                // Token may have just expired: refresh once and retry.
                if (e.status != 401) throw e
                api.me(auth.idToken(forceRefresh = true) ?: throw e)
            }
            val user = me.user
            if (me.registered && user != null) {
                AccountStatus.Registered(role = user.role, status = user.status)
            } else {
                AccountStatus.NotRegistered(me.googleName)
            }
        } catch (e: ApiException) {
            AccountStatus.Error(e.code ?: "http_${e.status}")
        } catch (e: IOException) {
            AccountStatus.NoNetwork
        }
    }
}
