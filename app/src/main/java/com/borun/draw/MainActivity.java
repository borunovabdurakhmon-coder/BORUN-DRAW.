package com.borun.draw;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.content.Intent;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class MainActivity extends Activity {
    private DrawingView drawing;
    private int brushMode=0, layer=0, shapeMode=0;
    private final String[] brushes={"Карандаш","Маркер","Неон"};
    private final String[] shapes={"Линия","Прямоугольник","Круг","Стрелка"};
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(15,17,23));
        getWindow().setNavigationBarColor(Color.rgb(15,17,23));
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(15,17,23));
        TextView title=new TextView(this);
        title.setText("✦  BORUN DRAW");
        title.setTextColor(Color.WHITE); title.setTextSize(21);
        title.setGravity(Gravity.CENTER_VERTICAL); title.setPadding(18,12,12,8);
        title.setTypeface(null,1);
        root.addView(title,new LinearLayout.LayoutParams(-1,dp(48)));
        drawing=new DrawingView(this);
        LinearLayout tools=new LinearLayout(this); tools.setGravity(Gravity.CENTER); tools.setPadding(4,0,4,2);
        addTool(tools,"Undo",v->drawing.undo());
        addTool(tools,"Ластик",v->drawing.setEraser());
        addTool(tools,"Заливка",v->drawing.setTool(DrawingView.TOOL_FILL));
        addTool(tools,"Пипетка",v->drawing.setTool(DrawingView.TOOL_PICKER));
        addTool(tools,"Очистить",v->drawing.clear());
        root.addView(tools,new LinearLayout.LayoutParams(-1,dp(46)));
        LinearLayout tools2=new LinearLayout(this); tools2.setGravity(Gravity.CENTER); tools2.setPadding(4,0,4,2);
        addTool(tools2,"Кисть: "+brushes[brushMode],v->{brushMode=(brushMode+1)%brushes.length;drawing.setBrushMode(brushMode);((Button)v).setText("Кисть: "+brushes[brushMode]);});
        addTool(tools2,"Слой: 1",v->{layer=(layer+1)%3;drawing.setLayer(layer);((Button)v).setText("Слой: "+(layer+1));});
        addTool(tools2,"Сохранить",v->drawing.saveToGallery());
        addTool(tools2,"Галерея",v->{try{Intent i=new Intent(Intent.ACTION_VIEW,MediaStore.Images.Media.EXTERNAL_CONTENT_URI);i.setType("image/*");startActivity(i);}catch(Exception e){android.widget.Toast.makeText(this,"Галерея недоступна",android.widget.Toast.LENGTH_SHORT).show();}});
        root.addView(tools2,new LinearLayout.LayoutParams(-1,dp(46)));
        LinearLayout tools3=new LinearLayout(this);tools3.setGravity(Gravity.CENTER);tools3.setPadding(4,0,4,2);
        addTool(tools3,"Текст",v->showTextDialog());
        addTool(tools3,"Фигура: "+shapes[shapeMode],v->{shapeMode=(shapeMode+1)%shapes.length;drawing.setShapeMode(shapeMode);((Button)v).setText("Фигура: "+shapes[shapeMode]);});
        addTool(tools3,"Фон",v->drawing.cycleBackground());
        addTool(tools3,"Экспорт",v->drawing.exportBoth());
        addTool(tools3,"Поделиться",v->drawing.shareImage());
        root.addView(tools3,new LinearLayout.LayoutParams(-1,dp(46)));
        LinearLayout tools4=new LinearLayout(this);tools4.setGravity(Gravity.CENTER);tools4.setPadding(4,0,4,2);
        addTool(tools4,"Сетка",v->drawing.toggleGrid());
        addTool(tools4,"Зеркало",v->drawing.toggleMirror());
        addTool(tools4,"Симметрия",v->drawing.toggleSymmetry());
        addTool(tools4,"Стиль кисти",v->drawing.cycleStrokeStyle());
        addTool(tools4,"Прозрачность",v->showOpacityDialog());
        root.addView(tools4,new LinearLayout.LayoutParams(-1,dp(46)));
        LinearLayout tools5=new LinearLayout(this);tools5.setGravity(Gravity.CENTER);tools5.setPadding(4,0,4,2);
        addTool(tools5,"Размер текста",v->showTextSizeDialog());
        addTool(tools5,"Цвет фона",v->showBackgroundDialog());
        addTool(tools5,"Очистить всё",v->new AlertDialog.Builder(this).setTitle("Очистить весь холст?").setMessage("Будут удалены рисунки со всех слоёв.").setNegativeButton("Отмена",null).setPositiveButton("Очистить",(d,w)->drawing.clearAll()).show());
        addTool(tools5,"Сброс масштаба",v->drawing.resetZoom());
        root.addView(tools5,new LinearLayout.LayoutParams(-1,dp(46)));
        root.addView(drawing,new LinearLayout.LayoutParams(-1,0,1));
        addSizeControl(root,"Размер карандаша",9,p->drawing.setBrushSize(p+1));
        addSizeControl(root,"Размер стиралки",30,p->drawing.setEraserSize(p+1));
        TextView hint=new TextView(this);
        hint.setText("ЦВЕТ КАРАНДАША"); hint.setTextColor(Color.rgb(155,163,180));
        hint.setTextSize(11); hint.setPadding(16,3,8,2); root.addView(hint);
        LinearLayout palette=new LinearLayout(this); palette.setGravity(Gravity.CENTER); palette.setPadding(8,4,8,6);
        int[] colors={Color.WHITE,Color.BLACK,Color.RED,0xffff9800,Color.YELLOW,Color.GREEN,Color.CYAN,0xff2196f3,0xff9c27b0,0xffff4081};
        for(int color:colors){
            View swatch=new View(this);
            android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
            shape.setColor(color); shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            shape.setStroke(dp(2),0xff555b6b); swatch.setBackground(shape);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(25),dp(25));p.setMargins(dp(4),0,dp(4),0);
            swatch.setOnClickListener(v->drawing.setColor(color));palette.addView(swatch,p);
        }
        root.addView(palette,new LinearLayout.LayoutParams(-1,dp(38)));
        TextView zoomHint=new TextView(this);zoomHint.setText("Масштаб: используй два пальца");zoomHint.setTextColor(0xff9ba3b4);zoomHint.setTextSize(10);zoomHint.setGravity(Gravity.CENTER);
        root.addView(zoomHint,new LinearLayout.LayoutParams(-1,dp(20)));
        setContentView(root);
    }
    private void showTextDialog(){
        EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Напиши текст");
        new AlertDialog.Builder(this).setTitle("Добавить текст").setView(input)
            .setPositiveButton("Далее",(d,w)->{String value=input.getText().toString().trim();if(!value.isEmpty()){drawing.setPendingText(value);android.widget.Toast.makeText(this,"Нажми на холст, чтобы поставить текст",android.widget.Toast.LENGTH_LONG).show();}})
            .setNegativeButton("Отмена",null).show();
    }
    private void showOpacityDialog(){
        SeekBar bar=new SeekBar(this);bar.setMax(100);bar.setProgress(100);
        new AlertDialog.Builder(this).setTitle("Прозрачность кисти").setView(bar)
            .setPositiveButton("Готово",(d,w)->drawing.setBrushOpacity(bar.getProgress())).setNegativeButton("Отмена",null).show();
    }
    private void showTextSizeDialog(){
        String[] sizes={"Маленький","Средний","Большой","Очень большой"};
        new AlertDialog.Builder(this).setTitle("Размер текста").setItems(sizes,(d,w)->drawing.setTextSize(new float[]{18,28,40,56}[w])).show();
    }
    private void showBackgroundDialog(){
        String[] names={"Тёмный","Белый","Чёрный","Светло-сиреневый","Кремовый","Зелёный"};
        new AlertDialog.Builder(this).setTitle("Выбрать фон").setItems(names,(d,w)->drawing.setBackgroundPreset(w)).show();
    }
    private interface SizeListener { void onSizeChanged(int progress); }
    private void addSizeControl(LinearLayout root,String label,int initial,SizeListener listener){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),0,dp(14),0);
        TextView name=new TextView(this);name.setText(label);name.setTextColor(Color.rgb(205,211,224));name.setTextSize(12);
        row.addView(name,new LinearLayout.LayoutParams(dp(126),dp(32)));
        SeekBar bar=new SeekBar(this);bar.setMax(59);bar.setProgress(initial-1);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar s,int p,boolean f){listener.onSizeChanged(p);}
            @Override public void onStartTrackingTouch(SeekBar s){}
            @Override public void onStopTrackingTouch(SeekBar s){}
        });
        row.addView(bar,new LinearLayout.LayoutParams(0,dp(32),1));root.addView(row,new LinearLayout.LayoutParams(-1,dp(34)));
    }
    private void addTool(LinearLayout row,String label,View.OnClickListener action){
        Button b=new Button(this);b.setText(label);b.setTextSize(9);b.setAllCaps(false);b.setMinWidth(0);b.setPadding(2,0,2,0);b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff292e3b));b.setOnClickListener(action);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(40),1);p.setMargins(dp(2),0,dp(2),0);row.addView(b,p);
    }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
}