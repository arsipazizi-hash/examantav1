package com.digistudio.exammanta.security

import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

object LockdownController {

    fun enableLockdown(activity: Activity) {
        // Block screenshots, screen recording, and recent-apps thumbnail preview
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        rehideSystemBars(activity)

        // Only start LockTask on Device-Owner/whitelisted devices; skip regular Screen Pinning
        // so Android does not show the "swipe up twice to unpin" system hint to students.
        if (isDeviceOwnerLockTaskPermitted(activity) && !isInLockTaskMode(activity)) {
            runCatching {
                activity.startLockTask()
            }
        }
    }

    fun rehideSystemBars(activity: Activity) {
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    fun isDeviceOwnerLockTaskPermitted(activity: Activity): Boolean {
        val dpm = activity.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return runCatching { dpm.isLockTaskPermitted(activity.packageName) }.getOrDefault(false)
    }

    fun isInLockTaskMode(activity: Activity): Boolean {
        val am = activity.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }

    fun reassertExamForeground(activity: Activity) {
        rehideSystemBars(activity)

        // Collapse notification shade / system panels on Android < 12 where allowed
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            runCatching {
                @Suppress("DEPRECATION")
                activity.sendBroadcast(Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS))
            }
        }

        keepTaskInFront(activity)

        runCatching {
            val intent = Intent(activity, activity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            activity.startActivity(intent)
        }

        if (isDeviceOwnerLockTaskPermitted(activity) && !isInLockTaskMode(activity)) {
            runCatching {
                activity.startLockTask()
            }
        }
    }

    fun keepTaskInFront(activity: Activity) {
        rehideSystemBars(activity)
        val am = activity.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        runCatching {
            am?.moveTaskToFront(activity.taskId, ActivityManager.MOVE_TASK_WITH_HOME)
        }
    }

    fun disableLockdown(activity: Activity) {
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        controller.show(WindowInsetsCompat.Type.systemBars())

        if (isInLockTaskMode(activity)) {
            runCatching {
                activity.stopLockTask()
            }
        }
    }
}

