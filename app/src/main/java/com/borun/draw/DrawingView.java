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
import android.view.View;
import android.widget.Toast;
import java.io.OutputStream;
import java.util.ArrayList;

public class DrawingView extends View {
    private static class Stroke {
        Path path; Paint paint;
        Stroke(Path p, Paint brush) { path = p; paint = new Paint(brush); }
    }
    private final ArrayList<Stroke> strokes = new ArrayList<>();
    private Path currentPath;
    private Paint currentPaint;
    private int brushColor = Color.WHITE;
    private float brushWidth = 9f;
    private final Paint paper = new Paint();

    public DrawingView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        paper.setColor(Color.rgb(28, 32, 42));
    }

    public void setColor(int color) { brushColor = color; brushWidth = 9f; }
    public void setEraser() { brushColor = Color.rgb(28, 32, 42); brushWidth = 30f; }
    private Paint makeBrush() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(brushColor); p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(brushWidth); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(paper.getColor());
        for (Stroke s : strokes) canvas.drawPath(s.path, s.paint);
        if (currentPath != null && currentPaint != null) canvas.drawPath(currentPath, currentPaint);
    }
    @Override public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX(), y = event.getY();
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                currentPath = new Path(); currentPath.moveTo(x, y);
                currentPaint = makeBrush(); invalidate(); return true;
            case MotionEvent.ACTION_MOVE:
                if (currentPath != null) { currentPath.lineTo(x, y); invalidate(); }
                return true;
            case MotionEvent.ACTION_UP:
                if (currentPath != null) {
                    currentPath.lineTo(x, y);
                    strokes.add(new Stroke(currentPath, currentPaint));
                    currentPath = null; currentPaint = null; invalidate();
                }
                performClick(); return true;
        }
        return true;
    }
    @Override public boolean performClick() { super.performClick(); return true; }
    public void undo() {
        if (!strokes.isEmpty()) { strokes.remove(strokes.size() - 1); invalidate(); }
        else Toast.makeText(getContext(), "Нечего отменять", Toast.LENGTH_SHORT).show();
    }
    public void clear() {
        strokes.clear(); currentPath = null; invalidate();
    }
    public void saveToGallery() {
        if (getWidth() == 0 || getHeight() == 0) return;
        Bitmap bitmap = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bitmap); draw(c);
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, "BORUN_DRAW_" + System.currentTimeMillis() + ".png");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            if (Build.VERSION.SDK_INT >= 29) values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/BORUN DRAW");
            Uri uri = getContext().getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new Exception("Не удалось создать файл");
            OutputStream out = getContext().getContentResolver().openOutputStream(uri);
            if (out == null) throw new Exception("Не удалось открыть файл");
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close(); bitmap.recycle();
            Toast.makeText(getContext(), "Рисунок сохранён в галерею", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(getContext(), "Ошибка сохранения: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
