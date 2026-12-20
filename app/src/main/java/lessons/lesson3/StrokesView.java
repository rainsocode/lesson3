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
 
public class StrokesView extends View implements OnTouchListener {

  private Paint paint;

  private float scaleX, scaleY;

  private ArrayList<Path> pathList = new ArrayList<Path>();
  private Path path;

  private ArrayList<ArrayList<Point>> strokeList = new ArrayList<ArrayList <Point>>();
  private ArrayList<Point> stroke;
  private MainActivity mainActivity;

  public StrokesView(Context context, AttributeSet attrs) {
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
        // タッチしたとき
        path = new Path();
        path.moveTo(event.getX(), event.getY());
        pathList.add(path);
        stroke = new ArrayList<Point>();
        stroke.add(new Point((int) (event.getX()/scaleX), (int) (event.getY()/scaleY)));
        strokeList.add(stroke);
        break;
      case MotionEvent.ACTION_MOVE:
        // タッチしたまま動かしたとき
        path.lineTo(event.getX(), event.getY());
        stroke.add(new Point((int) (event.getX()/scaleX), (int) (event.getY()/scaleY)));
        break;
      case MotionEvent.ACTION_UP:
        // 指を離したとき
        path.lineTo(event.getX(), event.getY());
        stroke.add(new Point((int) (event.getX()/scaleX), (int) (event.getY()/scaleY)));
        patchStroke();
        if (mainActivity != null) {
          mainActivity.strokesListChanged();
        }
        break;
      default:
    }
    invalidate();
    if (mainActivity != null) {
      mainActivity.invalidateSCV();
    }
    return true;
  }

  // strokeの最初の点の座標と最後の点の座標が同一だったらlearn.cppでエラーになるので手当する
  private void patchStroke() {
    if (stroke.size() >= 2) {
      Point first = stroke.get(0);
      Point last = stroke.get(stroke.size() - 1);
      if ((first.x == last.x) && (first.y == last.y)) {
        last.x += 1;
        last.y += 1;
      }
    }
  }

  public void setMainActivity(MainActivity aMainActivity) {
    mainActivity = aMainActivity;
  }

  public ArrayList<ArrayList<Point>> getStrokeList() {
    return strokeList;
  }

  public void setCheckerCharacter(CheckerCharacter aCheckerCharacter) {
    scaleX = ((float)getWidth())/aCheckerCharacter.getWidth();
    scaleY = ((float)getHeight())/aCheckerCharacter.getHeight();
    setStrokeList(aCheckerCharacter.getStrokes());
    invalidate();
  }

  public void setStrokeList(ArrayList<ArrayList<Point>> anArrayList) {
    strokeList = anArrayList;
    pathList = new ArrayList<Path>();
    for (ArrayList<Point> al : strokeList) {
      Path path = new Path();
      for (int i=0; i<al.size(); i++) {
        if (i==0)  path.moveTo(al.get(i).x *scaleX, al.get(i).y *scaleY);
        else  path.lineTo(al.get(i).x *scaleX, al.get(i).y *scaleY);
      }
      pathList.add(path);
    }
    invalidate();
  }

  public void clearDrawings() {
    pathList.removeAll(pathList);
    strokeList.removeAll(strokeList);
    invalidate();
  }

  public void resetDrawings() {
    pathList = new ArrayList<>();
    strokeList = new ArrayList<>();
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
