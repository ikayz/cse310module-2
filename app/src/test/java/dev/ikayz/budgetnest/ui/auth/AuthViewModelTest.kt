package dev.ikayz.budgetnest.ui.auth

import dev.ikayz.budgetnest.data.remote.AuthRepository
import dev.ikayz.budgetnest.data.remote.AuthUser
import dev.ikayz.budgetnest.testutil.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AuthViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var fakeAuthRepository: FakeAuthRepository
    private lateinit var viewModel: AuthViewModel

    @Before
    fun setUp() {
        fakeAuthRepository = FakeAuthRepository()
        viewModel = AuthViewModel(fakeAuthRepository)
    }

    @Test
    fun submit_withInvalidEmailAndBlankPassword_setsFieldErrors() {
        viewModel.onEmailChange("not-an-email")
        viewModel.onPasswordChange("")
        viewModel.submit()

        assertNotNull(viewModel.uiState.value.emailError)
        assertNotNull(viewModel.uiState.value.passwordError)
        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    @Test
    fun submit_inSignUpMode_rejectsShortPassword() {
        viewModel.onToggleAuthMode()
        viewModel.onEmailChange("user@example.com")
        viewModel.onPasswordChange("123")
        viewModel.submit()

        assertTrue(viewModel.uiState.value.isSignUpMode)
        assertNull(viewModel.uiState.value.emailError)
        assertNotNull(viewModel.uiState.value.passwordError)
    }

    @Test
    fun submit_inSignInMode_callsRepositoryAndSurfacesFailure() = runTest {
        fakeAuthRepository.nextResult = Result.failure(IllegalStateException("Invalid credentials"))

        viewModel.onEmailChange("user@example.com")
        viewModel.onPasswordChange("secret123")
        viewModel.submit()

        assertEquals("Invalid credentials", viewModel.uiState.value.authError)
        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    @Test
    fun submit_inSignUpMode_succeedsAndClearsSubmitting() = runTest {
        fakeAuthRepository.nextResult = Result.success(AuthUser(uid = "uid-1", email = "new@example.com"))

        viewModel.onToggleAuthMode()
        viewModel.onEmailChange("new@example.com")
        viewModel.onPasswordChange("secret123")
        viewModel.submit()

        assertNull(viewModel.uiState.value.authError)
        assertFalse(viewModel.uiState.value.isSubmitting)
        assertEquals("new@example.com", fakeAuthRepository.lastEmail)
    }
}

private class FakeAuthRepository : AuthRepository {
    private val userFlow = MutableStateFlow<AuthUser?>(null)
    override val currentUser: Flow<AuthUser?> = userFlow

    var nextResult: Result<AuthUser> = Result.success(AuthUser("uid-1", "test@example.com"))
    var lastEmail: String? = null

    override suspend fun signIn(email: String, password: String): Result<AuthUser> {
        lastEmail = email
        return nextResult.onSuccess { userFlow.value = it }
    }

    override suspend fun signUp(email: String, password: String): Result<AuthUser> {
        lastEmail = email
        return nextResult.onSuccess { userFlow.value = it }
    }

    override fun signOut() {
        userFlow.value = null
    }
}
