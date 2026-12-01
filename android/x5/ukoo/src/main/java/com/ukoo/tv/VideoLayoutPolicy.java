package com.ukoo.tv;

/** Fit an existing decoded video into a viewport without cropping or changing quality. */
final class VideoLayoutPolicy {
    private VideoLayoutPolicy(){}
    static int[] fit(int width,int height,int videoWidth,int videoHeight){
        if(width<=0||height<=0||videoWidth<=0||videoHeight<=0)return null;
        double scale=Math.min((double)width/videoWidth,(double)height/videoHeight);
        return new int[]{Math.max(1,Math.min(width,(int)Math.round(videoWidth*scale))),
            Math.max(1,Math.min(height,(int)Math.round(videoHeight*scale)))};
    }
    static boolean stopCatalogue(int status){return status==401||status==403||status==429;}
}
