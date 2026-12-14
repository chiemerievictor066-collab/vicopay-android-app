package com.vicopay.live;

import android.app.*;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import java.util.Map;

public class CallService extends FirebaseMessagingService {
    static final String CHANNEL = "vicopay_calls_v1";

    @Override public void onMessageReceived(RemoteMessage msg) {
        Map<String, String> d = msg.getData();
        String type = d.get("type"), callId = d.get("callId");
        if (callId == null) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if ("call_end".equals(type)) {
            nm.cancel(callId.hashCode());
            if (RingActivity.current != null && callId.equals(RingActivity.callId)) RingActivity.current.finish();
            return;
        }
        if (!"call_incoming".equals(type) || MainActivity.visible) return;   // when the app is open, the page itself rings

        NotificationChannel ch = new NotificationChannel(CHANNEL, "Incoming calls", NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.vicopay_ringtone),
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build());
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[]{0, 450, 60, 450, 60, 450, 60, 450, 360, 480, 60, 480, 60, 480, 60, 480, 3560});
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);

        String kind = "video".equals(d.get("kind")) ? "video" : "voice";
        String name = d.get("fromName") == null ? "VicoPay user" : d.get("fromName");
        String page = "incoming-call.html?call=" + Uri.encode(callId) + "&kind=" + kind;
        PendingIntent ring = PendingIntent.getActivity(this, callId.hashCode(),
                new Intent(this, RingActivity.class).putExtra("callId", callId).putExtra("name", name).putExtra("kind", kind)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.sym_call_incoming)
                .setContentTitle(name).setContentText("VicoPay " + kind + " call")
                .setCategory(Notification.CATEGORY_CALL).setOngoing(true).setOnlyAlertOnce(true)
                .setContentIntent(ring).setFullScreenIntent(ring, true).setTimeoutAfter(45000)
                .addAction(new Notification.Action.Builder(null, "Reject", answer(this, page + "&action=reject", 1)).build())
                .addAction(new Notification.Action.Builder(null, "Accept", answer(this, page + "&action=accept", 2)).build())
                .build();
        n.flags |= Notification.FLAG_INSISTENT;   // keep ringing until answered, cancelled or timed out
        nm.notify(callId.hashCode(), n);
    }

    static PendingIntent answer(android.content.Context c, String path, int code) {
        Intent i = new Intent(c, MainActivity.class).putExtra("path", path).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, path.hashCode() + code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
