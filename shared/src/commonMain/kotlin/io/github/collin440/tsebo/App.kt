package io.github.collin440.tsebo

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException

private sealed interface Screen {
    data object Splash : Screen
    data object Contents : Screen

    data object SignIn : Screen

    data object SignUp : Screen

    data object Onboarding : Screen
    data class Section(val entry: ContentsEntry) : Screen
}

@Composable
fun App(config: SupabaseConfig) {
    TseboTheme {
        var screen by remember { mutableStateOf<Screen>(Screen.Splash) }
        var lastOpened by remember { mutableStateOf<ContentsEntry?>(null) }
        var hubsState by remember { mutableStateOf<HubsState>(HubsState.Loading) }
        var reloadCount by remember { mutableStateOf(0) }
        var splashDone by remember { mutableStateOf(false) }
        var profile by remember { mutableStateOf<Profile?>(null) }
        var profileChecked by remember { mutableStateOf(false) }

        val clientResult = remember(config) {
            if (config.isConfigured) runCatching { createTseboSupabaseClient(config) } else null
        }
        val repositoryResult = remember(clientResult) {
            clientResult?.map { HubRepository(it) }
        }
        val authRepository = remember(clientResult) {
            clientResult?.getOrNull()?.let { AuthRepository(it) }
        }
        val profileRepository = remember(clientResult) {
            clientResult?.getOrNull()?.let { ProfileRepository(it) }
        }
        val authFlow = remember(authRepository) {
            authRepository?.state ?: flowOf<AuthState>(AuthState.SignedOut)
        }
        val authState by authFlow.collectAsState(initial = AuthState.Loading)

        // Loads your own profile whenever you sign in, and forgets it when you sign out.
        // If the profile does not arrive within 6 seconds, the app carries on without it.
        LaunchedEffect(authState, profileRepository) {
            val state = authState
            if (state is AuthState.SignedIn) {
                profileChecked = false
                profile = try {
                    withTimeoutOrNull(6_000) { profileRepository?.loadOwn(state.userId) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                profileChecked = true
            } else {
                profile = null
                profileChecked = false
            }
        }
        val scope = rememberCoroutineScope()

        // Once the splash is done, route by session. Signed-in people whose profile has no lens yet
        // go to onboarding; everyone else signed in goes to Contents.
        LaunchedEffect(splashDone, authState, profileChecked, profile) {
            if (!splashDone) return@LaunchedEffect
            val onAuthScreen = screen is Screen.SignIn || screen is Screen.SignUp
            when (authState) {
                AuthState.Loading -> {
                    // If the session never resolves (for example offline), do not hang on the splash.
                    delay(5_000)
                    if (screen is Screen.Splash) screen = Screen.SignIn
                }
                AuthState.SignedOut -> {
                    if (!onAuthScreen) screen = Screen.SignIn
                }
                is AuthState.SignedIn -> {
                    if (profileChecked) {
                        val current = profile
                        val needsOnboarding = current != null && current.lens == null
                        if (needsOnboarding) {
                            if (screen !is Screen.Onboarding) screen = Screen.Onboarding
                        } else if (onAuthScreen || screen is Screen.Splash || screen is Screen.Onboarding) {
                            screen = Screen.Contents
                        }
                    }
                }
            }
        }

        // Starts immediately, so hubs load while the splash plays.
        LaunchedEffect(repositoryResult, reloadCount) {
            hubsState = HubsState.Loading
            hubsState = when {
                repositoryResult == null ->
                    HubsState.Failed("Supabase keys are missing. Add supabase.url and supabase.key to local.properties.")
                repositoryResult.isFailure ->
                    HubsState.Failed(
                        repositoryResult.exceptionOrNull()?.message ?: "Could not start the Supabase client.",
                    )
                else -> try {
                    HubsState.Loaded(repositoryResult.getOrThrow().loadHubs())
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    HubsState.Failed(e.message ?: "Could not reach the server.")
                }
            }
        }

        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                val ease = Motion.Smooth
                when {
                    initialState is Screen.Splash ->
                        (fadeIn(tween(Motion.Slow, easing = ease)) +
                                slideInVertically(tween(Motion.Slow, easing = ease)) { it / 14 }) togetherWith
                                fadeOut(tween(Motion.Standard, easing = ease))
                    targetState is Screen.Section ->
                        (fadeIn(tween(Motion.Standard, easing = ease)) +
                                slideInHorizontally(tween(Motion.Standard, easing = ease)) { it / 5 }) togetherWith
                                (fadeOut(tween(Motion.Quick, easing = ease)) +
                                        slideOutHorizontally(tween(Motion.Standard, easing = ease)) { -it / 8 })
                    else ->
                        (fadeIn(tween(Motion.Standard, easing = ease)) +
                                slideInHorizontally(tween(Motion.Standard, easing = ease)) { -it / 8 }) togetherWith
                                (fadeOut(tween(Motion.Quick, easing = ease)) +
                                        slideOutHorizontally(tween(Motion.Standard, easing = ease)) { it / 5 })
                }
            },
            label = "screens",
        ) { current ->
            when (current) {
                Screen.Splash -> SplashScreen(onFinished = { splashDone = true })
                Screen.Contents -> ContentsScreen(
                    lastOpened = lastOpened,
                    hubsState = hubsState,
                    authState = authState,
                    sigilSeed = profile?.sigilSeed,
                    lens = profile?.lens,
                    onSignOut = { scope.launch { authRepository?.signOut() } },
                    onOpen = { entry ->
                        lastOpened = entry
                        screen = Screen.Section(entry)
                    },
                    onRetry = { reloadCount++ },
                )
                Screen.SignIn -> SignInScreen(
                    onSignIn = { email, password ->
                        authRepository?.signIn(email, password)
                            ?: AuthResult.Failure("The app is not connected to Supabase. Check the keys.")
                    },
                    onGoToSignUp = { screen = Screen.SignUp },
                )
                Screen.SignUp -> SignUpScreen(
                    onSignUp = { email, password ->
                        authRepository?.signUp(email, password)
                            ?: AuthResult.Failure("The app is not connected to Supabase. Check the keys.")
                    },
                    onGoToSignIn = { screen = Screen.SignIn },
                )
                Screen.Onboarding -> OnboardingScreen(
                    hubs = (hubsState as? HubsState.Loaded)?.hubs.orEmpty(),
                    onSave = { role, lens, interests ->
                        val currentProfile = profile
                        val userId = (authState as? AuthState.SignedIn)?.userId
                        if (currentProfile == null || userId == null || profileRepository == null) {
                            "Could not save right now. Try again."
                        } else {
                            try {
                                profileRepository.saveOnboarding(userId, role, lens, interests)
                                profile = currentProfile.copy(role = role, lens = lens, interests = interests)
                                null
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                "Could not save. Check your connection and try again."
                            }
                        }
                    },
                    onSignOut = { scope.launch { authRepository?.signOut() } },
                )
                is Screen.Section -> SectionPlaceholder(current.entry, onBack = { screen = Screen.Contents })
            }
        }
    }
}