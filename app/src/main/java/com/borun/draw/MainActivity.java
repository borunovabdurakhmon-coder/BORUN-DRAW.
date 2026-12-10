package com.borun.draw;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class MainActivity extends Activity {
    private DrawingView drawing;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(15,17,23));
        getWindow().setNavigationBarColor(Color.rgb(15,17,23));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(15,17,23));
        TextView title = new TextView(this);
        title.setText("✦  BORUN DRAW");
        title.setTextColor(Color.WHITE); title.setTextSize(21);
        title.setGravity(Gravity.CENTER_VERTICAL); title.setPadding(18,12,12,8);
        title.setTypeface(null,1);
        root.addView(title,new LinearLayout.LayoutParams(-1,dp(54)));
        LinearLayout tools = new LinearLayout(this);
        tools.setGravity(Gravity.CENTER); tools.setPadding(6,2,6,4);
        addTool(tools,"Undo",v->drawing.undo());
        addTool(tools,"Ластик",v->drawing.setEraser());
        addTool(tools,"Очистить",v->drawing.clear());
        addTool(tools,"Сохранить",v->drawing.saveToGallery());
        root.addView(tools,new LinearLayout.LayoutParams(-1,dp(50)));
        drawing = new DrawingView(this);
        root.addView(drawing,new LinearLayout.LayoutParams(-1,0,1));
        addSizeControl(root,"Размер карандаша",9,p->drawing.setBrushSize(p+1));
        addSizeControl(root,"Размер стиралки",30,p->drawing.setEraserSize(p+1));
        TextView hint = new TextView(this);
        hint.setText("ЦВЕТ КАРАНДАША"); hint.setTextColor(Color.rgb(155,163,180));
        hint.setTextSize(11); hint.setPadding(16,3,8,2); root.addView(hint);
        LinearLayout palette = new LinearLayout(this);
        palette.setGravity(Gravity.CENTER); palette.setPadding(8,4,8,6);
        int[] colors={Color.WHITE,Color.BLACK,Color.RED,0xffff9800,Color.YELLOW,Color.GREEN,Color.CYAN,0xff2196f3,0xff9c27b0,0xffff4081};
        for(int color:colors){
            View swatch=new View(this);
            android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
            shape.setColor(color); shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            shape.setStroke(dp(2),0xff555b6b); swatch.setBackground(shape);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(27),dp(27));
            p.setMargins(dp(5),0,dp(5),0);
            swatch.setOnClickListener(v->drawing.setColor(color)); palette.addView(swatch,p);
        }
        root.addView(palette,new LinearLayout.LayoutParams(-1,dp(40)));
        setContentView(root);
    }
    private interface SizeListener { void onSizeChanged(int progress); }
    private void addSizeControl(LinearLayout root,String label,int initial,SizeListener listener){
        LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(dp(14),0,dp(14),0);
        TextView name=new TextView(this); name.setText(label); name.setTextColor(Color.rgb(205,211,224)); name.setTextSize(12);
        row.addView(name,new LinearLayout.LayoutParams(dp(126),dp(36)));
        SeekBar bar=new SeekBar(this); bar.setMax(59); bar.setProgress(initial-1);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar seekBar,int progress,boolean fromUser){listener.onSizeChanged(progress);}
            @Override public void onStartTrackingTouch(SeekBar seekBar){}
            @Override public void onStopTrackingTouch(SeekBar seekBar){}
        });
        row.addView(bar,new LinearLayout.LayoutParams(0,dp(36),1));
        root.addView(row,new LinearLayout.LayoutParams(-1,dp(38)));
    }
    private void addTool(LinearLayout row,String label,View.OnClickListener action){
        Button b=new Button(this); b.setText(label); b.setTextSize(10); b.setAllCaps(false); b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff292e3b)); b.setOnClickListener(action);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(42),1); p.setMargins(dp(3),0,dp(3),0); row.addView(b,p);
    }
    private int dp(float value){return (int)(value*getResources().getDisplayMetrics().density+0.5f);}
}