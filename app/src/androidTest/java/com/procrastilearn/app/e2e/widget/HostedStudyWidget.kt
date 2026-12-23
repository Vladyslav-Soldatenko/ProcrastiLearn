package com.procrastilearn.app.e2e.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.ParcelFileDescriptor
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.procrastilearn.app.e2e.E2E_TIMEOUT_MS
import com.procrastilearn.app.widget.StudyWidgetReceiver

private const val HOST_ID = 4_711
private const val POLL_INTERVAL_MS = 100L
private const val WIDGET_WIDTH_DP = 320
private const val WIDGET_HEIGHT_DP = 260

class HostedStudyWidget(
    private val context: Context,
) : AutoCloseable {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val host = AppWidgetHost(context, HOST_ID)
    private val scenario: ActivityScenario<ComponentActivity>
    private val widgetId: Int
    private lateinit var view: View

    init {
        shell("appwidget grantbind --package ${context.packageName} --user current")
        widgetId = host.allocateAppWidgetId()
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, StudyWidgetReceiver::class.java)
        check(manager.bindAppWidgetIdIfAllowed(widgetId, provider)) { "Could not bind the study widget" }
        scenario = ActivityScenario.launch(ComponentActivity::class.java)
        scenario.onActivity { activity ->
            host.startListening()
            view = host.createView(activity, widgetId, manager.getAppWidgetInfo(widgetId))
            val density = activity.resources.displayMetrics.density
            val content = FrameLayout(activity)
            content.addView(
                view,
                FrameLayout.LayoutParams(
                    (WIDGET_WIDTH_DP * density).toInt(),
                    (WIDGET_HEIGHT_DP * density).toInt(),
                ),
            )
            activity.setContentView(content)
        }
    }

    fun awaitText(text: String) = await("\"$text\" to be shown") { find(text) != null }

    fun awaitNoText(text: String) = await("\"$text\" to disappear") { find(text) == null }

    fun click(text: String) {
        awaitText(text)
        instrumentation.runOnMainSync {
            var target: View? = find(text)
            while (target != null && !target.hasOnClickListeners()) target = target.parent as? View
            checkNotNull(target) { "Nothing clickable around \"$text\"" }.performClick()
        }
    }

    override fun close() {
        instrumentation.runOnMainSync {
            host.stopListening()
            host.deleteAppWidgetId(widgetId)
        }
        scenario.close()
        shell("appwidget revokebind --package ${context.packageName} --user current")
    }

    private fun find(text: String): TextView? = textViews(view).firstOrNull { it.text.toString() == text }

    private fun textViews(root: View): Sequence<TextView> =
        sequence {
            if (root.visibility != View.VISIBLE) return@sequence
            if (root is TextView) yield(root)
            if (root is ViewGroup) {
                for (index in 0 until root.childCount) yieldAll(textViews(root.getChildAt(index)))
            }
        }

    private fun await(
        what: String,
        condition: () -> Boolean,
    ) {
        val deadline = System.currentTimeMillis() + E2E_TIMEOUT_MS
        var met = false
        var shown = emptyList<String>()
        while (!met && System.currentTimeMillis() < deadline) {
            instrumentation.runOnMainSync {
                met = condition()
                shown = textViews(view).map { it.text.toString() }.toList()
            }
            if (!met) Thread.sleep(POLL_INTERVAL_MS)
        }
        check(met) { "Timed out waiting for $what. The widget shows: $shown" }
    }

    private fun shell(command: String) {
        ParcelFileDescriptor
            .AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
            .use { it.readBytes() }
    }
}
