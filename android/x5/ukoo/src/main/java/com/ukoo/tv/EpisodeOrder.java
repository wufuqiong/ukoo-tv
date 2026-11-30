package com.ukoo.tv;

import java.util.List;
import java.util.HashSet;

/** Only a unique, consecutive numbered public episode is eligible for next. */
final class EpisodeOrder {
    private EpisodeOrder(){}
    static int number(String label){
        if(label==null)return -1;
        String s=label.trim();
        if(!s.matches("(?:第)?[0-9]{1,4}(?:[集期])?"))return -1;
        try{int n=Integer.parseInt(s.replaceAll("[^0-9]",""));return n>0?n:-1;}catch(Exception e){return -1;}
    }
    static int nextIndex(List<String> labels,List<String> urls,String current){
        String key=ResumePolicy.key(current);
        if(key==null||labels==null||urls==null||labels.size()!=urls.size()||labels.size()>100)return -1;
        int number=-1,found=0;
        HashSet<Integer> numbers=new HashSet<>();
        HashSet<String> keys=new HashSet<>();
        for(int i=0;i<labels.size();i++){
            int n=number(labels.get(i));String k=ResumePolicy.key(urls.get(i));
            if(n<1||k==null||!numbers.add(n)||!keys.add(k))return -1;
            if(key.equals(k)){number=n;found++;}
        }
        if(found!=1)return -1;
        for(int i=0;i<labels.size();i++)if(number(labels.get(i))==number+1)return i;
        return -1;
    }
}
