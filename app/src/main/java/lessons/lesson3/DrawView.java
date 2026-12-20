package lessons.lesson3;

import java.util.ArrayList;
 
import android.content.Context;
import android.util.AttributeSet;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;

import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnTouchListener;
 
public class DrawView extends View implements OnTouchListener {

  private Paint paint;

  private ArrayList<Path> pathList = new ArrayList<Path>();
  private Path path;

  private ArrayList<ArrayList<Point>> strokeList = new ArrayList<ArrayList <Point>>();
  private ArrayList<Point> stroke;
  private DrawCharacterIME drawCharacterIME;

  public DrawView(Context context, AttributeSet attrs) {
    super(context, attrs);
    setOnTouchListener(this);

    paint = new Paint();
    paint.setColor(Color.rgb(0x03,0xDA,0xC5));
    paint.setStyle(Paint.Style.STROKE);
    paint.setAntiAlias(true);
    paint.setStrokeWidth(10);
  }

  public void setPaintColor(int r, int g, int b) {
      paint.setColor(Color.rgb(r, g, b));
      invalidate();
  }

  public void setStrokeThickness(int thickness) {
      paint.setStrokeWidth(thickness);
      invalidate();
  }

  @Override
  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    for (Path path : pathList) {
      canvas.drawPath(path, paint);
    }
  }

  @Override
  public boolean onTouch(View v, MotionEvent event) {

    switch (event.getAction()) {
      case MotionEvent.ACTION_DOWN:
        // Notify IME that user has started drawing a new stroke.
        if (drawCharacterIME != null) {
            drawCharacterIME.userIsDrawing();
        }

        // タッチしたとき
        path = new Path();
        path.moveTo(event.getX(), event.getY());
        pathList.add(path);
        stroke = new ArrayList<Point>();
        stroke.add(new Point((int) event.getX(), (int) event.getY()));
        strokeList.add(stroke);
        break;
      case MotionEvent.ACTION_MOVE:
        // タッチしたまま動かしたとき
        path.lineTo(event.getX(), event.getY());
        stroke.add(new Point((int) event.getX(), (int) event.getY()));
        break;
      case MotionEvent.ACTION_UP:
        // 指を離したとき
        path.lineTo(event.getX(), event.getY());
        stroke.add(new Point((int) event.getX(), (int) event.getY()));
        if (drawCharacterIME != null) {
            drawCharacterIME.strokeListChanged();
        }
        break;
      default:
    }
    invalidate();
    return true;
  }

  public void setDrawCharacterIME(DrawCharacterIME aDrawCharacterIME) {
    drawCharacterIME = aDrawCharacterIME;
  }

  public ArrayList<ArrayList<Point>> getStrokeList() {
    return strokeList;
  }

  public void clearDrawings() {
    pathList = new ArrayList<Path>();
    strokeList = new ArrayList<ArrayList <Point>>();
    invalidate();
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);

    int height = getMeasuredHeight();
    int width = getMeasuredWidth();

    if (width > (height*1.1)) {
      // widthとheightに同じ値を指定することで正方形！
      // super.onMeasure(heightMeasureSpec, heightMeasureSpec);
      setMeasuredDimension(height, height);
    }
  }
}
