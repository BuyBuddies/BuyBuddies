package com.pwojtowicz.buybuddies.data.network

import retrofit2.HttpException

/** True if sending the same request again can't work. False for expired sign-ins, rate limits and server faults. */
fun HttpException.isRefusal(): Boolean = code() in 400..499 && code() !in setOf(401, 408, 429)
