package tripplaner.itinerary

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runDesktopComposeUiTest
import kotlin.test.Test

class TripEditorTest {
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun switchesDaysEditsAStopAndUndoesTheEdit() = runDesktopComposeUiTest {
        setContent { TripEditor() }

        onNodeWithText("宽窄巷子").assertExists()
        onNodeWithText("4 月 17 日 · 周六").performClick()
        onNodeWithText("春熙路午餐").assertExists()
        onAllNodesWithText("改时间")[1].performClick()
        onNode(hasSetTextAction()).performTextReplacement("13:00")
        onNodeWithText("应用").performClick()
        onNodeWithText("13:00").assertExists()

        onNodeWithText("4 月 16 日 · 周五").performClick()
        onNodeWithText("宽窄巷子").assertExists()
        onNodeWithText("09:30").assertExists()
        onNodeWithText("4 月 17 日 · 周六").performClick()
        onNodeWithContentDescription("撤销修改").performClick()
        onNodeWithText("12:45").assertExists()
    }
}
