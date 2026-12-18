package it.stelvio.dpf;

import android.os.Bundle;
import android.view.KeyEvent;
import com.google.android.apps.auto.sdk.CarActivity;

public final class FapProjection extends CarActivity {
    private DashboardView panel;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        panel = new DashboardView(this);
        setContentView(panel);
        panel.requestFocus();
    }
    @Override public boolean onKeyDown(int code, KeyEvent event) {
        if (panel != null && panel.navigate(code)) return true;
        return super.onKeyDown(code,event);
    }
    @Override public void onStart() { super.onStart(); if(panel!=null)panel.start(); }
    @Override public void onStop() { if(panel!=null)panel.stop(); super.onStop(); }
    @Override public void onDestroy() { if(panel!=null)panel.stop(); super.onDestroy(); }
}
