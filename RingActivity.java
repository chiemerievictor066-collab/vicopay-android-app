package com.vicopay.live;

import android.app.*;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.*;

// The blue full-screen call page shown while the phone rings.
public class RingActivity extends Activity {
    static RingActivity current;
    static String callId = "";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        current = this;
        callId = getIntent().getStringExtra("callId");
        String kind = getIntent().getStringExtra("kind");
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setBackgroundColor(Color.rgb(14, 30, 110));
        page.setPadding(48, 120, 48, 120);
        page.addView(text("VicoPay " + kind + " call", 16));
        ImageView design = new ImageView(this);
        design.setImageResource(R.drawable.call_design);
        page.addView(design, new LinearLayout.LayoutParams(-1, 0, 1));
        page.addView(text(getIntent().getStringExtra("name"), 26));
        LinearLayout row = new LinearLayout(this);
        row.addView(button("Reject", Color.rgb(220, 38, 38), "reject", kind), new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(button("Accept", Color.rgb(22, 163, 74), "accept", kind), new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(row, new LinearLayout.LayoutParams(-1, -2));
        setContentView(page);
        new Handler(Looper.getMainLooper()).postDelayed(this::finish, 45000);
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(Color.WHITE); t.setGravity(Gravity.CENTER); t.setPadding(0, 16, 0, 32);
        return t;
    }

    private Button button(String label, int color, String action, String kind) {
        Button b = new Button(this);
        b.setText(label); b.setTextColor(Color.WHITE); b.setBackgroundColor(color);
        b.setOnClickListener(v -> {
            getSystemService(NotificationManager.class).cancel(callId.hashCode());
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra("path", "incoming-call.html?call=" + Uri.encode(callId) + "&kind=" + kind + "&action=" + action));
            KeyguardManager k = getSystemService(KeyguardManager.class);
            if (k.isKeyguardLocked()) k.requestDismissKeyguard(this, null);
            finish();
        });
        return b;
    }

    @Override protected void onDestroy() { if (current == this) current = null; super.onDestroy(); }
}
