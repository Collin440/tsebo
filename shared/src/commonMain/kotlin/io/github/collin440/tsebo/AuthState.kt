package io.github.collin440.tsebo

/** What the app knows about the person's session right now. */
sealed interface AuthState {
    data object Loading : AuthState
    data class SignedIn(val userId: String) : AuthState
    data object SignedOut : AuthState
}

/** The outcome of a sign-up, sign-in or sign-out attempt, with a message that is safe to show. */
sealed interface AuthResult {
    data object Success : AuthResult
    data class Failure(val message: String) : AuthResult
}