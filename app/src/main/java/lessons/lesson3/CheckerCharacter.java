
package lessons.lesson3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import android.graphics.*;

class CheckerCharacter  {
    static List<List<String>> pairs = Arrays.asList(
            Arrays.asList(":", "_colon"),
            Arrays.asList("(", "_left_paren"),
            Arrays.asList(")", "_right_paren")
    );

    static public String replacePunctuations(String aString) {
        for (List<String> pair : pairs) {
                if (aString.equals(pair.get(1)))
                {return pair.get(0);}
        }
        return aString;
    }

    static public String reversePunctuations(String aString) {
        for (List<String> pair : pairs) {
            if (aString.equals(pair.get(0)))
            {return pair.get(1);}
        }
        return aString;
    }

    private String body;
    private int width, height;
    private ArrayList<ArrayList<Point>> strokes = new ArrayList<ArrayList<Point>>();

    public void setBody(String aString) {
        body = aString;
    }

    public void setWidth(int anInteger) {
        width = anInteger;
    }

    public void setHeight(int anInteger) {
        height = anInteger;
    }

    public void setStrokes(ArrayList<ArrayList<Point>> anArrayList) {
        strokes = anArrayList;
    }

    public String getBody() {
        return body;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public ArrayList<ArrayList<Point>> getStrokes() {
        return strokes;
    }

    public void addStroke(ArrayList<Point> aStroke) {
        System.out.println("addStroke(ArrayList<Point> aStroke)");
        strokes.add(aStroke);
    }

    public void addStroke(int position, ArrayList<Point> aStroke) {
        System.out.println("addStroke(int position, ArrayList<Point> aStroke)");
        strokes.add(position, aStroke);
    }

    public void deleteStroke(int position) {
        strokes.remove(position);
    }



}
