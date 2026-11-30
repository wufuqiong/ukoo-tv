package com.ukoo.tv;

final class PlaybackRate {
    static final String[] LABELS={"0.75×","1×","1.25×","1.5×","2×"};
    private static final String[] VALUES={"0.75","1","1.25","1.5","2"};
    private PlaybackRate(){}
    static String value(int index){return index>=0&&index<VALUES.length?VALUES[index]:null;}
}
