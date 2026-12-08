package com.example.farming

import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = TokenStore.token
        val request = if (token != null) {
            original.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build()
        } else {
            original
        }
        return chain.proceed(request)
    }
}