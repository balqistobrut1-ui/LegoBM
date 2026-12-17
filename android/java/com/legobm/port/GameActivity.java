package com.legobm.port;

import android.os.Bundle;
import android.view.ViewGroup;
import org.libsdl.app.SDLActivity;

public class GameActivity extends SDLActivity {
    @Override protected String[] getLibraries() { return new String[] {"SDL2", "main"}; }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        addContentView(new TouchPad(this), new ViewGroup.LayoutParams(-1, -1));
    }
}
