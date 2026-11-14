package com.uit.vocabbuilder.data.repository

/** Nguồn thời gian được tiêm vào repository để unit test điều khiển được giờ. */
fun interface Clock {
    fun now(): Long

    companion object {
        val SYSTEM = Clock { System.currentTimeMillis() }
    }
}
