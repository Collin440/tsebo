package io.github.collin440.tsebo

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String,
    @SerialName("sigil_seed") val sigilSeed: String,
)

/** Reads the signed-in person's own profile. Row Level Security only ever returns their own row. */
class ProfileRepository(private val client: SupabaseClient) {

    suspend fun loadOwn(userId: String): Profile? =
        client.from("profiles")
            .select(Columns.list("id", "sigil_seed")) {
                filter { eq("id", userId) }
            }
            .decodeSingleOrNull<Profile>()
}