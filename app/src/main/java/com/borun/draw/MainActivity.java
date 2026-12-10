package com.borun.draw;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import java.io.InputStream;
import android.content.Intent;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private DrawingView drawing;
    private TextView projectTitle;
    private boolean fullscreen=false;
    private int brushMode=0, layer=0, shapeMode=0;
    private final String[] brushes={"Карандаш","Маркер","Неон"};
    private final String[] shapes={"Линия","Прямоугольник","Круг","Стрелка","Треугольник","Звезда","Сердце","Скруглённый прямоугольник","Пятиугольник","Шестиугольник","Ромб","Крест"};
    private final int panel=Color.rgb(28,32,42), accent=0xff4c8dff, muted=0xff9ba7ba;
    private static final int PICK_IMAGE_REQUEST=710;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff11151d);
        getWindow().setNavigationBarColor(0xff11151d);

        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xff11151d);

        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(12),0,dp(8),0);
        header.setBackgroundColor(0xff191e28);
        TextView title=new TextView(this);
        title.setText("✦  BORUN DRAW");
        title.setTextColor(Color.WHITE); title.setTextSize(18); title.setTypeface(null,1);
        header.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));
        addHeaderButton(header,"Файл",v->showMenu("Файл"));
        addHeaderButton(header,"Правка",v->showMenu("Правка"));
        addHeaderButton(header,"Вид",v->showMenu("Вид"));
        addHeaderButton(header,"⚙ Настройки",v->showSettingsDialog());
        addHeaderButton(header,"⋮",v->showMenu("Ещё"));
        root.addView(header,new LinearLayout.LayoutParams(-1,dp(48)));

        LinearLayout menuInfo=new LinearLayout(this);
        menuInfo.setGravity(Gravity.CENTER_VERTICAL);
        menuInfo.setPadding(dp(12),0,dp(8),0);
        menuInfo.setBackgroundColor(0xff222938);
        projectTitle=new TextView(this);
        projectTitle.setText("Безымянный рисунок");
        projectTitle.setTextColor(0xffdce4f2); projectTitle.setTextSize(11);
        projectTitle.setOnClickListener(v->renameProject());
        menuInfo.addView(projectTitle,new LinearLayout.LayoutParams(0,dp(28),1));
        TextView mode=new TextView(this);
        mode.setText("● ГОТОВ К РАБОТЕ");
        mode.setTextColor(0xff72d6a0); mode.setTextSize(9);
        menuInfo.addView(mode);
        root.addView(menuInfo,new LinearLayout.LayoutParams(-1,dp(28)));

        drawing=new DrawingView(this);
        LinearLayout workspace=new LinearLayout(this);
        workspace.setOrientation(LinearLayout.HORIZONTAL);
        workspace.setPadding(dp(4),dp(4),dp(4),dp(4));
        workspace.setBackgroundColor(0xff10141c);

        LinearLayout rail=new LinearLayout(this);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setPadding(dp(2),dp(4),dp(2),dp(4));
        rail.setBackgroundColor(panel);
        addRailTool(rail,"✎","Карандаш",v->{drawing.setBrushMode(0);});
        addRailTool(rail,"▰","Ластик",v->drawing.setEraser());
        addRailTool(rail,"◩","Заливка",v->drawing.setTool(DrawingView.TOOL_FILL));
        addRailTool(rail,"⌖","Пипетка",v->drawing.setTool(DrawingView.TOOL_PICKER));
        addRailTool(rail,"T","Текст",v->showTextDialog());
        addRailTool(rail,"◇","Фигура",v->{shapeMode=(shapeMode+1)%shapes.length;drawing.setShapeMode(shapeMode);Toast.makeText(this,shapes[shapeMode],Toast.LENGTH_SHORT).show();});
        addRailTool(rail,"▦","Сетка",v->drawing.toggleGrid());
        addRailTool(rail,"↶","Отменить",v->drawing.undo());
        addRailTool(rail,"⌫","Очистить",v->drawing.clear());
        workspace.addView(rail,new LinearLayout.LayoutParams(dp(48),-1));
        LinearLayout.LayoutParams canvasParams=new LinearLayout.LayoutParams(0,-1,1);
        canvasParams.setMargins(dp(5),0,0,0);
        workspace.addView(drawing,canvasParams);
        root.addView(workspace,new LinearLayout.LayoutParams(-1,0,1));

        TextView toolLabel=sectionLabel("ИНСТРУМЕНТЫ И СЛОИ");
        root.addView(toolLabel);
        LinearLayout dock=new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setBackgroundColor(0xff191e28);
        dock.setPadding(dp(4),dp(3),dp(4),dp(3));
        addDockButton(dock,"Слой "+(layer+1),v->{layer=(layer+1)%3;drawing.setLayer(layer);((Button)v).setText("Слой "+(layer+1));});
        addDockButton(dock,"Кисть",v->{brushMode=(brushMode+1)%brushes.length;drawing.setBrushMode(brushMode);((Button)v).setText(brushes[brushMode]);});
        addDockButton(dock,"Зеркало",v->drawing.toggleMirror());
        addDockButton(dock,"Симметрия",v->drawing.toggleSymmetry());
        addDockButton(dock,"Стиль",v->drawing.cycleStrokeStyle());
        addDockButton(dock,"Прозрачность",v->showOpacityDialog());
        root.addView(horizontal(dock),new LinearLayout.LayoutParams(-1,dp(42)));

        LinearLayout actions=new LinearLayout(this);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setBackgroundColor(0xff191e28);
        actions.setPadding(dp(4),dp(2),dp(4),dp(2));
        addDockButton(actions,"Сохранить",v->drawing.saveToGallery());
        addDockButton(actions,"Галерея",v->openGallery());
        addDockButton(actions,"Экспорт",v->drawing.exportBoth());
        addDockButton(actions,"Поделиться",v->drawing.shareImage());
        addDockButton(actions,"Очистить все слои",v->confirmClearAllLayers());
        addDockButton(actions,"Фон",v->showBackgroundDialog());
        addDockButton(actions,"Масштаб 100%",v->drawing.resetZoom());
        root.addView(horizontal(actions),new LinearLayout.LayoutParams(-1,dp(40)));

        addSizeControl(root,"Кисть",9,p->drawing.setBrushSize(p+1));
        addSizeControl(root,"Ластик",30,p->drawing.setEraserSize(p+1));

        LinearLayout palettePanel=new LinearLayout(this);
        palettePanel.setOrientation(LinearLayout.VERTICAL);
        palettePanel.setBackgroundColor(0xff191e28);
        TextView colorTitle=sectionLabel("ЦВЕТ");
        palettePanel.addView(colorTitle);
        LinearLayout palette=new LinearLayout(this);
        palette.setGravity(Gravity.CENTER);
        palette.setPadding(dp(5),dp(2),dp(5),dp(5));
        int[] colors={Color.WHITE,Color.BLACK,Color.RED,0xffff9800,Color.YELLOW,Color.GREEN,Color.CYAN,0xff2196f3,0xff9c27b0,0xffff4081};
        for(int color:colors){
            View swatch=new View(this);
            android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
            shape.setColor(color); shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            shape.setStroke(dp(2),0xff626d80); swatch.setBackground(shape);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(25),dp(25));
            p.setMargins(dp(5),0,dp(5),0);
            swatch.setOnClickListener(v->drawing.setColor(color));
            palette.addView(swatch,p);
        }
        palettePanel.addView(palette);
        root.addView(palettePanel,new LinearLayout.LayoutParams(-1,dp(58)));

        TextView status=new TextView(this);
        status.setText("BORUN DRAW  •  Масштабирование двумя пальцами  •  PNG / JPG");
        status.setTextColor(muted); status.setTextSize(9);
        status.setGravity(Gravity.CENTER);
        status.setBackgroundColor(0xff11151d);
        root.addView(status,new LinearLayout.LayoutParams(-1,dp(20)));
        setContentView(root);
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==PICK_IMAGE_REQUEST&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
            try(InputStream in=getContentResolver().openInputStream(data.getData())){Bitmap bitmap=BitmapFactory.decodeStream(in);if(bitmap!=null)drawing.setImportedImage(bitmap);else Toast.makeText(this,"Не удалось открыть изображение",Toast.LENGTH_SHORT).show();}
            catch(Exception e){Toast.makeText(this,"Ошибка открытия изображения",Toast.LENGTH_SHORT).show();}
        }
    }
    private void pickImage(){Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");startActivityForResult(Intent.createChooser(i,"Выбрать изображение"),PICK_IMAGE_REQUEST);}

    private void confirmClearAllLayers(){
        new AlertDialog.Builder(this).setTitle("Удалить всё со всех слоёв?").setMessage("Будут удалены все рисунки, текст и добавленное фото. Это действие нельзя отменить.").setNegativeButton("Отмена",null).setPositiveButton("Удалить всё",(dialog,which)->{drawing.clearAll();layer=0;drawing.setLayer(0);Toast.makeText(this,"Все слои очищены",Toast.LENGTH_SHORT).show();}).show();
    }


    private void showSettingsDialog(){
        String[] groups={"1. Проект и файлы","2. Инструменты рисования","3. Слои","4. Фото и эффекты","5. Холст и отображение","6. Масштаб и экран","7. Текст, история и информация","8. Новые инструменты"};
        new AlertDialog.Builder(this).setTitle("⚙ Настройки BORUN DRAW")
            .setItems(groups,(d,w)->showSettingsGroup(w)).show();
    }
    private void showSettingsGroup(int group){
        String[] items;
        switch(group){
            case 0: items=new String[]{"Переименовать проект","Создать новый холст","Открыть галерею","Сохранить PNG в галерею","Экспорт PNG и JPG","Экспорт JPG с качеством","Поделиться рисунком"}; break;
            case 1: items=new String[]{"Карандаш","Маркер","Неоновая кисть","Ластик","Заливка","Пипетка","Добавить текст","Выбрать фигуру","Размер кисти","Размер ластика","Прозрачность кисти","Стиль линии","Поменять основной и фоновый цвета","Сбросить настройки кисти"}; break;
            case 2: items=new String[]{"Выбрать слой 1","Выбрать слой 2","Выбрать слой 3","Создать пустой слой","Дублировать слой","Показать / скрыть слой","Заблокировать / разблокировать слой","Переименовать слой","Переместить слой вверх","Переместить слой вниз","Прозрачность слоя","Объединить слой вниз","Объединить все слои","Очистить текущий слой","Очистить все слои"}; break;
            case 3: items=new String[]{"Добавить фото","Удалить добавленное фото","Повернуть фото влево","Повернуть фото вправо","Отразить фото по горизонтали","Отразить фото по вертикали","Обрезать фото квадратом","Вписать фото в холст","Увеличить фото","Уменьшить фото","Фильтр: оригинал","Фильтр: чёрно-белый","Фильтр: сепия","Фильтр: негатив","Фильтр: винтаж","Фильтр: холодный","Яркость +25","Яркость −25","Контрастность +","Контрастность −","Насыщенность +","Насыщенность −","Сбросить эффекты фото"}; break;
            case 4: items=new String[]{"Выбрать цвет фона","Сетка: включить / выключить","Размер сетки","Цвет сетки","Зеркальное рисование","Симметричное рисование","Линейки","Рамка холста"}; break;
            case 5: items=new String[]{"Увеличить масштаб","Уменьшить масштаб","Масштаб 50%","Масштаб 100%","Масштаб 150%","Масштаб 200%","Сбросить масштаб","Полноэкранный режим"}; break;
            case 6: items=new String[]{"Отменить действие","Повторить действие","Удалить весь текст","Размер текста","Информация о холсте"}; break;
            default: items=new String[]{"Пятиугольник","Шестиугольник","Ромб","Крест","Прозрачность кисти","Форма кончика кисти","Выбрать фон холста","Свой цвет фона","Повернуть фото на 180°","Сбросить положение фото","Сбросить настройки кисти","Сохранить PNG"}; break;
        }
        new AlertDialog.Builder(this).setTitle(groupsTitle(group)).setItems(items,(d,w)->runSettingsAction(group,w)).setNegativeButton("Назад",(d,w)->showSettingsDialog()).show();
    }
    private String groupsTitle(int group){
        return new String[]{"Проект и файлы","Инструменты рисования","Слои","Фото и эффекты","Холст и отображение","Масштаб и экран","Текст, история и информация"}[group];
    }
    private void runSettingsAction(int g,int n){
        if(g==0){
            switch(n){case 0:renameProject();break;case 1:new AlertDialog.Builder(this).setTitle("Новый холст?").setMessage("Текущий рисунок будет очищен.").setNegativeButton("Отмена",null).setPositiveButton("Создать",(a,b)->{drawing.clearAll();layer=0;drawing.setLayer(0);projectTitle.setText("Новый рисунок");}).show();break;case 2:openGallery();break;case 3:drawing.saveToGallery();break;case 4:drawing.exportBoth();break;case 5:showJpegQualityDialog();break;case 6:drawing.shareImage();break;}
        }else if(g==1){
            switch(n){case 0:brushMode=0;drawing.setBrushMode(0);break;case 1:brushMode=1;drawing.setBrushMode(1);break;case 2:brushMode=2;drawing.setBrushMode(2);break;case 3:drawing.setEraser();break;case 4:drawing.setTool(DrawingView.TOOL_FILL);break;case 5:drawing.setTool(DrawingView.TOOL_PICKER);break;case 6:showTextDialog();break;case 7:new AlertDialog.Builder(this).setTitle("Выбрать фигуру").setItems(shapes,(a,b)->{shapeMode=b;drawing.setShapeMode(b);}).show();break;case 8:showBrushSizeDialog(false);break;case 9:showBrushSizeDialog(true);break;case 10:showOpacityDialog();break;case 11:drawing.cycleStrokeStyle();break;case 12:drawing.swapColors();break;case 13:drawing.resetBrushSettings();brushMode=0;break;}
        }else if(g==2){
            switch(n){case 0:layer=0;drawing.setLayer(0);break;case 1:layer=1;drawing.setLayer(1);break;case 2:layer=2;drawing.setLayer(2);break;case 3:drawing.startBlankLayer();layer=(layer+1)%3;break;case 4:drawing.duplicateLayer();break;case 5:drawing.toggleActiveLayerVisibility();break;case 6:drawing.toggleActiveLayerLock();break;case 7:showRenameLayerDialog();break;case 8:drawing.moveActiveLayer(1);layer=(layer+1)%3;break;case 9:drawing.moveActiveLayer(-1);layer=(layer+2)%3;break;case 10:showLayerOpacityDialog();break;case 11:drawing.mergeLayerDown();break;case 12:new AlertDialog.Builder(this).setTitle("Объединить все слои?").setNegativeButton("Отмена",null).setPositiveButton("Объединить",(a,b)->{drawing.mergeAllLayers();layer=0;}).show();break;case 13:new AlertDialog.Builder(this).setTitle("Очистить текущий слой?").setNegativeButton("Отмена",null).setPositiveButton("Очистить",(a,b)->drawing.clear()).show();break;case 14:confirmClearAllLayers();break;}
        }else if(g==3){
            switch(n){case 0:pickImage();break;case 1:drawing.removeImportedImage();break;case 2:drawing.rotateImage(-90);break;case 3:drawing.rotateImage(90);break;case 4:drawing.flipImageHorizontal();break;case 5:drawing.flipImageVertical();break;case 6:drawing.cropImageSquare();break;case 7:drawing.fitImageToCanvas();break;case 8:drawing.zoomImage(1.15f);break;case 9:drawing.zoomImage(0.87f);break;case 10:drawing.setImageFilter(0);break;case 11:drawing.setImageFilter(1);break;case 12:drawing.setImageFilter(2);break;case 13:drawing.setImageFilter(3);break;case 14:drawing.setImageFilter(4);break;case 15:drawing.setImageFilter(5);break;case 16:drawing.adjustImageBrightness(25);break;case 17:drawing.adjustImageBrightness(-25);break;case 18:drawing.adjustImageContrast(1.25f);break;case 19:drawing.adjustImageContrast(0.8f);break;case 20:drawing.adjustImageSaturation(1.25f);break;case 21:drawing.adjustImageSaturation(0.75f);break;case 22:drawing.resetImageAdjustments();break;}
        }else if(g==4){
            switch(n){case 0:showBackgroundDialog();break;case 1:drawing.toggleGrid();break;case 2:showGridSpacingDialog();break;case 3:drawing.toggleGridColor();break;case 4:drawing.toggleMirror();break;case 5:drawing.toggleSymmetry();break;case 6:drawing.toggleRulers();break;case 7:drawing.toggleCanvasBorder();break;}
        }else if(g==5){
            switch(n){case 0:drawing.zoomBy(1.2f);break;case 1:drawing.zoomBy(0.83f);break;case 2:drawing.zoomPreset(0.5f);break;case 3:drawing.zoomPreset(1f);break;case 4:drawing.zoomPreset(1.5f);break;case 5:drawing.zoomPreset(2f);break;case 6:drawing.resetZoom();break;case 7:toggleFullscreen();break;}
        }else if(g==6){
            switch(n){case 0:drawing.undo();break;case 1:drawing.redo();break;case 2:drawing.clearTexts();break;case 3:showTextSizeDialog();break;case 4:new AlertDialog.Builder(this).setTitle("Информация о холсте").setMessage(drawing.canvasInfo()).setPositiveButton("ОК",null).show();break;}
        }else{
            switch(n){case 0:case 1:case 2:case 3:shapeMode=8+n;drawing.setShapeMode(shapeMode);break;case 4:showBrushOpacityDialog();break;case 5:drawing.cycleBrushCap();break;case 6:showBackgroundPresetsDialog();break;case 7:showCustomBackgroundDialog();break;case 8:drawing.rotateImage(180);break;case 9:drawing.fitImageToCanvas();break;case 10:drawing.resetBrushSettings();brushMode=0;break;case 11:drawing.saveToGallery();break;}
        }
    }

    private void showBrushOpacityDialog(){
        SeekBar bar=new SeekBar(this);bar.setMax(100);bar.setProgress(100);
        new AlertDialog.Builder(this).setTitle("Прозрачность кисти")
            .setMessage("Выбери значение от 0 до 100%")
            .setView(bar).setNegativeButton("Отмена",null)
            .setPositiveButton("Применить",(d,w)->drawing.setBrushOpacity(bar.getProgress())).show();
    }
    private void showBackgroundPresetsDialog(){
        String[] names={"Тёмный","Белый","Чёрный","Светло-голубой","Кремовый","Светло-зелёный"};
        new AlertDialog.Builder(this).setTitle("Фон холста").setItems(names,(d,w)->drawing.setBackgroundPreset(w)).show();
    }
    private void showCustomBackgroundDialog(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        SeekBar red=new SeekBar(this),green=new SeekBar(this),blue=new SeekBar(this);
        red.setMax(255);green.setMax(255);blue.setMax(255);
        red.setProgress(28);green.setProgress(32);blue.setProgress(42);
        box.addView(sectionLabel("КРАСНЫЙ"));box.addView(red);
        box.addView(sectionLabel("ЗЕЛЁНЫЙ"));box.addView(green);
        box.addView(sectionLabel("СИНИЙ"));box.addView(blue);
        new AlertDialog.Builder(this).setTitle("Свой цвет фона").setView(box)
            .setNegativeButton("Отмена",null)
            .setPositiveButton("Применить",(d,w)->drawing.setPaperColor(Color.rgb(red.getProgress(),green.getProgress(),blue.getProgress()))).show();
    }

    private void showBrushSizeDialog(boolean eraser){
        SeekBar bar=new SeekBar(this);bar.setMax(59);bar.setProgress(eraser?29:8);
        new AlertDialog.Builder(this).setTitle(eraser?"Размер ластика":"Размер кисти").setView(bar)
            .setNegativeButton("Отмена",null).setPositiveButton("Применить",(d,w)->{if(eraser)drawing.setEraserSize(bar.getProgress()+1);else drawing.setBrushSize(bar.getProgress()+1);}).show();
    }

    private void showMenu(String menu) {
        String[] items;
        if(menu.equals("Файл")) items=new String[]{"Открыть галерею","Сохранить в галерею","Экспорт PNG и JPG","Поделиться рисунком"};
        else if(menu.equals("Правка")) items=new String[]{"Отменить действие","Очистить текущий слой","Очистить все слои"};
        else if(menu.equals("Вид")) items=new String[]{"Показать / скрыть сетку","Сбросить масштаб","Выбрать цвет фона"};
        else items=new String[]{"Переименовать проект","Новый холст","Полноэкранный режим","Свой цвет","Дублировать слой","Объединить слой вниз","Очистить текущий слой","Увеличить масштаб","Уменьшить масштаб","Размер сетки","Повторить действие","Создать пустой слой","Показать / скрыть слой","Заблокировать / разблокировать слой","Переименовать слой","Переместить слой вверх","Переместить слой вниз","Объединить все слои","Прозрачность слоя","Удалить весь текст","Размер текста","Выбрать кисть","Выбрать фигуру","Сбросить настройки кисти","Поменять основной и фоновый цвета","Масштаб 50%","Масштаб 100%","Масштаб 150%","Масштаб 200%","Показать / скрыть линейки","Показать / скрыть рамку холста","Изменить цвет сетки","Информация о холсте","Включить / выключить сетку","Зеркальное рисование","Симметричное рисование","Стиль линии","Цвет фона","Экспорт JPG с качеством","Сохранить PNG","Популярные инструменты"};
        new AlertDialog.Builder(this).setTitle(menu).setItems(items,(d,w)->{
            if(menu.equals("Файл")){if(w==0)openGallery();else if(w==1)drawing.saveToGallery();else if(w==2)drawing.exportBoth();else drawing.shareImage();}
            else if(menu.equals("Правка")){if(w==0)drawing.undo();else if(w==1)drawing.clear();else confirmClearAllLayers();}
            else if(menu.equals("Вид")){if(w==0)drawing.toggleGrid();else if(w==1)drawing.resetZoom();else showBackgroundDialog();}
            else if(w==0)renameProject();
            else if(w==1)new AlertDialog.Builder(this).setTitle("Создать новый холст?").setMessage("Текущий рисунок будет очищен.").setNegativeButton("Отмена",null).setPositiveButton("Создать",(a,b)->{drawing.clearAll();projectTitle.setText("Новый рисунок");}).show();
            else if(w==2)toggleFullscreen();
            else if(w==3)showCustomColorDialog();
            else if(w==4)drawing.duplicateLayer();
            else if(w==5)drawing.mergeLayerDown();
            else if(w==6)new AlertDialog.Builder(this).setTitle("Очистить слой?").setMessage("Содержимое выбранного слоя будет удалено.").setNegativeButton("Отмена",null).setPositiveButton("Очистить",(a,b)->drawing.clear()).show();
            else if(w==7)drawing.zoomBy(1.2f);
            else if(w==8)drawing.zoomBy(0.83f);
            else if(w==9)showGridSpacingDialog();
            else if(w==40)showPopularToolsDialog();
            else handleExtraFeature(w-10);
        }).show();
    }


    private void renameProject(){
        EditText input=new EditText(this);
        input.setSingleLine(true);
        input.setText(projectTitle.getText().toString());
        new AlertDialog.Builder(this).setTitle("Название проекта").setView(input)
            .setNegativeButton("Отмена",null)
            .setPositiveButton("Сохранить",(d,w)->{String name=input.getText().toString().trim();if(!name.isEmpty())projectTitle.setText(name);})
            .show();
    }
    private void toggleFullscreen(){
        fullscreen=!fullscreen;
        int flags=fullscreen?(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY):View.SYSTEM_UI_FLAG_VISIBLE;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        Toast.makeText(this,fullscreen?"Полноэкранный режим включён":"Обычный режим",Toast.LENGTH_SHORT).show();
    }
    private void showCustomColorDialog(){
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        SeekBar red=new SeekBar(this),green=new SeekBar(this),blue=new SeekBar(this);
        red.setMax(255);green.setMax(255);blue.setMax(255);
        red.setProgress(70);green.setProgress(145);blue.setProgress(255);
        box.addView(sectionLabel("КРАСНЫЙ"));box.addView(red);
        box.addView(sectionLabel("ЗЕЛЁНЫЙ"));box.addView(green);
        box.addView(sectionLabel("СИНИЙ"));box.addView(blue);
        new AlertDialog.Builder(this).setTitle("Свой цвет кисти").setView(box)
            .setNegativeButton("Отмена",null)
            .setPositiveButton("Применить",(d,w)->drawing.setColor(Color.rgb(red.getProgress(),green.getProgress(),blue.getProgress())))
            .show();
    }
    private void showGridSpacingDialog(){
        String[] sizes={"Мелкая — 20","Обычная — 32","Крупная — 48","Очень крупная — 64"};
        float[] values={20,32,48,64};
        new AlertDialog.Builder(this).setTitle("Размер сетки").setItems(sizes,(d,w)->drawing.setGridSpacing(values[w])).show();
    }


    private void handleExtraFeature(int n){
        switch(n){
            case 0: drawing.redo(); break;
            case 1: drawing.startBlankLayer(); layer=(layer+1)%3; break;
            case 2: drawing.toggleActiveLayerVisibility(); break;
            case 3: drawing.toggleActiveLayerLock(); break;
            case 4: showRenameLayerDialog(); break;
            case 5: drawing.moveActiveLayer(1); layer=(layer+1)%3; break;
            case 6: drawing.moveActiveLayer(-1); layer=(layer+2)%3; break;
            case 7: new AlertDialog.Builder(this).setTitle("Объединить все слои?").setMessage("Все рисунки будут собраны в первом слое.").setNegativeButton("Отмена",null).setPositiveButton("Объединить",(d,w)->{drawing.mergeAllLayers();layer=0;}).show(); break;
            case 8: showLayerOpacityDialog(); break;
            case 9: new AlertDialog.Builder(this).setTitle("Удалить весь текст?").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(d,w)->drawing.clearTexts()).show(); break;
            case 10: showTextSizeDialog(); break;
            case 11: new AlertDialog.Builder(this).setTitle("Выбрать кисть").setItems(brushes,(d,w)->{brushMode=w;drawing.setBrushSelection(w);}).show(); break;
            case 12: new AlertDialog.Builder(this).setTitle("Выбрать фигуру").setItems(shapes,(d,w)->{shapeMode=w;drawing.setShapeSelection(w);}).show(); break;
            case 13: drawing.resetBrushSettings(); brushMode=0; Toast.makeText(this,"Настройки кисти сброшены",Toast.LENGTH_SHORT).show(); break;
            case 14: drawing.swapColors(); break;
            case 15: drawing.zoomPreset(0.5f); break;
            case 16: drawing.zoomPreset(1f); break;
            case 17: drawing.zoomPreset(1.5f); break;
            case 18: drawing.zoomPreset(2f); break;
            case 19: drawing.toggleRulers(); break;
            case 20: drawing.toggleCanvasBorder(); break;
            case 21: drawing.toggleGridColor(); break;
            case 22: new AlertDialog.Builder(this).setTitle("Информация о холсте").setMessage(drawing.canvasInfo()).setPositiveButton("ОК",null).show(); break;
            case 23: drawing.toggleGrid(); break;
            case 24: drawing.toggleMirror(); break;
            case 25: drawing.toggleSymmetry(); break;
            case 26: drawing.cycleStrokeStyle(); break;
            case 27: showBackgroundDialog(); break;
            case 28: showJpegQualityDialog(); break;
            case 29: drawing.saveToGallery(); break;
        }
    }

    private void showPopularToolsDialog(){
        String[] items={"Добавить фото на холст","Удалить добавленное фото","Повернуть фото влево","Повернуть фото вправо","Отразить фото по горизонтали","Отразить фото по вертикали","Обрезать фото квадратом","Вписать фото в холст","Увеличить фото","Уменьшить фото","Оригинальные цвета фото","Чёрно-белый фильтр","Сепия","Негатив","Винтажный фильтр","Холодный фильтр","Яркость +25","Яркость −25","Контрастность +","Контрастность −","Насыщенность +","Насыщенность −","Сбросить настройки фото","Фигура: треугольник","Фигура: звезда","Фигура: сердце","Фигура: скруглённый прямоугольник","Добавить текст","Белый фон холста","Сбросить масштаб"};
        new AlertDialog.Builder(this).setTitle("30 популярных инструментов").setItems(items,(d,w)->handlePopularTool(w)).show();
    }
    private void handlePopularTool(int n){
        switch(n){
            case 0: pickImage(); break;
            case 1: drawing.removeImportedImage(); break;
            case 2: drawing.rotateImage(-90); break;
            case 3: drawing.rotateImage(90); break;
            case 4: drawing.flipImageHorizontal(); break;
            case 5: drawing.flipImageVertical(); break;
            case 6: drawing.cropImageSquare(); break;
            case 7: drawing.fitImageToCanvas(); break;
            case 8: drawing.zoomImage(1.15f); break;
            case 9: drawing.zoomImage(0.87f); break;
            case 10: drawing.setImageFilter(0); break;
            case 11: drawing.setImageFilter(1); break;
            case 12: drawing.setImageFilter(2); break;
            case 13: drawing.setImageFilter(3); break;
            case 14: drawing.setImageFilter(4); break;
            case 15: drawing.setImageFilter(5); break;
            case 16: drawing.adjustImageBrightness(25); break;
            case 17: drawing.adjustImageBrightness(-25); break;
            case 18: drawing.adjustImageContrast(1.25f); break;
            case 19: drawing.adjustImageContrast(0.8f); break;
            case 20: drawing.adjustImageSaturation(1.25f); break;
            case 21: drawing.adjustImageSaturation(0.75f); break;
            case 22: drawing.resetImageAdjustments(); break;
            case 23: drawing.setShapeMode(4); break;
            case 24: drawing.setShapeMode(5); break;
            case 25: drawing.setShapeMode(6); break;
            case 26: drawing.setShapeMode(7); break;
            case 27: showTextDialog(); break;
            case 28: drawing.setBackgroundPreset(1); break;
            case 29: drawing.resetZoom(); break;
        }
    }
    private void showRenameLayerDialog(){
        EditText input=new EditText(this);input.setSingleLine(true);input.setText(drawing.getActiveLayerName());
        new AlertDialog.Builder(this).setTitle("Название слоя").setView(input).setNegativeButton("Отмена",null)
            .setPositiveButton("Сохранить",(d,w)->drawing.renameActiveLayer(input.getText().toString())).show();
    }
    private void showLayerOpacityDialog(){
        SeekBar bar=new SeekBar(this);bar.setMax(100);bar.setProgress(100);
        new AlertDialog.Builder(this).setTitle("Прозрачность активного слоя").setView(bar)
            .setNegativeButton("Отмена",null).setPositiveButton("Применить",(d,w)->drawing.setLayerOpacity(bar.getProgress())).show();
    }
    private void showJpegQualityDialog(){
        SeekBar bar=new SeekBar(this);bar.setMax(60);bar.setProgress(52);
        TextView hint=new TextView(this);hint.setText("Качество JPG: 40–100%");
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(18),dp(8),dp(18),dp(4));box.addView(hint);box.addView(bar);
        new AlertDialog.Builder(this).setTitle("Экспорт JPG").setView(box).setNegativeButton("Отмена",null)
            .setPositiveButton("Экспорт",(d,w)->drawing.exportJpeg(bar.getProgress()+40)).show();
    }
    private void openGallery(){
        try{Intent i=new Intent(Intent.ACTION_VIEW,MediaStore.Images.Media.EXTERNAL_CONTENT_URI);i.setType("image/*");startActivity(i);}
        catch(Exception e){Toast.makeText(this,"Галерея недоступна",Toast.LENGTH_SHORT).show();}
    }
    private void showTextDialog(){
        EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Напиши текст");
        new AlertDialog.Builder(this).setTitle("Добавить текст").setView(input)
            .setPositiveButton("Далее",(d,w)->{String value=input.getText().toString().trim();if(!value.isEmpty()){drawing.setPendingText(value);Toast.makeText(this,"Нажми на холст, чтобы поставить текст",Toast.LENGTH_LONG).show();}})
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
    private TextView sectionLabel(String text){
        TextView t=new TextView(this);t.setText(text);t.setTextColor(muted);t.setTextSize(9);t.setPadding(dp(10),dp(3),dp(6),0);return t;
    }
    private HorizontalScrollView horizontal(View child){
        HorizontalScrollView scroll=new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);scroll.setFillViewport(false);scroll.addView(child);return scroll;
    }
    private void addHeaderButton(LinearLayout row,String label,View.OnClickListener action){
        Button b=new Button(this);b.setText(label);b.setTextSize(9);b.setAllCaps(false);b.setMinWidth(0);b.setPadding(dp(3),0,dp(3),0);
        b.setTextColor(0xffe0e7f2);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff30394a));
        b.setOnClickListener(action);row.addView(b,new LinearLayout.LayoutParams(-2,dp(34)));
    }
    private void addRailTool(LinearLayout rail,String symbol,String label,View.OnClickListener action){
        Button b=new Button(this);b.setText(symbol);b.setTextSize(17);b.setAllCaps(false);b.setMinWidth(0);b.setPadding(0,0,0,0);
        b.setTextColor(Color.WHITE);b.setContentDescription(label);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff30394a));b.setOnClickListener(action);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(42));p.setMargins(0,dp(2),0,dp(2));rail.addView(b,p);
    }
    private void addDockButton(LinearLayout row,String label,View.OnClickListener action){
        Button b=new Button(this);b.setText(label);b.setTextSize(9);b.setAllCaps(false);b.setMinWidth(dp(68));b.setPadding(dp(5),0,dp(5),0);
        b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff30394a));b.setOnClickListener(action);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(34));p.setMargins(dp(2),0,dp(2),0);row.addView(b,p);
    }
    private interface SizeListener { void onSizeChanged(int progress); }
    private void addSizeControl(LinearLayout root,String label,int initial,SizeListener listener){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),0,dp(12),0);row.setBackgroundColor(0xff191e28);
        TextView name=new TextView(this);name.setText(label);name.setTextColor(0xffcbd4e4);name.setTextSize(10);
        row.addView(name,new LinearLayout.LayoutParams(dp(58),dp(28)));
        SeekBar bar=new SeekBar(this);bar.setMax(59);bar.setProgress(initial-1);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar s,int p,boolean f){listener.onSizeChanged(p);}
            @Override public void onStartTrackingTouch(SeekBar s){}
            @Override public void onStopTrackingTouch(SeekBar s){}
        });
        row.addView(bar,new LinearLayout.LayoutParams(0,dp(28),1));root.addView(row,new LinearLayout.LayoutParams(-1,dp(30)));
    }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
}