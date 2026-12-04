package tripplaner.planning

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runDesktopComposeUiTest
import kotlinx.coroutines.CompletableDeferred
import tripplaner.itinerary.sampleTrip
import kotlin.test.Test
import kotlin.test.assertEquals

class PlanningWorkspaceTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun failedGenerationKeepsInputAndRetryOpensEditableTrip() = runDesktopComposeUiTest {
        val firstRequest = CompletableDeferred<Unit>()
        var calls = 0
        setContent {
            PlanningWorkspace { input ->
                assertEquals("杭州", input.destination)
                assertEquals(2, input.days)
                if (++calls == 1) {
                    firstRequest.await()
                    throw PlanningFailure("生成失败，请重试。")
                }
                sampleTrip.copy(destination = input.destination, days = sampleTrip.days.take(2))
            }
        }

        onNodeWithText("生成行程").assertIsNotEnabled()
        onAllNodes(hasSetTextAction())[0].performTextReplacement("杭州")
        onNodeWithText("生成行程").performClick()
        onNodeWithText("正在生成行程…").assertExists()
        onNodeWithText("生成行程").assertIsNotEnabled()

        firstRequest.complete(Unit)
        waitUntil { onAllNodesWithText("生成失败，请重试。").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("杭州").assertExists()
        onNodeWithText("生成行程").performClick()
        onNodeWithText("杭州 · 2 日行程").assertExists()
        onNodeWithText("游客行程 · 改动不保存").assertExists()
    }
}
