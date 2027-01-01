package com.procrastilearn.app.e2e.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.procrastilearn.app.e2e.E2E_TIMEOUT_MS
import com.procrastilearn.app.widget.StudyWidgetReceiver
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private const val HOST_ID = 4_711
private const val POLL_INTERVAL_MS = 100L
private const val WIDGET_WIDTH_DP = 320
private const val WIDGET_HEIGHT_DP = 260
private const val WORK_MANAGER_RECEIVER = "androidx.work.impl.background.systemalarm.RescheduleReceiver"

class HostedStudyWidget(
    private val context: Context,
) : AutoCloseable {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val host = AppWidgetHost(context, HOST_ID)
    private val scenario: ActivityScenario<ComponentActivity>
    private val widgetId: Int
    private lateinit var view: View

    init {
        enableWorkManagerReceiver()
        shell("appwidget grantbind --package ${context.packageName}")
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

    fun click(text: String) =
        await("something clickable around \"$text\"") {
            var target: View? = find(text)
            while (target != null && !target.hasOnClickListeners()) target = target.parent as? View
            target?.performClick() != null
        }

    override fun close() {
        instrumentation.runOnMainSync {
            host.stopListening()
            host.deleteAppWidgetId(widgetId)
        }
        scenario.close()
        shell("appwidget revokebind --package ${context.packageName}")
    }

    // WorkManager enables this receiver on its first enqueue. About a second later Android reports a package
    // change, which reloads every hosted widget and hides a revealed translation, so get it over with first.
    private fun enableWorkManagerReceiver() {
        val receiver = ComponentName(context, WORK_MANAGER_RECEIVER)
        val enabled = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        if (context.packageManager.getComponentEnabledSetting(receiver) == enabled) return
        val reported = CountDownLatch(1)
        val listener =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) {
                    val changed = intent.getStringArrayExtra(Intent.EXTRA_CHANGED_COMPONENT_NAME_LIST)
                    if (changed?.contains(WORK_MANAGER_RECEIVER) == true) reported.countDown()
                }
            }
        val packageChanges = IntentFilter(Intent.ACTION_PACKAGE_CHANGED).apply { addDataScheme("package") }
        ContextCompat.registerReceiver(context, listener, packageChanges, ContextCompat.RECEIVER_NOT_EXPORTED)
        try {
            context.packageManager.setComponentEnabledSetting(receiver, enabled, PackageManager.DONT_KILL_APP)
            check(reported.await(E2E_TIMEOUT_MS, TimeUnit.MILLISECONDS)) { "No package change was reported" }
        } finally {
            context.unregisterReceiver(listener)
        }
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
