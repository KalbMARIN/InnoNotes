package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.model.FolderMemberDto
import com.belonozhko.notetakingapp.domain.exceptions.ShareError
import com.belonozhko.notetakingapp.domain.exceptions.ShareException
import com.belonozhko.notetakingapp.domain.model.FolderMember
import com.belonozhko.notetakingapp.testutil.FakeSharingRemoteDataSource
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

    @Test
    fun `share trims email before sending`() = runTest {
        repository.share(1, "  b@x.com ")
        assertEquals("b@x.com", remote.sharedEmail)
    }

    @Test
    fun `share maps user_not_found`() = runTest {
        remote.failWith = RuntimeException("P0001: user_not_found")
        val e = assertFailsWith<ShareException> { repository.share(1, "b@x.com") }
        assertEquals(ShareError.USER_NOT_FOUND, e.error)
    }

    @Test
    fun `share maps already_member`() = runTest {
        remote.failWith = RuntimeException("P0001: already_member")
        val e = assertFailsWith<ShareException> { repository.share(1, "b@x.com") }
        assertEquals(ShareError.ALREADY_MEMBER, e.error)
    }

    @Test
    fun `share maps unknown failure to NETWORK`() = runTest {
        remote.failWith = RuntimeException("timeout")
        val e = assertFailsWith<ShareException> { repository.share(1, "b@x.com") }
        assertEquals(ShareError.NETWORK, e.error)
    }

    @Test
    fun `getMembers maps dto to domain`() = runTest {
        remote.members = listOf(FolderMemberDto(userId = "u-1", email = "b@x.com"))
        assertEquals(listOf(FolderMember(userId = "u-1", email = "b@x.com")), repository.getMembers(1))
    }
}
