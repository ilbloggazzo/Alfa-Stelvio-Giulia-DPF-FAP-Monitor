package it.stelvio.dpf;

import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.os.Build;
import java.util.ArrayList;
import static android.content.pm.PackageManager.*;

final class AlfaLook {
    static final int[] icons={R.drawable.ic_launcher_dpf,R.drawable.shield1,R.drawable.shield2,R.drawable.shield3,R.drawable.shield4,R.drawable.shield5,R.drawable.shield6,R.drawable.shield7,R.drawable.shield8,R.drawable.shield9};
    static final int[] cars={R.drawable.fap_models,R.drawable.body1,R.drawable.body2,R.drawable.body3,R.drawable.body4,R.drawable.body5,R.drawable.body6,R.drawable.body7,R.drawable.body8,R.drawable.body9};
    static Bitmap vehicle(Context context,int index,boolean giulia){
        BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=2;
        Bitmap both=BitmapFactory.decodeResource(context.getResources(),cars[index],opts);
        if(both==null)return null;
        int half=both.getHeight()/2;
        return Bitmap.createBitmap(both,0,giulia?half:0,both.getWidth(),half);
    }
    static void sync(Context context,SharedPreferences prefs){
        PackageManager pm=context.getPackageManager();
        int chosen=AlfaTheme.index(prefs);
        ArrayList<ComponentName> turnOff=new ArrayList<>();
        ComponentName turnOn=null;
        try{
            for(int i=0;i<icons.length;i++){
                ComponentName item=new ComponentName(context.getPackageName(),context.getPackageName()+".AlfaIcon"+i);
                int state=pm.getComponentEnabledSetting(item);
                boolean on=state==COMPONENT_ENABLED_STATE_ENABLED || (i==0&&state==COMPONENT_ENABLED_STATE_DEFAULT);
                if(i==chosen&&!on)turnOn=item;
                if(i!=chosen&&on)turnOff.add(item);
            }
            if(turnOn==null&&turnOff.isEmpty())return;
            if(Build.VERSION.SDK_INT>=33)Modern.apply(pm,turnOn,turnOff);
            else{
                // Publish the replacement first to keep a launchable entry if Android interrupts the switch.
                if(turnOn!=null)pm.setComponentEnabledSetting(turnOn,COMPONENT_ENABLED_STATE_ENABLED,DONT_KILL_APP);
                for(ComponentName item:turnOff)pm.setComponentEnabledSetting(item,COMPONENT_ENABLED_STATE_DISABLED,DONT_KILL_APP);
            }
        }catch(RuntimeException e){
            android.widget.Toast.makeText(context,AppLanguage.tr(prefs,"Impossibile aggiornare l’icona sulla schermata Home"),android.widget.Toast.LENGTH_LONG).show();
        }
    }
    @android.annotation.TargetApi(33)
    private static class Modern {
        static void apply(PackageManager pm,ComponentName on,ArrayList<ComponentName> off){
            ArrayList<PackageManager.ComponentEnabledSetting> changes=new ArrayList<>();
            if(on!=null)changes.add(new PackageManager.ComponentEnabledSetting(on,COMPONENT_ENABLED_STATE_ENABLED,DONT_KILL_APP));
            for(ComponentName item:off)changes.add(new PackageManager.ComponentEnabledSetting(item,COMPONENT_ENABLED_STATE_DISABLED,DONT_KILL_APP));
            pm.setComponentEnabledSettings(changes);
        }
    }
}
