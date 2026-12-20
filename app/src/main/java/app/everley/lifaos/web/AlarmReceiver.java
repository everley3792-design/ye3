package app.everley.lifaos.web;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 鬧鐘響了就發通知。App 正開在前景時，一次性的計時提醒交給畫面裡的橫幅，不重複跳通知。 */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Alarms.ACTION.equals(intent.getAction())) return;
        String id = intent.getStringExtra("id");
        if (id == null) return;
        boolean repeat = intent.getBooleanExtra("repeat", false);
        Alarms.fired(context, id, repeat);
        if (!repeat && MainActivity.foreground) return;
        String title = intent.getStringExtra("title"), body = intent.getStringExtra("body");
        Alarms.post(context, id, title == null ? "Lifa OS" : title, body == null ? "" : body);
    }
}
