package com.procrastilearn.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class StudyWidgetPlatformTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = AppWidgetManager.getInstance(context)
    private val receiver = ComponentName(context, StudyWidgetReceiver::class.java)

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `the manifest registers the receiver as a home screen widget`() {
        val info = context.packageManager.getReceiverInfo(receiver, PackageManager.GET_META_DATA)

        assertThat(info.exported).isFalse()
        assertThat(info.metaData.containsKey(AppWidgetManager.META_DATA_APPWIDGET_PROVIDER)).isTrue()
    }

    @Test
    fun `the surface lists the widgets bound to the receiver`() {
        val surface = GlanceStudyWidgetSurface(context)
        assertThat(surface.widgetIds()).isEmpty()

        shadowOf(manager).bindAppWidgetId(5, receiver)

        assertThat(surface.widgetIds()).asList().containsExactly(5)
    }

    @Test
    fun `pinning is offered only when the launcher supports it`() {
        shadowOf(manager).setRequestPinAppWidgetSupported(false)
        assertThat(context.canPinStudyWidget()).isFalse()

        shadowOf(manager).setRequestPinAppWidgetSupported(true)
        assertThat(context.canPinStudyWidget()).isTrue()
    }

    @Test
    fun `pinning asks the launcher for this widget`() {
        val spy = mockk<AppWidgetManager>(relaxed = true)
        mockkStatic(AppWidgetManager::class)
        every { AppWidgetManager.getInstance(any()) } returns spy

        context.requestStudyWidgetPin()

        verify { spy.requestPinAppWidget(receiver, null, null) }
    }

    @Test
    fun `a system update hides the translation`() {
        val controller = mockk<StudyWidgetController>(relaxed = true)
        mockkStatic("com.procrastilearn.app.widget.StudyWidgetEntryPointKt")
        every { any<Context>().studyWidgetController() } returns controller

        StudyWidgetReceiver().onUpdate(context, manager, intArrayOf())

        verify { controller.requestHideTranslation() }
    }
}
