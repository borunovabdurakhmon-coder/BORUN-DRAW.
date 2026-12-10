package com.borun.draw;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.Toast;
import java.io.OutputStream;
import java.util.ArrayList;

public class DrawingView extends View {
    public static final int TOOL_DRAW=0, TOOL_FILL=1, TOOL_PICKER=2;
    private static class Stroke {
        Path path; Paint paint;
        Stroke(Path p,Paint brush){path=p;paint=new Paint(brush);}
    }
    private final ArrayList<ArrayList<Stroke>> layers=new ArrayList<>();
    private Path currentPath;
    private Paint currentPaint;
    private int brushColor=Color.WHITE, paperColor=Color.rgb(28,32,42);
    private float brushWidth=9f,eraserWidth=30f,scale=1f;
    private boolean eraserActive=false;
    private int activeLayer=0,tool=TOOL_DRAW,brushMode=0;
    private final ScaleGestureDetector scaleDetector;
    public DrawingView(Context context){
        super(context);setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        for(int i=0;i<3;i++)layers.add(new ArrayList<>());
        scaleDetector=new ScaleGestureDetector(context,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector detector){scale=Math.max(0.5f,Math.min(4f,scale*detector.getScaleFactor()));invalidate();return true;}
        });
    }
    public void setColor(int color){brushColor=color;eraserActive=false;tool=TOOL_DRAW;invalidate();}
    public void setEraser(){eraserActive=true;tool=TOOL_DRAW;invalidate();}
    public void setBrushSize(int size){brushWidth=Math.max(1,size);}
    public void setEraserSize(int size){eraserWidth=Math.max(1,size);}
    public void setBrushMode(int mode){brushMode=mode;eraserActive=false;tool=TOOL_DRAW;}
    public void setTool(int selected){tool=selected;eraserActive=false;}
    public void setLayer(int layer){activeLayer=Math.max(0,Math.min(2,layer));invalidate();}
    private Paint makeBrush(){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(eraserActive?paperColor:brushColor);p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(eraserActive?eraserWidth:brushWidth);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        if(!eraserActive&&brushMode==1)p.setAlpha(110);
        if(!eraserActive&&brushMode==2){p.setColor(0xff00e5ff);p.setShadowLayer(14,0,0,0xff00e5ff);}
        return p;
    }
    private void render(Canvas canvas){
        canvas.drawColor(paperColor);
        for(ArrayList<Stroke> layer:layers)for(Stroke s:layer)canvas.drawPath(s.path,s.paint);
        if(currentPath!=null&&currentPaint!=null)canvas.drawPath(currentPath,currentPaint);
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);int save=canvas.save();canvas.scale(scale,scale,getWidth()/2f,getHeight()/2f);render(canvas);canvas.restoreToCount(save);
    }
    private float mapX(float x){return (x-getWidth()/2f)/scale+getWidth()/2f;}
    private float mapY(float y){return (y-getHeight()/2f)/scale+getHeight()/2f;}
    @Override public boolean onTouchEvent(MotionEvent event){
        scaleDetector.onTouchEvent(event);
        if(event.getPointerCount()>1){return true;}
        float x=mapX(event.getX()),y=mapY(event.getY());
        switch(event.getAction()){
            case MotionEvent.ACTION_DOWN:
                if(tool==TOOL_FILL){paperColor=brushColor;invalidate();return true;}
                if(tool==TOOL_PICKER){pickColor(x,y);tool=TOOL_DRAW;return true;}
                currentPath=new Path();currentPath.moveTo(x,y);currentPaint=makeBrush();invalidate();return true;
            case MotionEvent.ACTION_MOVE:
                if(currentPath!=null){currentPath.lineTo(x,y);invalidate();}return true;
            case MotionEvent.ACTION_UP:
                if(currentPath!=null){currentPath.lineTo(x,y);layers.get(activeLayer).add(new Stroke(currentPath,currentPaint));currentPath=null;currentPaint=null;invalidate();}
                performClick();return true;
        }
        return true;
    }
    private void pickColor(float x,float y){
        try{Bitmap b=Bitmap.createBitmap(getWidth(),getHeight(),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);render(c);
            int px=Math.max(0,Math.min(b.getWidth()-1,(int)x)),py=Math.max(0,Math.min(b.getHeight()-1,(int)y));
            brushColor=b.getPixel(px,py);b.recycle();Toast.makeText(getContext(),"Цвет выбран",Toast.LENGTH_SHORT).show();
        }catch(Exception e){Toast.makeText(getContext(),"Не удалось выбрать цвет",Toast.LENGTH_SHORT).show();}
    }
    @Override public boolean performClick(){super.performClick();return true;}
    public void undo(){ArrayList<Stroke> list=layers.get(activeLayer);if(!list.isEmpty()){list.remove(list.size()-1);invalidate();}else Toast.makeText(getContext(),"На этом слое нечего отменять",Toast.LENGTH_SHORT).show();}
    public void clear(){layers.get(activeLayer).clear();currentPath=null;invalidate();}
    public void saveToGallery(){
        if(getWidth()==0||getHeight()==0)return;
        Bitmap bitmap=Bitmap.createBitmap(getWidth(),getHeight(),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(bitmap);render(c);
        try{
            ContentValues values=new ContentValues();values.put(MediaStore.Images.Media.DISPLAY_NAME,"BORUN_DRAW_"+System.currentTimeMillis()+".png");
            values.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
            if(Build.VERSION.SDK_INT>=29)values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/BORUN DRAW");
            Uri uri=getContext().getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
            if(uri==null)throw new Exception("Не удалось создать файл");
            OutputStream out=getContext().getContentResolver().openOutputStream(uri);if(out==null)throw new Exception("Не удалось открыть файл");
            bitmap.compress(Bitmap.CompressFormat.PNG,100,out);out.close();bitmap.recycle();
            Toast.makeText(getContext(),"Рисунок сохранён в галерею",Toast.LENGTH_LONG).show();
        }catch(Exception e){bitmap.recycle();Toast.makeText(getContext(),"Ошибка сохранения: "+e.getMessage(),Toast.LENGTH_LONG).show();}
    }
}