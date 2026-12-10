package com.example.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

object HttpClientProvider {
  val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(7, TimeUnit.SECONDS)
      .readTimeout(8, TimeUnit.SECONDS)
      .writeTimeout(8, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .retryOnConnectionFailure(true)
      .addInterceptor { chain ->
        val orig = chain.request()
        val builder =
          orig
            .newBuilder()
            .header(
              "User-Agent",
              "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
            )
        if (orig.header("Accept") == null) {
          builder.header("Accept", "application/json, text/html,application/xhtml+xml,*/*;q=0.8")
        }
        if (orig.header("Accept-Language") == null) {
          builder.header("Accept-Language", "en-US,en;q=0.9,ar;q=0.8")
        }
        chain.proceed(builder.build())
      }
      .build()
  }

  val downloadClient: OkHttpClient by lazy {
    client.newBuilder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()
  }
}
