package it.stelvio.dpf;
import android.app.*;
import android.content.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
final class AlfaTheme {
    static final String[] names={"Standard","Rosso Alfa","Rosso Etna","Blu Misano","Blu Montecarlo","Verde Montreal","Verde Visconti","Grigio Vesuvio","Nero Vulcano","Bianco Alfa"};
    static final int[] paint={0xffef454d,0xffcd1829,0xff941638,0xff0071b8,0xff12386d,0xff088944,0xff18483e,0xff646973,0xff191d24,0xfff2f1e9};
    static final int[] night={0xffef454d,0xffff5356,0xffff6888,0xff62bcff,0xff8caeff,0xff46dc95,0xff72c5ab,0xffafb8c6,0xff98a6bb,0xfff2f1e9};
    static final int[] day={0xffb71c2e,0xffbb1829,0xff941638,0xff006298,0xff12386d,0xff00673a,0xff18483e,0xff555963,0xff191d24,0xff5d636b};
    static String key(SharedPreferences p){return "paint_"+p.getString("model","Stelvio");}
    static int index(SharedPreferences p){
        int i=p.getInt(key(p),0);return i>=0&&i<names.length?i:0;
    }
    static int color(SharedPreferences p){return (p.getBoolean("light",false)?day:night)[index(p)];}
    static void choose(Activity a,SharedPreferences p){
        int[] selected={index(p)};
        String key=key(p);
        int[] tones=p.getBoolean("light",false)?day:night;
        int pad=(int)(16*a.getResources().getDisplayMetrics().density);
        LinearLayout body=new LinearLayout(a);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(pad,0,pad,0);
        TextView sample=new TextView(a);sample.setTextSize(18);sample.setTextColor(tones[selected[0]]);
        sample.setText(p.getString("model","Stelvio")+"  ·  "+names[selected[0]]);body.addView(sample);
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=new ImageView(a),car=new ImageView(a);
        row.addView(logo,new LinearLayout.LayoutParams(3*pad,3*pad));
        row.addView(car,new LinearLayout.LayoutParams(0,4*pad,1));body.addView(row);
        Runnable preview=()->{
            logo.setImageResource(AlfaLook.icons[selected[0]]);
            car.setImageBitmap(AlfaLook.vehicle(a,selected[0],"Giulia".equals(p.getString("model","Stelvio"))));
        };
        preview.run();
        ProgressBar bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
        bar.setProgress(43);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(tones[selected[0]]));
        body.addView(bar,new LinearLayout.LayoutParams(-1,pad));
        TextView note=new TextView(a);note.setText(AppLanguage.tr(p,"Il colore cambia anche icona, carrozzeria e tema di Android Auto. Tinte indicative."));body.addView(note);
        RadioGroup group=new RadioGroup(a);
        for(int i=0;i<names.length;i++){
            int n=i;RadioButton r=new RadioButton(a);r.setId(View.generateViewId());r.setMinHeight(3*pad);
            GradientDrawable dot=new GradientDrawable();dot.setShape(GradientDrawable.OVAL);dot.setColor(paint[i]);dot.setStroke(2,0xff87919c);dot.setSize(pad*3/2,pad*3/2);
            r.setCompoundDrawablesWithIntrinsicBounds(null,null,dot,null);
            r.setText(names[i]+(i==0?" · "+AppLanguage.tr(p,"Predefinito"):""));group.addView(r);
            if(i==selected[0])group.check(r.getId());
            r.setOnClickListener(v->{selected[0]=n;preview.run();bar.setProgressTintList(android.content.res.ColorStateList.valueOf(tones[n]));sample.setText(p.getString("model","Stelvio")+"  ·  "+names[n]);sample.setTextColor(tones[n]);});
        }
        ScrollView list=new ScrollView(a);list.addView(group);body.addView(list,new LinearLayout.LayoutParams(-1,Math.min(pad*11,a.getResources().getDisplayMetrics().heightPixels/3)));
        new AlertDialog.Builder(a).setTitle(AppLanguage.tr(p,"Colore dell’app")).setView(body).setNegativeButton(AppLanguage.tr(p,"Annulla"),null)
            .setPositiveButton(AppLanguage.tr(p,"Salva"),(d,w)->{p.edit().putInt(key,selected[0]).apply();a.recreate();}).show();
    }
}
