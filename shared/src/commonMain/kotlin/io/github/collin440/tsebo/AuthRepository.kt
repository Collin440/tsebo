package io.github.collin440.tsebo

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.coroutines.cancellation.CancellationException

private enum class AuthAction { SignUp, SignIn, SignOut }

/** Wraps Supabase Auth so the screens only ever deal with AuthState and AuthResult. */
class AuthRepository(private val client: SupabaseClient) {

    /** Follows the saved session: loading at start-up, then signed in or signed out. */
    val state: Flow<AuthState> = client.auth.sessionStatus.map { status ->
        when (status) {
            is SessionStatus.Authenticated -> AuthState.SignedIn(status.session.user?.id.orEmpty())
            is SessionStatus.NotAuthenticated -> AuthState.SignedOut
            else -> AuthState.Loading
        }
    }

    suspend fun signUp(email: String, password: String): AuthResult =
        attempt(AuthAction.SignUp) {
            client.auth.signUpWith(Email) {
                this.email = email.trim()
                this.password = password
            }
        }

    suspend fun signIn(email: String, password: String): AuthResult =
        attempt(AuthAction.SignIn) {
            client.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
        }

    suspend fun signOut(): AuthResult =
        attempt(AuthAction.SignOut) { client.auth.signOut() }

    private suspend fun attempt(action: AuthAction, block: suspend () -> Unit): AuthResult =
        try {
            block()
            AuthResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AuthResult.Failure(friendlyMessage(e, action))
        }
}

private fun friendlyMessage(e: Exception, action: AuthAction): String {
    val text = e.message.orEmpty().lowercase()
    return when {
        "invalid login credentials" in text || "invalid_credentials" in text ->
            "Wrong email or password."
        "email not confirmed" in text ->
            "Confirm your email first, then sign in."
        "already registered" in text || "already exists" in text ->
            "That email can't be used for a new account. Try signing in instead."
        "password" in text && ("weak" in text || "at least" in text || "characters" in text) ->
            "That password is too short or too easy to guess. Try a longer one."
        "rate limit" in text || "too many" in text ->
            "Too many attempts. Wait a few minutes and try again."
        "email" in text && "invalid" in text ->
            "That email address doesn't look right."
        "resolve host" in text || "timeout" in text || "timed out" in text ||
                "network" in text || "failed to connect" in text ->
            "Can't reach the server. Check your connection and try again."
        else -> when (action) {
            AuthAction.SignUp -> "Could not create the account. Try again."
            AuthAction.SignIn -> "Could not sign in. Try again."
            AuthAction.SignOut -> "Could not sign out. Try again."
        }
    }
}