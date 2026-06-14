package com.belonozhko.notetakingapp

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform