package com.angel.blocky;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Quita las notificaciones de las apps bloqueadas mientras el bloqueo está activo. */
public class NotificationBlocker extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (new Prefs(this).bloquea(sbn.getPackageName())) {
            cancelNotification(sbn.getKey());
        }
    }
}
