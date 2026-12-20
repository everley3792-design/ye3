package app.everley.lifaos.web;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 重開機或 App 更新後，把存著的提醒重新排回系統。 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String a = intent == null ? null : intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) Alarms.rescheduleAll(context);
    }
}
