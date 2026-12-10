package com.borun.draw;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;

public class DrawingView extends View {
    public static final int TOOL_DRAW=0, TOOL_FILL=1, TOOL_PICKER=2, TOOL_TEXT=3, TOOL_SHAPE=4;
    private static class Stroke { Path path; Paint paint; Stroke(Path p,Paint b){path=p;paint=new Paint(b);} }
    private static class TextItem { String text; float x,y; Paint paint; TextItem(String t,float a,float b,Paint p){text=t;x=a;y=b;paint=new Paint(p);} }
    private final ArrayList<ArrayList<Stroke>> layers=new ArrayList<>();
    private final ArrayList<TextItem> texts=new ArrayList<>();
    private final ArrayList<Stroke> redoStrokes=new ArrayList<>();
    private final ArrayList<Integer> redoLayers=new ArrayList<>();
    private final boolean[] layerVisible={true,true,true},layerLocked={false,false,false};
    private final String[] layerNames={"Слой 1","Слой 2","Слой 3"};
    private final int[] layerOpacity={255,255,255};
    private Path currentPath,previewPath;
    private Paint currentPaint;
    private int brushColor=Color.WHITE,paperColor=Color.rgb(28,32,42);
    private float brushWidth=9f,eraserWidth=30f,scale=1f,startX,startY;
    private boolean eraserActive=false,restored=false;
    private int activeLayer=0,tool=TOOL_DRAW,brushMode=0,shapeMode=0;
    private String pendingText=null;
    private Bitmap restoredBitmap, importedImage;
    private final Paint imagePaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private float imageRotation=0f,imageScale=1f,imageBrightness=0f,imageContrast=1f,imageSaturation=1f;
    private boolean imageFlipX=false,imageFlipY=false;
    private int imageFilter=0;
    private final ScaleGestureDetector scaleDetector;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable autosaveTask=()->saveAutosave();
    private final int[] backgrounds={0xff1c202a,Color.WHITE,Color.BLACK,0xffe8eaf6,0xfffff3e0,0xffdcedc8};
    private int backgroundIndex=0;
    private boolean showGrid=false,mirrorMode=false,symmetryMode=false,showRulers=false,showCanvasBorder=true,alternateGrid=false;
    private int strokeStyle=0,brushOpacity=255;
    private float textSize=28f,gridSpacing=32f;
    private boolean squareBrushCap=false;

    public DrawingView(Context context){
        super(context);setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        for(int i=0;i<3;i++)layers.add(new ArrayList<>());
        scaleDetector=new ScaleGestureDetector(context,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector d){scale=Math.max(0.5f,Math.min(4f,scale*d.getScaleFactor()));invalidate();return true;}
        });
    }
    public void setImportedImage(Bitmap bitmap){if(importedImage!=null&&!importedImage.isRecycled())importedImage.recycle();importedImage=bitmap;imageRotation=0;imageScale=1f;imageFlipX=false;imageFlipY=false;resetImageAdjustments();scheduleAutosave();invalidate();Toast.makeText(getContext(),"Изображение добавлено",Toast.LENGTH_SHORT).show();}
    public void removeImportedImage(){if(importedImage!=null&&!importedImage.isRecycled())importedImage.recycle();importedImage=null;scheduleAutosave();invalidate();}
    public boolean hasImportedImage(){return importedImage!=null&&!importedImage.isRecycled();}
    public void rotateImage(float degrees){if(!hasImportedImage())return;imageRotation=(imageRotation+degrees)%360f;scheduleAutosave();invalidate();}
    public void flipImageHorizontal(){if(!hasImportedImage())return;imageFlipX=!imageFlipX;invalidate();scheduleAutosave();}
    public void flipImageVertical(){if(!hasImportedImage())return;imageFlipY=!imageFlipY;invalidate();scheduleAutosave();}
    public void zoomImage(float factor){if(!hasImportedImage())return;imageScale=Math.max(0.2f,Math.min(5f,imageScale*factor));invalidate();scheduleAutosave();}
    public void fitImageToCanvas(){if(!hasImportedImage())return;imageScale=1f;imageRotation=0;imageFlipX=false;imageFlipY=false;invalidate();scheduleAutosave();}
    public void cropImageSquare(){if(!hasImportedImage())return;int side=Math.min(importedImage.getWidth(),importedImage.getHeight());int x=(importedImage.getWidth()-side)/2,y=(importedImage.getHeight()-side)/2;Bitmap cropped=Bitmap.createBitmap(importedImage,x,y,side,side);if(importedImage!=cropped)importedImage.recycle();importedImage=cropped;fitImageToCanvas();}
    public void setImageFilter(int filter){imageFilter=filter;updateImagePaint();invalidate();scheduleAutosave();}
    public void adjustImageBrightness(float value){imageBrightness=Math.max(-100,Math.min(100,value));updateImagePaint();invalidate();scheduleAutosave();}
    public void adjustImageContrast(float value){imageContrast=Math.max(0.3f,Math.min(2.5f,value));updateImagePaint();invalidate();scheduleAutosave();}
    public void adjustImageSaturation(float value){imageSaturation=Math.max(0,Math.min(2.5f,value));updateImagePaint();invalidate();scheduleAutosave();}
    public void resetImageAdjustments(){imageBrightness=0;imageContrast=1;imageSaturation=1;imageFilter=0;updateImagePaint();invalidate();}
    private void updateImagePaint(){
        if(importedImage==null)return;
        ColorMatrix base=new ColorMatrix();
        if(imageFilter==1)base.setSaturation(0f);
        else if(imageFilter==2)base.set(new float[]{0.393f,0.769f,0.189f,0,0,0.349f,0.686f,0.168f,0,0,0.272f,0.534f,0.131f,0,0,0,0,0,1,0});
        else if(imageFilter==3)base.set(new float[]{-1,0,0,0,255,0,-1,0,0,255,0,0,-1,0,255,0,0,0,1,0});
        else if(imageFilter==4)base.set(new float[]{1.08f,0,0,0,8,0,1.02f,0,0,4,0,0,0.92f,0,0,0,0,0,1,0});
        else if(imageFilter==5)base.set(new float[]{0.92f,0,0,0,0,0,1.02f,0,0,0,0,0,1.12f,0,8,0,0,0,1,0});
        ColorMatrix adjustments=new ColorMatrix();
        adjustments.setSaturation(imageSaturation);
        float c=imageContrast,b=imageBrightness;
        ColorMatrix tone=new ColorMatrix(new float[]{c,0,0,0,b,0,c,0,0,b,0,0,c,0,b,0,0,0,1,0});
        adjustments.postConcat(tone);
        base.postConcat(adjustments);
        imagePaint.setColorFilter(new android.graphics.ColorMatrixColorFilter(base));
    }
    private void drawImportedImage(Canvas canvas){
        if(!hasImportedImage())return;
        float fit=Math.min((float)getWidth()/importedImage.getWidth(),(float)getHeight()/importedImage.getHeight())*imageScale;
        float w=importedImage.getWidth()*fit,h=importedImage.getHeight()*fit;
        int save=canvas.save();
        canvas.translate(getWidth()/2f,getHeight()/2f);
        canvas.rotate(imageRotation);
        canvas.scale(imageFlipX?-1f:1f,imageFlipY?-1f:1f);
        canvas.drawBitmap(importedImage,null,new RectF(-w/2f,-h/2f,w/2f,h/2f),imagePaint);
        canvas.restoreToCount(save);
    }
    public void setColor(int c){brushColor=c;eraserActive=false;tool=TOOL_DRAW;invalidate();}
    public void setEraser(){eraserActive=true;tool=TOOL_DRAW;invalidate();}
    public void setBrushSize(int s){brushWidth=Math.max(1,s);}
    public void setEraserSize(int s){eraserWidth=Math.max(1,s);}
    public void setBrushMode(int m){brushMode=m;eraserActive=false;tool=TOOL_DRAW;}
    public void setTool(int t){tool=t;eraserActive=false;}
    public void setLayer(int l){activeLayer=Math.max(0,Math.min(2,l));invalidate();}
    public void redo(){if(redoStrokes.isEmpty()){Toast.makeText(getContext(),"Повторять нечего",Toast.LENGTH_SHORT).show();return;}int i=redoStrokes.size()-1;Stroke st=redoStrokes.remove(i);int li=redoLayers.remove(i);layers.get(li).add(st);activeLayer=li;scheduleAutosave();invalidate();}
    public void toggleActiveLayerVisibility(){layerVisible[activeLayer]=!layerVisible[activeLayer];invalidate();Toast.makeText(getContext(),layerVisible[activeLayer]?"Слой показан":"Слой скрыт",Toast.LENGTH_SHORT).show();}
    public void toggleActiveLayerLock(){layerLocked[activeLayer]=!layerLocked[activeLayer];Toast.makeText(getContext(),layerLocked[activeLayer]?"Слой заблокирован":"Слой разблокирован",Toast.LENGTH_SHORT).show();}
    public void renameActiveLayer(String name){if(name!=null&&!name.trim().isEmpty())layerNames[activeLayer]=name.trim();}
    public String getActiveLayerName(){return layerNames[activeLayer];}
    public void moveActiveLayer(int direction){int target=activeLayer+direction;if(target<0||target>=3)return;ArrayList<Stroke> tmp=layers.get(target);layers.set(target,layers.get(activeLayer));layers.set(activeLayer,tmp);boolean v=layerVisible[target];layerVisible[target]=layerVisible[activeLayer];layerVisible[activeLayer]=v;boolean l=layerLocked[target];layerLocked[target]=layerLocked[activeLayer];layerLocked[activeLayer]=l;String n=layerNames[target];layerNames[target]=layerNames[activeLayer];layerNames[activeLayer]=n;int o=layerOpacity[target];layerOpacity[target]=layerOpacity[activeLayer];layerOpacity[activeLayer]=o;activeLayer=target;invalidate();scheduleAutosave();}
    public void mergeAllLayers(){for(int i=1;i<3;i++){layers.get(0).addAll(layers.get(i));layers.get(i).clear();}activeLayer=0;invalidate();scheduleAutosave();}
    public void clearTexts(){texts.clear();invalidate();scheduleAutosave();}
    public void setLayerOpacity(int value){layerOpacity[activeLayer]=Math.max(0,Math.min(255,value*255/100));invalidate();}
    public void toggleRulers(){showRulers=!showRulers;invalidate();}
    public void toggleCanvasBorder(){showCanvasBorder=!showCanvasBorder;invalidate();}
    public void toggleGridColor(){alternateGrid=!alternateGrid;invalidate();}
    public void swapColors(){int c=brushColor;brushColor=paperColor;paperColor=c;invalidate();}
    public void resetBrushSettings(){brushWidth=9;eraserWidth=30;brushOpacity=255;brushMode=0;strokeStyle=0;squareBrushCap=false;eraserActive=false;tool=TOOL_DRAW;invalidate();}
    public void cycleBrushCap(){squareBrushCap=!squareBrushCap;invalidate();Toast.makeText(getContext(),squareBrushCap?"Квадратный кончик кисти":"Круглый кончик кисти",Toast.LENGTH_SHORT).show();}
    public void setPaperColor(int color){paperColor=color;invalidate();scheduleAutosave();}
    public void zoomPreset(float value){scale=Math.max(0.5f,Math.min(4f,value));invalidate();}
    public String canvasInfo(){return "Размер холста: "+getWidth()+" × "+getHeight()+" px\\nМасштаб: "+Math.round(scale*100)+"%\\nАктивный слой: "+layerNames[activeLayer]+"\\nСлои: 3";}
    public void startBlankLayer(){int target=(activeLayer+1)%3;layers.get(target).clear();layerVisible[target]=true;layerLocked[target]=false;activeLayer=target;invalidate();scheduleAutosave();}
    public void setShapeSelection(int mode){setShapeMode(mode);}
    public void setBrushSelection(int mode){setBrushMode(mode);}
    public void setShapeMode(int m){shapeMode=m;tool=TOOL_SHAPE;eraserActive=false;Toast.makeText(getContext(),"Проведи пальцем по холсту",Toast.LENGTH_SHORT).show();}
    public void setPendingText(String t){pendingText=t;tool=TOOL_TEXT;eraserActive=false;}
    public void cycleBackground(){backgroundIndex=(backgroundIndex+1)%backgrounds.length;setBackgroundPreset(backgroundIndex);}
    public void setBackgroundPreset(int index){backgroundIndex=Math.max(0,Math.min(backgrounds.length-1,index));paperColor=backgrounds[backgroundIndex];scheduleAutosave();invalidate();}
    public void toggleGrid(){showGrid=!showGrid;invalidate();Toast.makeText(getContext(),showGrid?"Сетка включена":"Сетка выключена",Toast.LENGTH_SHORT).show();}
    public void toggleMirror(){mirrorMode=!mirrorMode;if(mirrorMode)symmetryMode=false;invalidate();Toast.makeText(getContext(),mirrorMode?"Зеркальный режим включён":"Зеркальный режим выключен",Toast.LENGTH_SHORT).show();}
    public void toggleSymmetry(){symmetryMode=!symmetryMode;if(symmetryMode)mirrorMode=false;invalidate();Toast.makeText(getContext(),symmetryMode?"Симметрия включена":"Симметрия выключена",Toast.LENGTH_SHORT).show();}
    public void cycleStrokeStyle(){strokeStyle=(strokeStyle+1)%3;Toast.makeText(getContext(),new String[]{"Сплошная кисть","Пунктирная кисть","Точечная кисть"}[strokeStyle],Toast.LENGTH_SHORT).show();}
    public void setBrushOpacity(int value){brushOpacity=Math.max(0,Math.min(255,value*255/100));}
    public void setTextSize(float value){textSize=value;}
    public void resetZoom(){scale=1f;invalidate();}
    public void zoomBy(float factor){scale=Math.max(0.5f,Math.min(4f,scale*factor));invalidate();}
    public void setGridSpacing(float dp){gridSpacing=Math.max(12f,Math.min(80f,dp));invalidate();}
    public void duplicateLayer(){int target=(activeLayer+1)%3;ArrayList<Stroke> copy=new ArrayList<>();for(Stroke s:layers.get(activeLayer))copy.add(new Stroke(new Path(s.path),s.paint));layers.get(target).clear();layers.get(target).addAll(copy);activeLayer=target;scheduleAutosave();invalidate();Toast.makeText(getContext(),"Слой скопирован в слой "+(activeLayer+1),Toast.LENGTH_SHORT).show();}
    public void mergeLayerDown(){if(activeLayer==0){Toast.makeText(getContext(),"Ниже нет слоя для объединения",Toast.LENGTH_SHORT).show();return;}ArrayList<Stroke> lower=layers.get(activeLayer-1);lower.addAll(layers.get(activeLayer));layers.get(activeLayer).clear();activeLayer--;scheduleAutosave();invalidate();Toast.makeText(getContext(),"Слои объединены",Toast.LENGTH_SHORT).show();}
    public void clearAll(){for(ArrayList<Stroke> layer:layers)layer.clear();texts.clear();restoredBitmap=null;removeImportedImage();scheduleAutosave();invalidate();}
    private Paint makeBrush(){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(eraserActive?paperColor:brushColor);p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(eraserActive?eraserWidth:brushWidth);p.setStrokeCap(squareBrushCap?Paint.Cap.SQUARE:Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        if(!eraserActive){p.setAlpha(brushMode==1?Math.min(110,brushOpacity):brushOpacity);}
        if(!eraserActive&&brushMode==2){p.setColor(0xff00e5ff);p.setAlpha(brushOpacity);p.setShadowLayer(14,0,0,0xff00e5ff);}
        if(strokeStyle==1)p.setPathEffect(new android.graphics.DashPathEffect(new float[]{18,10},0));
        else if(strokeStyle==2)p.setPathEffect(new android.graphics.DashPathEffect(new float[]{2,12},0));
        return p;
    }
    private void render(Canvas c){
        c.drawColor(paperColor);
        if(restoredBitmap!=null)c.drawBitmap(restoredBitmap,null,new RectF(0,0,getWidth(),getHeight()),null);
        drawImportedImage(c);
        for(int li=0;li<layers.size();li++){if(!layerVisible[li])continue;for(Stroke s:layers.get(li)){Paint lp=new Paint(s.paint);lp.setAlpha(lp.getAlpha()*layerOpacity[li]/255);drawWithSymmetry(c,s.path,lp);}}
        if(currentPath!=null&&currentPaint!=null)drawWithSymmetry(c,currentPath,currentPaint);
        if(previewPath!=null&&currentPaint!=null)drawWithSymmetry(c,previewPath,currentPaint);
        for(TextItem t:texts)c.drawText(t.text,t.x,t.y,t.paint);
        if(showGrid){Paint grid=new Paint(Paint.ANTI_ALIAS_FLAG);grid.setColor(alternateGrid?0xff607d8b:(paperColor==Color.BLACK?0xff555555:0xffc3c8d2));grid.setStrokeWidth(1);grid.setAlpha(100);float step=dpGrid();for(float x=0;x<getWidth();x+=step)c.drawLine(x,0,x,getHeight(),grid);for(float y=0;y<getHeight();y+=step)c.drawLine(0,y,getWidth(),y,grid);}
        if(showCanvasBorder){Paint edge=new Paint(Paint.ANTI_ALIAS_FLAG);edge.setColor(0xff78909c);edge.setStyle(Paint.Style.STROKE);edge.setStrokeWidth(2);c.drawRect(1,1,getWidth()-1,getHeight()-1,edge);}
        if(showRulers){Paint ruler=new Paint(Paint.ANTI_ALIAS_FLAG);ruler.setColor(0xff90a4ae);ruler.setTextSize(10);for(int x=0;x<getWidth();x+=50)c.drawText(String.valueOf(x),x+2,11,ruler);for(int y=50;y<getHeight();y+=50)c.drawText(String.valueOf(y),2,y-2,ruler);}
    }
    private float dpGrid(){return gridSpacing*getResources().getDisplayMetrics().density;}
    private void drawWithSymmetry(Canvas c,Path path,Paint paint){
        c.drawPath(path,paint);
        if(mirrorMode||symmetryMode){int s=c.save();c.scale(-1,1,getWidth()/2f,0);c.drawPath(path,paint);c.restoreToCount(s);}
        if(symmetryMode){int s=c.save();c.scale(1,-1,0,getHeight()/2f);c.drawPath(path,paint);c.restoreToCount(s);s=c.save();c.scale(-1,-1,getWidth()/2f,getHeight()/2f);c.drawPath(path,paint);c.restoreToCount(s);}
    }
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);int save=canvas.save();canvas.scale(scale,scale,getWidth()/2f,getHeight()/2f);render(canvas);canvas.restoreToCount(save);}
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){super.onSizeChanged(w,h,oldw,oldh);if(!restored&&w>0&&h>0){restored=true;restoreAutosave();}}
    private float mapX(float x){return (x-getWidth()/2f)/scale+getWidth()/2f;}
    private float mapY(float y){return (y-getHeight()/2f)/scale+getHeight()/2f;}
    @Override public boolean onTouchEvent(MotionEvent e){
        scaleDetector.onTouchEvent(e);if(e.getPointerCount()>1)return true;
        float x=mapX(e.getX()),y=mapY(e.getY());
        switch(e.getAction()){
            case MotionEvent.ACTION_DOWN:
                startX=x;startY=y;
                if(tool==TOOL_FILL){paperColor=brushColor;scheduleAutosave();invalidate();return true;}
                if(tool==TOOL_PICKER){pickColor(x,y);tool=TOOL_DRAW;return true;}
                if(tool==TOOL_TEXT){if(pendingText!=null){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(brushColor);p.setTextSize(textSize);p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);texts.add(new TextItem(pendingText,x,y,p));pendingText=null;tool=TOOL_DRAW;scheduleAutosave();invalidate();}return true;}
                if(tool==TOOL_SHAPE){currentPaint=makeBrush();previewPath=new Path();previewPath.moveTo(x,y);return true;}
                currentPath=new Path();currentPath.moveTo(x,y);currentPaint=makeBrush();invalidate();return true;
            case MotionEvent.ACTION_MOVE:
                if(tool==TOOL_SHAPE&&previewPath!=null){previewPath=makeShape(x,y);invalidate();return true;}
                if(currentPath!=null){currentPath.lineTo(x,y);invalidate();}return true;
            case MotionEvent.ACTION_UP:
                if(tool==TOOL_SHAPE&&previewPath!=null){layers.get(activeLayer).add(new Stroke(previewPath,currentPaint));redoStrokes.clear();redoLayers.clear();previewPath=null;currentPaint=null;tool=TOOL_DRAW;scheduleAutosave();invalidate();return true;}
                if(currentPath!=null){currentPath.lineTo(x,y);layers.get(activeLayer).add(new Stroke(currentPath,currentPaint));redoStrokes.clear();redoLayers.clear();currentPath=null;currentPaint=null;scheduleAutosave();invalidate();}
                performClick();return true;
        }return true;
    }
    private Path makeShape(float x,float y){
        Path p=new Path();float l=Math.min(startX,x),r=Math.max(startX,x),t=Math.min(startY,y),b=Math.max(startY,y);
        if(shapeMode==0){p.moveTo(startX,startY);p.lineTo(x,y);}
        else if(shapeMode==1)p.addRect(l,t,r,b,Path.Direction.CW);
        else if(shapeMode==2)p.addOval(new RectF(l,t,r,b),Path.Direction.CW);
        else if(shapeMode==3){p.moveTo(startX,startY);p.lineTo(x,y);float a=(float)Math.atan2(y-startY,x-startX);float len=22;float a1=a+2.6f,a2=a-2.6f;p.moveTo(x,y);p.lineTo(x+len*(float)Math.cos(a1),y+len*(float)Math.sin(a1));p.moveTo(x,y);p.lineTo(x+len*(float)Math.cos(a2),y+len*(float)Math.sin(a2));}
        else if(shapeMode==4){p.moveTo((l+r)/2f,t);p.lineTo(r,b);p.lineTo(l,b);p.close();}
        else if(shapeMode==5){float cx=(l+r)/2f,cy=(t+b)/2f,rx=(r-l)/2f,ry=(b-t)/2f;for(int i=0;i<10;i++){double a=-Math.PI/2+i*Math.PI/5;float radius=i%2==0?1f:0.42f;float px=cx+(float)Math.cos(a)*rx*radius,py=cy+(float)Math.sin(a)*ry*radius;if(i==0)p.moveTo(px,py);else p.lineTo(px,py);}p.close();}
        else if(shapeMode==6){float w=r-l,h=b-t;p.moveTo((l+r)/2f,b);p.cubicTo(l+h*0.25f,t+h*0.72f,l-w*0.08f,t+h*0.28f,l+w*0.2f,t+h*0.12f);p.cubicTo(l+w*0.38f,t-h*0.08f,(l+r)/2f,t+h*0.08f,(l+r)/2f,t+h*0.28f);p.cubicTo((l+r)/2f,t+h*0.08f,r-w*0.38f,t-h*0.08f,r-w*0.2f,t+h*0.12f);p.cubicTo(r+w*0.08f,t+h*0.28f,r,t+h*0.72f,(l+r)/2f,b);p.close();}
        else if(shapeMode==7){p.addRoundRect(new RectF(l,t,r,b),18,18,Path.Direction.CW);}
        else if(shapeMode==8||shapeMode==9){int sides=shapeMode==8?5:6;float cx=(l+r)/2f,cy=(t+b)/2f,rx=(r-l)/2f,ry=(b-t)/2f;for(int i=0;i<sides;i++){double a=-Math.PI/2+i*2*Math.PI/sides;float px=cx+(float)Math.cos(a)*rx,py=cy+(float)Math.sin(a)*ry;if(i==0)p.moveTo(px,py);else p.lineTo(px,py);}p.close();}
        else if(shapeMode==10){p.moveTo((l+r)/2f,t);p.lineTo(r,(t+b)/2f);p.lineTo((l+r)/2f,b);p.lineTo(l,(t+b)/2f);p.close();}
        else if(shapeMode==11){float cx=(l+r)/2f,cy=(t+b)/2f,thick=Math.min(r-l,b-t)*0.28f;p.addRect(cx-thick/2,t,cx+thick/2,b,Path.Direction.CW);p.addRect(l,cy-thick/2,r,cy+thick/2,Path.Direction.CW);}
        return p;
    }
    private void pickColor(float x,float y){
        try{Bitmap b=Bitmap.createBitmap(getWidth(),getHeight(),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);render(c);brushColor=b.getPixel(Math.max(0,Math.min(b.getWidth()-1,(int)x)),Math.max(0,Math.min(b.getHeight()-1,(int)y)));b.recycle();Toast.makeText(getContext(),"Цвет выбран",Toast.LENGTH_SHORT).show();}
        catch(Exception ex){Toast.makeText(getContext(),"Не удалось выбрать цвет",Toast.LENGTH_SHORT).show();}
    }
    @Override public boolean performClick(){super.performClick();return true;}
    public void undo(){ArrayList<Stroke> list=layers.get(activeLayer);if(!list.isEmpty()){Stroke st=list.remove(list.size()-1);redoStrokes.add(st);redoLayers.add(activeLayer);scheduleAutosave();invalidate();}else if(!texts.isEmpty()){texts.remove(texts.size()-1);scheduleAutosave();invalidate();}else Toast.makeText(getContext(),"На этом слое нечего отменять",Toast.LENGTH_SHORT).show();}
    public void clear(){layers.get(activeLayer).clear();texts.clear();currentPath=null;previewPath=null;scheduleAutosave();invalidate();}
    private Bitmap snapshot(){if(getWidth()<=0||getHeight()<=0)return null;Bitmap b=Bitmap.createBitmap(getWidth(),getHeight(),Bitmap.Config.ARGB_8888);render(new Canvas(b));return b;}
    private void scheduleAutosave(){handler.removeCallbacks(autosaveTask);handler.postDelayed(autosaveTask,650);}
    private File autosaveFile(){return new File(getContext().getFilesDir(),"borun-draw-autosave.png");}
    private void saveAutosave(){
        Bitmap b=snapshot();if(b==null)return;
        try(FileOutputStream out=new FileOutputStream(autosaveFile())){b.compress(Bitmap.CompressFormat.PNG,100,out);out.flush();}
        catch(Exception e){Toast.makeText(getContext(),"Автосохранение не удалось",Toast.LENGTH_SHORT).show();}
        finally{b.recycle();}
    }
    private void restoreAutosave(){
        File f=autosaveFile();if(!f.exists())return;
        try(FileInputStream in=new FileInputStream(f)){restoredBitmap=BitmapFactoryCompat.decode(in);Toast.makeText(getContext(),"Черновик восстановлен",Toast.LENGTH_SHORT).show();invalidate();}
        catch(Exception e){Toast.makeText(getContext(),"Не удалось восстановить черновик",Toast.LENGTH_SHORT).show();}
    }
    private static class BitmapFactoryCompat { static Bitmap decode(FileInputStream in){return android.graphics.BitmapFactory.decodeStream(in);} }
    public void saveToGallery(){saveImage(Bitmap.CompressFormat.PNG,"png",100,false);}
    public void exportJpeg(int quality){saveImage(Bitmap.CompressFormat.JPEG,"jpg",Math.max(40,Math.min(100,quality)),false);}
    public void exportBoth(){saveImage(Bitmap.CompressFormat.PNG,"png",100,false);saveImage(Bitmap.CompressFormat.JPEG,"jpg",92,false);}
    private Uri saveImage(Bitmap.CompressFormat format,String ext,int quality,boolean silent){
        Bitmap b=snapshot();if(b==null)return null;
        Uri uri=null;
        try{
            ContentValues v=new ContentValues();v.put(MediaStore.Images.Media.DISPLAY_NAME,"BORUN_DRAW_"+System.currentTimeMillis()+"."+ext);
            v.put(MediaStore.Images.Media.MIME_TYPE,format==Bitmap.CompressFormat.PNG?"image/png":"image/jpeg");
            if(Build.VERSION.SDK_INT>=29)v.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/BORUN DRAW");
            uri=getContext().getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
            if(uri==null)throw new Exception("Не удалось создать файл");
            OutputStream out=getContext().getContentResolver().openOutputStream(uri);if(out==null)throw new Exception("Не удалось открыть файл");
            try(OutputStream stream=out){b.compress(format,quality,stream);}
            if(!silent)Toast.makeText(getContext(),"Экспорт сохранён в галерею",Toast.LENGTH_SHORT).show();
        }catch(Exception e){Toast.makeText(getContext(),"Ошибка экспорта: "+e.getMessage(),Toast.LENGTH_LONG).show();uri=null;}
        finally{b.recycle();}
        return uri;
    }
    public void shareImage(){
        Uri uri=saveImage(Bitmap.CompressFormat.PNG,"png",100,true);if(uri==null)return;
        Intent send=new Intent(Intent.ACTION_SEND);send.setType("image/png");send.putExtra(Intent.EXTRA_STREAM,uri);send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{getContext().startActivity(Intent.createChooser(send,"Поделиться рисунком"));}
        catch(Exception e){Toast.makeText(getContext(),"Не удалось открыть меню отправки",Toast.LENGTH_SHORT).show();}
    }
}