package com.rgeovany.budgetapp.data.remote

import com.rgeovany.budgetapp.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response

/** Attaches the shared-secret bearer token the backend requires on every call. */
class AuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .addHeader("Authorization", "Bearer ${BuildConfig.BACKEND_SHARED_SECRET}")
            .build()
        return chain.proceed(request)
    }
}
