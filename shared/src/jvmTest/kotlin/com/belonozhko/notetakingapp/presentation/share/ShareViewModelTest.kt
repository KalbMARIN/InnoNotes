package com.belonozhko.notetakingapp.presentation.share

import com.belonozhko.notetakingapp.domain.exceptions.ShareError
import com.belonozhko.notetakingapp.domain.exceptions.ShareException
import com.belonozhko.notetakingapp.domain.model.FolderMember
import com.belonozhko.notetakingapp.domain.usecase.folder.SyncFoldersUseCase
import com.belonozhko.notetakingapp.domain.usecase.sharing.GetFolderMembersUseCase
import com.belonozhko.notetakingapp.domain.usecase.sharing.RemoveFolderMemberUseCase
import com.belonozhko.notetakingapp.domain.usecase.sharing.ShareFolderUseCase
import com.belonozhko.notetakingapp.testutil.FakeFolderRepository
import com.belonozhko.notetakingapp.testutil.FakeSharingRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.error_refresh_failed
import notetakingapp.shared.generated.resources.share_error_already_member
import notetakingapp.shared.generated.resources.share_error_network
import notetakingapp.shared.generated.resources.share_error_not_owner
import notetakingapp.shared.generated.resources.share_error_self
import notetakingapp.shared.generated.resources.share_error_server
import notetakingapp.shared.generated.resources.share_error_user_not_found
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class ShareViewModelTest {

    private val repository = FakeSharingRepository()
    private val folderRepository = FakeFolderRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = ShareViewModel(
        shareFolderUseCase = ShareFolderUseCase(repository),
        getFolderMembersUseCase = GetFolderMembersUseCase(repository),
        removeFolderMemberUseCase = RemoveFolderMemberUseCase(repository),
        syncFoldersUseCase = SyncFoldersUseCase(folderRepository),
        folderId = 7
    )

    @Test
    fun `loads members on start`() {
        repository.members[7] = listOf(FolderMember("u2", "b@x.com"))

        val viewModel = createViewModel()

        assertEquals(listOf(FolderMember("u2", "b@x.com")), viewModel.state.value.members)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `share success clears email and reloads members`() {
        val viewModel = createViewModel()
        val callsBefore = repository.getMembersCalls
        viewModel.onEmailChange("b@x.com")

        viewModel.share()

        val state = viewModel.state.value
        assertEquals(listOf("b@x.com"), repository.sharedEmails)
        assertEquals("", state.email)
        assertEquals(listOf("b@x.com"), state.members.map { it.email })
        assertEquals(callsBefore + 1, repository.getMembersCalls)
        assertNull(state.error)
        assertFalse(state.isLoading)
    }

    @Test
    fun `share error maps to message`() {
        val expected = mapOf(
            ShareError.USER_NOT_FOUND to Res.string.share_error_user_not_found,
            ShareError.ALREADY_MEMBER to Res.string.share_error_already_member,
            ShareError.CANNOT_SHARE_WITH_SELF to Res.string.share_error_self,
            ShareError.NOT_OWNER to Res.string.share_error_not_owner,
            ShareError.NETWORK to Res.string.share_error_network,
            ShareError.SERVER to Res.string.share_error_server,
        )
        assertEquals(ShareError.entries.toSet(), expected.keys, "каждая ShareError показывается своим текстом")

        expected.forEach { (error, message) ->
            repository.shareFailWith = ShareException(error)
            val viewModel = createViewModel()
            viewModel.onEmailChange("b@x.com")

            viewModel.share()

            val state = viewModel.state.value
            assertEquals(message, state.error, "для $error")
            assertEquals("b@x.com", state.email, "email остаётся, чтобы его можно было поправить")
            assertFalse(state.isLoading)
        }
    }

    @Test
    fun `share with blank email does nothing`() {
        val viewModel = createViewModel()
        viewModel.onEmailChange("   ")

        viewModel.share()

        assertEquals(emptyList(), repository.sharedEmails)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `error is cleared after it is shown`() {
        repository.shareFailWith = ShareException(ShareError.USER_NOT_FOUND)
        val viewModel = createViewModel()
        viewModel.onEmailChange("b@x.com")
        viewModel.share()

        viewModel.onErrorShown()

        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `removeMember removes member from list`() {
        repository.members[7] = listOf(FolderMember("u2", "b@x.com"), FolderMember("u3", "c@x.com"))
        val viewModel = createViewModel()

        viewModel.removeMember("u2")

        assertEquals(listOf("u3"), viewModel.state.value.members.map { it.userId })
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `removeMember failure keeps member and shows error`() {
        repository.members[7] = listOf(FolderMember("u2", "b@x.com"))
        repository.removeFailWith = ShareException(ShareError.NETWORK)
        val viewModel = createViewModel()

        viewModel.removeMember("u2")

        assertEquals(listOf("u2"), viewModel.state.value.members.map { it.userId })
        assertEquals(Res.string.share_error_network, viewModel.state.value.error)
    }

    @Test
    fun `members load failure shows error`() {
        repository.getMembersFailWith = ShareException(ShareError.NETWORK)

        val viewModel = createViewModel()

        assertEquals(Res.string.error_refresh_failed, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `share success syncs folders so owner sees shared badge`() {
        val viewModel = createViewModel()
        viewModel.onEmailChange("b@x.com")

        viewModel.share()

        assertEquals(1, folderRepository.syncCalls)
    }

    @Test
    fun `removeMember success syncs folders`() {
        repository.members[7] = listOf(FolderMember("u2", "b@x.com"))
        val viewModel = createViewModel()

        viewModel.removeMember("u2")

        assertEquals(1, folderRepository.syncCalls)
    }

    @Test
    fun `share failure does not sync folders`() {
        repository.shareFailWith = ShareException(ShareError.USER_NOT_FOUND)
        val viewModel = createViewModel()
        viewModel.onEmailChange("b@x.com")

        viewModel.share()

        assertEquals(0, folderRepository.syncCalls)
    }

    @Test
    fun `folder sync failure after share is not shown as share error`() {
        folderRepository.syncResult = Result.failure(RuntimeException("offline"))
        val viewModel = createViewModel()
        viewModel.onEmailChange("b@x.com")

        viewModel.share()

        assertNull(viewModel.state.value.error)
        assertEquals(listOf("b@x.com"), viewModel.state.value.members.map { it.email })
    }

    @Test
    fun `members reload failure after share is not shown as share error`() {
        val viewModel = createViewModel()
        repository.getMembersFailWith = ShareException(ShareError.NETWORK)
        viewModel.onEmailChange("b@x.com")

        viewModel.share()

        assertEquals(Res.string.error_refresh_failed, viewModel.state.value.error)
        assertEquals("", viewModel.state.value.email)
    }

    @Test
    fun `email edited during request is kept after success`() {
        val gate = CompletableDeferred<Unit>()
        repository.shareGate = gate
        val viewModel = createViewModel()
        viewModel.onEmailChange("b@x.com")
        viewModel.share()

        viewModel.onEmailChange("c@x.com")
        gate.complete(Unit)

        assertEquals("c@x.com", viewModel.state.value.email)
        assertEquals(listOf("b@x.com"), repository.sharedEmails)
    }
}
