package net.ninelite.android;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * Helper activity in its own process that relaunches MainActivity after a server address
 * change. Android 14 blocks alarm/background starts once the game process is gone
 * (BAL_BLOCK), but a visible activity in another process may start MainActivity again.
 */
public final class RestartActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        TextView tv = new TextView(this);
        tv.setText("Restarting 9Lite...");
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(18f);
        root.addView(tv, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER));
        setContentView(root);

        // MainActivity kills the game process shortly after starting this helper; wait a
        // moment for that to finish before starting the fresh game process.
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent i = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
            new Handler(Looper.getMainLooper()).postDelayed(
                () -> android.os.Process.killProcess(android.os.Process.myPid()), 1500);
        }, 2500);
    }
}
