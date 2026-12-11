package com.belonozhko.notetakingapp.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

fun provideSupabaseClient(): SupabaseClient {
    return createSupabaseClient(
        supabaseUrl = "https://ntmyvczeurxatxnpzfic.supabase.co",
        supabaseKey = "sb_publishable_3BNof5WJaEONHnpSyT7i6A_JlUQ49Qo"
    ) {
        install(Auth)
        install(Postgrest)
    }
}