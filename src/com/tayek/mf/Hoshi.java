package com.tayek.mf;

import java.util.ArrayList;
import java.util.List;

final class Hoshi {
    static List<Point> points(int width,int height) {
        if(width!=height)return List.of();
        boolean ninePoints=width==19||width>19&&width%2==1;
        int[] coordinates=ninePoints?new int[]{3,width/2,width-4}:switch(width) {
            case 9 -> new int[]{2,4,6};
            case 13 -> new int[]{3,6,9};
            default -> new int[]{};
        };
        if(coordinates.length==0)return List.of();
        ArrayList<Point> points=new ArrayList<>();
        for(int x:coordinates)for(int y:coordinates) {
            boolean middleX=x==width/2,middleY=y==height/2;
            if(ninePoints||middleX==middleY)points.add(new Point(x,y));
        }
        return List.copyOf(points);
    }

    record Point(int x,int y) {}

    private Hoshi() {}
}
