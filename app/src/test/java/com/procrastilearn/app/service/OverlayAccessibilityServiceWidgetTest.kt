package com.procrastilearn.app.service

import android.content.Intent
import io.mockk.clearMocks
import io.mockk.verify
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
class OverlayAccessibilityServiceWidgetTest : OverlayAccessibilityServiceTestFixture() {
    private fun broadcast(action: String) {
        clearMocks(studyWidgetController)
        shadowOf(service.application).clearBroadcastIntents()
        service.sendBroadcast(Intent(action).setPackage(service.packageName))
        ShadowLooper.idleMainLooper()
        advanceUntilIdle()
    }

    @Test
    fun `screen off hides the widget translation`() {
        broadcast(Intent.ACTION_SCREEN_OFF)

        verify(exactly = 1) { studyWidgetController.requestHideTranslation() }
        verify(exactly = 0) { studyWidgetController.requestRefresh() }
    }

    @Test
    fun `screen on refreshes the widget`() {
        broadcast(Intent.ACTION_SCREEN_ON)

        verify(exactly = 1) { studyWidgetController.requestRefresh() }
    }

    @Test
    fun `unlocking refreshes the widget`() {
        broadcast(Intent.ACTION_USER_PRESENT)

        verify(exactly = 1) { studyWidgetController.requestRefresh() }
    }
}
