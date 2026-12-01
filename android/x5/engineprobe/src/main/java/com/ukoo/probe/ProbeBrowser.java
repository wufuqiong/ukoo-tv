package com.ukoo.probe;

import android.app.Activity;
import android.view.View;

interface ProbeBrowser {
    interface Events {
        void ready(ProbeBrowser browser,String engine,String version);
        void message(String message);
    }
    View view();
    void load(String url);
    void fixture(String html);
    void inspect(java.util.function.Consumer<String> result);
    void close();
}
