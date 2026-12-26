
package com.pk.booking;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AlphaAnimation;
import android.widget.TextView;

public class SplashActivity extends Activity {

    private static final int SPLASH_DELAY = 2500;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_splash);

        TextView trainIcon = findViewById(R.id.trainIcon);
        TextView appTitle = findViewById(R.id.appTitle);
        TextView tagline = findViewById(R.id.tagline);

        AlphaAnimation animation =
                new AlphaAnimation(0.0f, 1.0f);

        animation.setDuration(1400);
        animation.setFillAfter(true);

        trainIcon.startAnimation(animation);
        appTitle.startAnimation(animation);
        tagline.startAnimation(animation);

        handler.postDelayed(() -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            Intent intent = new Intent(
                    SplashActivity.this,
                    MainActivity.class
            );

            startActivity(intent);
            finish();

        }, SPLASH_DELAY);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
