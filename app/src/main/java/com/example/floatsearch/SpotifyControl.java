package com.example.floatsearch;

import android.content.Context;
import android.media.AudioManager;
import android.view.KeyEvent;

/** Нажимает медиакнопки, как гарнитура. Их получает плеер, игравший последним. */
class SpotifyControl {
    private final AudioManager audio;

    SpotifyControl(Context context) {
        audio = context.getSystemService(AudioManager.class);
    }

    void toggle() {
        press(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
    }

    void next() {
        press(KeyEvent.KEYCODE_MEDIA_NEXT);
    }

    private void press(int code) {
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }
}
