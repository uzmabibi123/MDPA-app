package com.example.mdpa_app;


import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "mdpa.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE = "projects";
    private static final String COL_ID = "id";
    private static final String COL_TITLE = "title";
    private static final String COL_TYPE = "type";
    private static final String COL_CONTENT = "content";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT, "
                + COL_TYPE + " TEXT, "
                + COL_CONTENT + " TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    public long addProject(String title, String type, String content) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_TITLE, title);
        cv.put(COL_TYPE, type);
        cv.put(COL_CONTENT, content);
        return db.insert(TABLE, null, cv);
    }

    public List<Project> getProjects(String type) {
        List<Project> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.query(TABLE, null, COL_TYPE + "=?", new String[]{type},
                null, null, COL_ID + " DESC");
        while (c.moveToNext()) {
            list.add(new Project(
                    c.getInt(c.getColumnIndexOrThrow(COL_ID)),
                    c.getString(c.getColumnIndexOrThrow(COL_TITLE)),
                    c.getString(c.getColumnIndexOrThrow(COL_TYPE)),
                    c.getString(c.getColumnIndexOrThrow(COL_CONTENT))));
        }
        c.close();
        return list;
    }

    public int updateProject(int id, String title, String content) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_TITLE, title);
        cv.put(COL_CONTENT, content);
        return db.update(TABLE, cv, COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    public int deleteProject(int id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE, COL_ID + "=?", new String[]{String.valueOf(id)});
    }
}