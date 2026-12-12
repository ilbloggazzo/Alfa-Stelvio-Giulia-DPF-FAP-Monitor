package it.stelvio.dpf;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.car.app.CarAppService;
import androidx.car.app.CarContext;
import androidx.car.app.Screen;
import androidx.car.app.Session;
import androidx.car.app.model.Action;
import androidx.car.app.model.CarIcon;
import androidx.car.app.model.CarColor;
import androidx.car.app.model.ForegroundCarColorSpan;
import androidx.core.graphics.drawable.IconCompat;
import android.text.SpannableString;
import android.text.Spanned;
import androidx.car.app.model.Pane;
import androidx.car.app.model.PaneTemplate;
import androidx.car.app.model.Row;
import androidx.car.app.model.Template;
import androidx.car.app.validation.HostValidator;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;

/** Experimental projected, read-only view. Shares the phone's existing monitor service. */
public final class DpfCarService extends CarAppService {
    @NonNull @Override public HostValidator createHostValidator() {
        return new HostValidator.Builder(this)
                .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
                .build();
    }
    @NonNull @Override public Session onCreateSession() {
        return new Session() {
            @NonNull @Override public Screen onCreateScreen(@NonNull Intent intent) {
                return new DpfScreen(getCarContext());
            }
        };
    }

    private static final class DpfScreen extends Screen {
        private final SharedPreferences prefs;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private boolean visible;
        private String lastRender = "";
        private final Runnable tick = new Runnable() {
            @Override public void run() {
                if (!visible) return;
                CarDashboard current=dashboard();
                String signature = signature(current);
                if (!signature.equals(lastRender)) invalidate();
                handler.postDelayed(this, 5000);
            }
        };
        DpfScreen(@NonNull CarContext context) {
            super(context);
            prefs = context.getApplicationContext().getSharedPreferences(MonitorService.PREF,0);
            getLifecycle().addObserver((LifecycleEventObserver)(owner,event)->{
                if (event == Lifecycle.Event.ON_START) {
                    visible = true;
                    handler.removeCallbacks(tick);
                    handler.post(tick);
                } else if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_DESTROY) {
                    visible = false;
                    handler.removeCallbacks(tick);
                }
            });
        }
        private CarDashboard dashboard() {
            return new CarDashboard(prefs.getAll(),MonitorService.alive,System.currentTimeMillis());
        }
        private String signature(CarDashboard d){return String.join("\n",d.lines())+"|"+d.batteryPercent+"|"+AppLanguage.english(prefs);}
        private CarIcon batteryIcon(double pct){return new CarIcon.Builder(IconCompat.createWithBitmap(BatteryGlyph.bitmap(pct))).build();}
        private CarIcon icon(int res) {
            return new CarIcon.Builder(IconCompat.createWithResource(getCarContext(),res)).build();
        }
        private CharSequence stateText(CarDashboard d) {
            SpannableString s=new SpannableString(AppLanguage.tr(prefs,d.status()));
            CarColor c=d.state==CarDashboard.State.REGEN?CarColor.YELLOW:
                d.state==CarDashboard.State.NORMAL||d.state==CarDashboard.State.CHECKING?CarColor.GREEN:CarColor.DEFAULT;
            s.setSpan(ForegroundCarColorSpan.create(c),0,s.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            return s;
        }
        @NonNull @Override public Template onGetTemplate() {
            CarDashboard dash=dashboard();String[] d=AppLanguage.options(prefs,dash.lines());
            lastRender=signature(dash);
            // Fixed row titles and count: refresh existing pane, do not push screens.
            Pane pane=new Pane.Builder()
                .addRow(new Row.Builder().setTitle(AppLanguage.tr(prefs,"Stato FAP")).setImage(icon(R.drawable.ic_launcher_dpf),Row.IMAGE_TYPE_SMALL).addText(stateText(dash)).addText(d[1]).build())
                .addRow(new Row.Builder().setTitle(AppLanguage.tr(prefs,"Filtro antiparticolato")).setImage(icon(R.drawable.ic_car_monitor),Row.IMAGE_TYPE_SMALL).addText(d[2]).addText(d[3]).build())
                .addRow(new Row.Builder().setTitle(AppLanguage.tr(prefs,"Sensori e ciclo")).setImage(icon(R.drawable.ic_car_temp),Row.IMAGE_TYPE_SMALL).addText(d[4]+" · "+d[5]).addText(d[6]+" · "+d[7]).build())
                .addRow(new Row.Builder().setTitle(AppLanguage.tr(prefs,"Batteria auto e AdBlue")).setImage(batteryIcon(dash.batteryPercent),Row.IMAGE_TYPE_SMALL).addText(d[8]).addText(d[9]).build())
                .build();
            return new PaneTemplate.Builder(pane).setTitle(AppLanguage.tr(prefs,"Alfa Stelvio / Giulia DPF FAP")).setHeaderAction(Action.APP_ICON).build();
        }
    }
}
