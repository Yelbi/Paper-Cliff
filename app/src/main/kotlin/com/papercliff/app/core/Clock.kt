package com.papercliff.app.core

fun interface Clock { fun now(): Long }

object SystemClockSource : Clock {
    override fun now(): Long = System.currentTimeMillis()
}
