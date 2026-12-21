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
    val role: String? = null,
    val lens: String? = null,
    val interests: List<String> = emptyList(),
)

/** Reads and updates the signed-in person's own profile. Row Level Security limits it to their own row. */
class ProfileRepository(private val client: SupabaseClient) {

    suspend fun loadOwn(userId: String): Profile? =
        client.from("profiles")
            .select(Columns.list("id", "sigil_seed", "role", "lens", "interests")) {
                filter { eq("id", userId) }
            }
            .decodeSingleOrNull<Profile>()

    /** Saves the three onboarding answers. Only these columns are sent, so nothing else can change. */
    suspend fun saveOnboarding(userId: String, role: String, lens: String, interests: List<String>) {
        client.from("profiles").update({
            Profile::role setTo role
            Profile::lens setTo lens
            Profile::interests setTo interests
        }) {
            filter { eq("id", userId) }
        }
    }
}