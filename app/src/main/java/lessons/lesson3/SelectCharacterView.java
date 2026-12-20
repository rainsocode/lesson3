package lessons.lesson3;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;

public class SelectCharacterView extends View implements View.OnTouchListener {
    private Paint paint;

    int backgroundRed = 0;
    int backgroundGreen = 0;
    int backgroundBlue = 0;
    int howManyColumns =0;
    int howManyRows =0;
    int columnWidth;
    int rowHeight = 100;
    ArrayList<CheckerCharacter> currentList = new ArrayList<CheckerCharacter>();
    int selectionIndex = -1;
    MainActivity mainActivity;

    public SelectCharacterView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOnTouchListener(this);

        paint = new Paint();
        paint.setColor(Color.rgb(0x03,0xDA,0xC5));
        paint.setStyle(Paint.Style.STROKE);
        paint.setAntiAlias(true);
        paint.setStrokeWidth(3);
    }

    public void setMainActivity(MainActivity aMainActivity) {
        mainActivity = aMainActivity;
    }

    @Override
    public void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);

        int width = getMeasuredWidth();
        howManyColumns = width / 100;
        columnWidth = width / howManyColumns;
        setMeasuredDimension(width, howManyRows*rowHeight);
        // setMeasuredDimension(width, 1000);
    }

    public void setCurrentList(ArrayList<CheckerCharacter> anArrayList) {
        currentList = anArrayList;
        if (currentList.size() == 0)  howManyRows = 0;
        else  howManyRows = currentList.size() /howManyColumns +1;
        setMeasuredDimension(getWidth(), howManyRows*rowHeight);
        selectionIndex = -1;
        mainActivity.selectionChanged();
        requestLayout();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (int i=0; i < currentList.size(); i++) {
            CheckerCharacter checkerCharacter = currentList.get(i);
            int offsetX = (i %howManyColumns)*columnWidth;
            int offsetY = (i /howManyColumns)*rowHeight;
            float scaleX = (float)columnWidth / (float)(checkerCharacter.getWidth());
            float scaleY = (float)rowHeight / (float)(checkerCharacter.getHeight());

            Paint bgPaint = new Paint();
            if (i == selectionIndex)  bgPaint.setColor(Color.rgb(
                    backgroundRed + (255-backgroundRed)/2,
                    backgroundGreen + (255-backgroundGreen)/2,
                    backgroundBlue + (255-backgroundBlue)/2));
            else  bgPaint.setColor(Color.rgb(
                    backgroundRed,
                    backgroundGreen,
                    backgroundBlue));
            canvas.drawRect(offsetX, offsetY, offsetX+columnWidth, offsetY+rowHeight, bgPaint);

            for (ArrayList<Point> al : checkerCharacter.getStrokes()) {
                Path path = new Path();
                for (int j=0; j<al.size(); j++) {
                    if (j==0)  path.moveTo(al.get(j).x *scaleX +offsetX, al.get(j).y *scaleY +offsetY);
                    else  path.lineTo(al.get(j).x *scaleX +offsetX, al.get(j).y *scaleY +offsetY);
                }
                canvas.drawPath(path, paint);
            }
        }
    }

    @Override
    public boolean onTouch(View v, MotionEvent event) {

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                // タッチしたとき
                selectionIndex = -1;
                for (int i=0; i < currentList.size(); i++) {
                    int offsetX = (i %howManyColumns)*columnWidth;
                    int offsetY = (i /howManyColumns)*rowHeight;
                    if ((offsetX < event.getX()) && (event.getX() < offsetX+columnWidth)
                            && (offsetY < event.getY()) && (event.getY() < offsetY+rowHeight)) {
                        selectionIndex = i;
                        break;
                    }
                }
                mainActivity.selectionChanged();
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                // タッチしたまま動かしたとき
                break;
            case MotionEvent.ACTION_UP:
                // 指を離したとき
                break;
            default:
        }
        return true;
    }

    public int getSelectionIndex() {
        return selectionIndex;
    }

    public void setSelectionIndex(int selectionIndex) {
        this.selectionIndex = selectionIndex;
        invalidate();
    }

    public void setPaintColor(int red, int green, int blue) {
        paint.setColor(Color.rgb(red, green, blue));
    }

    public void setBackgroundColor(int red, int green, int blue) {
        backgroundRed = red;
        backgroundGreen = green;
        backgroundBlue = blue;
    }
}
