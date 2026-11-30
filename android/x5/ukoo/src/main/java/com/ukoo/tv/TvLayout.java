package com.ukoo.tv;

/** Density-independent sizing for old and new TV displays. */
final class TvLayout {
    private TvLayout(){}
    static int columns(int widthDp){return Math.max(3,Math.min(7,(Math.max(480,widthDp)-64)/145));}
    static int posterHeight(int widthDp,int columns){return Math.max(120,Math.min(250,(Math.max(480,widthDp)-64)/Math.max(1,columns)*5/4));}
}
