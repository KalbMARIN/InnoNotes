package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.model.FolderMemberDto
import com.belonozhko.notetakingapp.domain.exceptions.ShareError
import com.belonozhko.notetakingapp.domain.exceptions.ShareException
import com.belonozhko.notetakingapp.domain.model.FolderMember
import com.belonozhko.notetakingapp.testutil.FakeSharingRemoteDataSource
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequestBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SharingRepositoryImplTest {

    private lateinit var remote: FakeSharingRemoteDataSource
    private lateinit var repository: SharingRepositoryImpl

    @BeforeTest
    fun setUp() {
        remote = FakeSharingRemoteDataSource()
        repository = SharingRepositoryImpl(remote)
    }

    /**
     * Так supabase-kt 3.0.0 превращает ответ PostgREST на `raise exception … using hint = …`
     * в исключение: поле `hint` ответа попадает в [RestException.description].
     */
    private fun serverError(hint: String?, message: String = hint ?: "error") =
        RestException(error = message, description = hint, statusCode = 400, message = message)

    private suspend fun shareError(failure: Throwable): ShareError {
        remote.failWith = failure
        return assertFailsWith<ShareException> { repository.share(1, "b@x.com") }.error
    }

    @Test
    fun `share trims email before sending`() = runTest {
        repository.share(1, "  b@x.com ")
        assertEquals("b@x.com", remote.sharedEmail)
    }

    @Test
    fun `share maps not_owner hint`() = runTest {
        assertEquals(ShareError.NOT_OWNER, shareError(serverError("not_owner")))
    }

    @Test
    fun `share maps user_not_found hint`() = runTest {
        assertEquals(ShareError.USER_NOT_FOUND, shareError(serverError("user_not_found")))
    }

    @Test
    fun `share maps cannot_share_with_self hint`() = runTest {
        assertEquals(ShareError.CANNOT_SHARE_WITH_SELF, shareError(serverError("cannot_share_with_self")))
    }

    @Test
    fun `share maps already_member hint`() = runTest {
        assertEquals(ShareError.ALREADY_MEMBER, shareError(serverError("already_member")))
    }

    @Test
    fun `share compares hint exactly, not by substring`() = runTest {
        assertEquals(ShareError.SERVER, shareError(serverError("not_owner_of_anything")))
    }

    @Test
    fun `share ignores code found only in message`() = runTest {
        assertEquals(ShareError.SERVER, shareError(serverError(hint = null, message = "user_not_found")))
    }

    @Test
    fun `share maps unknown server response to SERVER, not NETWORK`() = runTest {
        assertEquals(ShareError.SERVER, shareError(serverError("something_else")))
    }

    @Test
    fun `share maps failed http request to NETWORK`() = runTest {
        val failure = HttpRequestException("Unable to resolve host", HttpRequestBuilder())
        assertEquals(ShareError.NETWORK, shareError(failure))
    }

    @Test
    fun `share maps request timeout to NETWORK`() = runTest {
        assertEquals(ShareError.NETWORK, shareError(HttpRequestTimeoutException("https://x", 1_000)))
    }

    @Test
    fun `share maps unexpected exception to SERVER`() = runTest {
        assertEquals(ShareError.SERVER, shareError(IllegalStateException("bad json")))
    }

    @Test
    fun `share rethrows cancellation`() = runTest {
        remote.failWith = CancellationException("cancelled")
        assertFailsWith<CancellationException> { repository.share(1, "b@x.com") }
    }

    @Test
    fun `getMembers maps not_owner hint`() = runTest {
        remote.failWith = serverError("not_owner")
        val e = assertFailsWith<ShareException> { repository.getMembers(1) }
        assertEquals(ShareError.NOT_OWNER, e.error)
    }

    @Test
    fun `removeMember maps network failure`() = runTest {
        remote.failWith = HttpRequestException("offline", HttpRequestBuilder())
        val e = assertFailsWith<ShareException> { repository.removeMember(1, "u-1") }
        assertEquals(ShareError.NETWORK, e.error)
    }

    @Test
    fun `getMembers maps dto to domain`() = runTest {
        remote.members = listOf(FolderMemberDto(userId = "u-1", email = "b@x.com"))
        assertEquals(listOf(FolderMember(userId = "u-1", email = "b@x.com")), repository.getMembers(1))
    }
}
