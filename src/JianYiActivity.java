package com.jianyi.yixue.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/** Minimal launcher for the standalone Android application. */
public final class JianYiActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) { super.attachBaseContext(JianYiUi.withReadingScale(base)); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        JianYiUi.applySystemBars(this);
        JianYiHome.restore(this, state);
        if (state == null) JianYiHome.handleNavigation(this, getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        JianYiHome.handleNavigation(this, intent);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        JianYiHome.save(this, out);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == JianYiHome.CASTING_REQUEST && result == RESULT_OK) JianYiHome.receiveCastingDraft(this, data);
    }

    @Override public void onBackPressed() {
        if (!JianYiHome.onBackPressed(this)) super.onBackPressed();
    }
}
