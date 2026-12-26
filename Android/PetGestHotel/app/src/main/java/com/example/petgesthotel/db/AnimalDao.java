package com.example.petgesthotel.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.petgesthotel.modelo.Animal;

import java.util.ArrayList;
import java.util.List;

public class AnimalDao {

    private final DbHelper dbHelper;

    public AnimalDao(Context context) {
        this.dbHelper = DbHelper.getInstance(context);
    }

    /** Substitui toda a cache local pela lista mais recente vinda da API. */
    public void substituirTodos(List<Animal> animais) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(DbHelper.TABLE_ANIMAIS, null, null);
            if (animais != null) {
                for (Animal a : animais) {
                    if (a == null) {
                        continue;
                    }
                    ContentValues valores = new ContentValues();
                    valores.put(DbHelper.COL_ID, a.getId());
                    valores.put(DbHelper.COL_NOME, a.getNome());
                    colocarTexto(valores, DbHelper.COL_DATA, a.getData());
                    colocarInteiro(valores, DbHelper.COL_ID_RACA_PRINCIPAL, a.getIdRacaPrincipal());
                    colocarInteiro(valores, DbHelper.COL_ID_RACA_SECUNDARIA, a.getIdRacaSecundaria());
                    colocarTexto(valores, DbHelper.COL_VACINAS, a.getVacinas());
                    colocarTexto(valores, DbHelper.COL_OBSERVACOES, a.getObservacoes());
                    colocarTexto(valores, DbHelper.COL_IDADE, a.getIdade());
                    colocarTexto(valores, DbHelper.COL_ESPECIE, a.getEspecie());
                    colocarTexto(valores, DbHelper.COL_RACA, a.getRaca());
                    colocarTexto(valores, DbHelper.COL_FOTO_URL, a.getFotoUrl());

                    db.insertWithOnConflict(
                            DbHelper.TABLE_ANIMAIS,
                            null,
                            valores,
                            SQLiteDatabase.CONFLICT_REPLACE
                    );
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Devolve todos os animais guardados na cache local, ordenados pelo nome. */
    public List<Animal> listarTodos() {
        List<Animal> lista = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String[] colunas = {
                DbHelper.COL_ID,
                DbHelper.COL_NOME,
                DbHelper.COL_DATA,
                DbHelper.COL_ID_RACA_PRINCIPAL,
                DbHelper.COL_ID_RACA_SECUNDARIA,
                DbHelper.COL_VACINAS,
                DbHelper.COL_OBSERVACOES,
                DbHelper.COL_IDADE,
                DbHelper.COL_ESPECIE,
                DbHelper.COL_RACA,
                DbHelper.COL_FOTO_URL
        };

        try (Cursor cursor = db.query(
                DbHelper.TABLE_ANIMAIS,
                colunas,
                null,
                null,
                null,
                null,
                DbHelper.COL_NOME + " COLLATE NOCASE ASC"
        )) {
            int idxId = cursor.getColumnIndexOrThrow(DbHelper.COL_ID);
            int idxNome = cursor.getColumnIndexOrThrow(DbHelper.COL_NOME);
            int idxData = cursor.getColumnIndexOrThrow(DbHelper.COL_DATA);
            int idxRacaPrincipal = cursor.getColumnIndexOrThrow(DbHelper.COL_ID_RACA_PRINCIPAL);
            int idxRacaSecundaria = cursor.getColumnIndexOrThrow(DbHelper.COL_ID_RACA_SECUNDARIA);
            int idxVacinas = cursor.getColumnIndexOrThrow(DbHelper.COL_VACINAS);
            int idxObservacoes = cursor.getColumnIndexOrThrow(DbHelper.COL_OBSERVACOES);
            int idxIdade = cursor.getColumnIndexOrThrow(DbHelper.COL_IDADE);
            int idxEspecie = cursor.getColumnIndexOrThrow(DbHelper.COL_ESPECIE);
            int idxRaca = cursor.getColumnIndexOrThrow(DbHelper.COL_RACA);
            int idxFotoUrl = cursor.getColumnIndexOrThrow(DbHelper.COL_FOTO_URL);

            while (cursor.moveToNext()) {
                lista.add(Animal.deCache(
                        cursor.getInt(idxId),
                        cursor.getString(idxNome),
                        textoOuNull(cursor, idxData),
                        inteiroOuNull(cursor, idxRacaPrincipal),
                        inteiroOuNull(cursor, idxRacaSecundaria),
                        textoOuNull(cursor, idxVacinas),
                        textoOuNull(cursor, idxObservacoes),
                        textoOuNull(cursor, idxIdade),
                        textoOuNull(cursor, idxEspecie),
                        textoOuNull(cursor, idxRaca),
                        textoOuNull(cursor, idxFotoUrl)
                ));
            }
        }
        return lista;
    }

    /** Apaga todos os registos locais (ex.: no logout). */
    public void limpar() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(DbHelper.TABLE_ANIMAIS, null, null);
    }

    private void colocarTexto(ContentValues valores, String coluna, String valor) {
        if (valor == null) {
            valores.putNull(coluna);
        } else {
            valores.put(coluna, valor);
        }
    }

    private void colocarInteiro(ContentValues valores, String coluna, Integer valor) {
        if (valor == null) {
            valores.putNull(coluna);
        } else {
            valores.put(coluna, valor);
        }
    }

    private String textoOuNull(Cursor cursor, int index) {
        return cursor.isNull(index) ? null : cursor.getString(index);
    }

    private Integer inteiroOuNull(Cursor cursor, int index) {
        return cursor.isNull(index) ? null : cursor.getInt(index);
    }
}
