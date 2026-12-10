package com.trnqlo85.monthcalendar.widget

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.provider.CalendarContract

class CalendarContentJobService : JobService() {

    override fun onStartJob(params: JobParameters): Boolean {
        Thread {
            try {
                MonthCalendarWidgetProvider.updateAllWidgets(applicationContext)
            } finally {
                schedule(applicationContext)
                jobFinished(params, false)
            }
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        schedule(applicationContext)
        return false
    }

    companion object {
        private const val JOB_ID = 7001

        fun schedule(context: Context) {
            val jobScheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (MonthCalendarWidgetProvider.getActiveWidgetIds(context).isEmpty() ||
                WidgetPrefs.getSyncIntervalMinutes(context) == WidgetPrefs.SYNC_INTERVAL_OFF ||
                !CalendarRepository.hasCalendarPermission(context)
            ) {
                cancel(context)
                return
            }

            val jobInfo = JobInfo.Builder(
                JOB_ID,
                ComponentName(context, CalendarContentJobService::class.java)
            )
                .addTriggerContentUri(
                    JobInfo.TriggerContentUri(
                        CalendarContract.CONTENT_URI,
                        JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS
                    )
                )
                .setTriggerContentUpdateDelay(1_500L)
                .setTriggerContentMaxDelay(10_000L)
                .build()

            try {
                jobScheduler.schedule(jobInfo)
            } catch (_: Exception) {
                // Ignore if job scheduling is restricted by OEM background limits
            }
        }

        fun cancel(context: Context) {
            val jobScheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            jobScheduler.cancel(JOB_ID)
        }
    }
}
