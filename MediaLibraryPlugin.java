package com.aurex.music;

import android.Manifest;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.content.ContentUris;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

@CapacitorPlugin(name = "MediaLibrary", permissions = {
    @Permission(strings = {Manifest.permission.READ_MEDIA_AUDIO}, alias = "audio33"),
    @Permission(strings = {Manifest.permission.READ_EXTERNAL_STORAGE}, alias = "audioOld")
})
public class MediaLibraryPlugin extends Plugin {

    private String alias() {
        return Build.VERSION.SDK_INT >= 33 ? "audio33" : "audioOld";
    }

    @PluginMethod
    public void checkAccess(PluginCall call) {
        JSObject o = new JSObject();
        o.put("granted", getPermissionState(alias()) == PermissionState.GRANTED);
        call.resolve(o);
    }

    @PluginMethod
    public void requestAccess(PluginCall call) {
        if (getPermissionState(alias()) == PermissionState.GRANTED) {
            checkAccess(call);
            return;
        }
        requestPermissionForAlias(alias(), call, "permDone");
    }

    @PermissionCallback
    private void permDone(PluginCall call) {
        checkAccess(call);
    }

    @PluginMethod
    public void getAudio(PluginCall call) {
        JSArray arr = new JSArray();
        Uri base = Build.VERSION.SDK_INT >= 29
            ? MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            : MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] cols = {
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.DATA
        };
        String where = MediaStore.Audio.Media.IS_MUSIC + " != 0 AND " + MediaStore.Audio.Media.DURATION + " > 20000";
        try (Cursor c = getContext().getContentResolver().query(base, cols, where, null,
                MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC")) {
            while (c != null && c.moveToNext()) {
                long id = c.getLong(0);
                JSObject o = new JSObject();
                o.put("id", id);
                o.put("title", c.getString(1));
                o.put("artist", c.getString(2));
                o.put("album", c.getString(3));
                o.put("duration", c.getLong(4));
                String path = c.getString(5);
                o.put("path", path == null ? "" : path);
                o.put("uri", ContentUris.withAppendedId(base, id).toString());
                arr.put(o);
            }
        } catch (Exception e) {
            call.reject("Could not read music: " + e.getMessage());
            return;
        }
        JSObject r = new JSObject();
        r.put("songs", arr);
        call.resolve(r);
    }
}
