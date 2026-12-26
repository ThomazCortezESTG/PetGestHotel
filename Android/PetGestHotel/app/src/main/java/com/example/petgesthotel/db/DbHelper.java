package com.example.petgesthotel.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DbHelper extends SQLiteOpenHelper {

    //Nome do ficheiro .db e versão
    public static final int DATABASE_VERSION = 1;
    public static final String DATABASE_NAME = "PetGestHotel.db";

    //Constantes da tabela e das 11 colunas
    public static final String TABLE_ANIMAIS = "animais";
    public static final String COL_ID = "id";
    public static final String COL_NOME = "nome";
    public static final String COL_DATA = "data";
    public static final String COL_ID_RACA_PRINCIPAL = "id_raca_principal";
    public static final String COL_ID_RACA_SECUNDARIA = "id_raca_secundaria";
    public static final String COL_VACINAS = "vacinas";
    public static final String COL_OBSERVACOES = "observacoes";
    public static final String COL_IDADE = "idade";
    public static final String COL_ESPECIE = "especie";
    public static final String COL_RACA = "raca";
    public static final String COL_FOTO_URL = "foto_url";

    // Instância única (Singleton)
    private static volatile DbHelper instancia;

    private DbHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    public static DbHelper getInstance(Context context) {
        if (instancia == null) {
            synchronized (DbHelper.class) {
                if (instancia == null) {
                    instancia = new DbHelper(context);
                }
            }
        }
        return instancia;
    }

    //Cria a tabela na primeira vez que a app acede à BD
    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_ANIMAIS + " ("
                + COL_ID + " INTEGER PRIMARY KEY, "
                + COL_NOME + " TEXT NOT NULL, "
                + COL_DATA + " TEXT, "
                + COL_ID_RACA_PRINCIPAL + " INTEGER, "
                + COL_ID_RACA_SECUNDARIA + " INTEGER, "
                + COL_VACINAS + " TEXT, "
                + COL_OBSERVACOES + " TEXT, "
                + COL_IDADE + " TEXT, "
                + COL_ESPECIE + " TEXT, "
                + COL_RACA + " TEXT, "
                + COL_FOTO_URL + " TEXT"
                + ");";
        db.execSQL(sql);
    }

    // Recria a tabela quando DATABASE_VERSION aumenta
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ANIMAIS);
        onCreate(db);
    }
}