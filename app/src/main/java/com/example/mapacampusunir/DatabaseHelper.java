package com.example.mapacampusunir;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String NOME_BANCO = "unir_mapa.db";
    private static final int VERSAO_BANCO = 1;

    public static final String TABELA_PONTOS = "pontos";
    public static final String COL_ID = "id";
    public static final String COL_TITULO = "titulo";
    public static final String COL_CATEGORIA = "categoria";
    public static final String COL_DESCRICAO = "descricao";
    public static final String COL_LATITUDE = "latitude";
    public static final String COL_LONGITUDE = "longitude";
    public static final String COL_ENDERECO = "endereco";

    public DatabaseHelper(Context context) {
        super(context, NOME_BANCO, null, VERSAO_BANCO);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABELA_PONTOS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TITULO + " TEXT NOT NULL, " +
                COL_CATEGORIA + " TEXT NOT NULL, " +
                COL_DESCRICAO + " TEXT, " +
                COL_LATITUDE + " REAL NOT NULL, " +
                COL_LONGITUDE + " REAL NOT NULL, " +
                COL_ENDERECO + " TEXT" +
                ");";
        db.execSQL(createTable);

        // Preenche com os dados de exemplo conforme o enunciado
        inserirDadosIniciais(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABELA_PONTOS);
        onCreate(db);
    }

    private void inserirDadosIniciais(SQLiteDatabase db) {
        ContentValues cv1 = new ContentValues();
        cv1.put(COL_TITULO, "Entrada norte da biblioteca");
        cv1.put(COL_CATEGORIA, "Rampa");
        cv1.put(COL_DESCRICAO, "A rampa fica à direita da escada, próxima ao bicicletário.");
        cv1.put(COL_LATITUDE, -8.8350);
        cv1.put(COL_LONGITUDE, -63.9745);
        cv1.put(COL_ENDERECO, "Campus UNIR Porto Velho");
        db.insert(TABELA_PONTOS, null, cv1);

        ContentValues cv2 = new ContentValues();
        cv2.put(COL_TITULO, "Corredor central do bloco");
        cv2.put(COL_CATEGORIA, "Elevador");
        cv2.put(COL_DESCRICAO, "O elevador fica em frente à secretaria.");
        cv2.put(COL_LATITUDE, -8.8355);
        cv2.put(COL_LONGITUDE, -63.9740);
        cv2.put(COL_ENDERECO, "Campus UNIR Porto Velho");
        db.insert(TABELA_PONTOS, null, cv2);

        ContentValues cv3 = new ContentValues();
        cv3.put(COL_TITULO, "Calçada do estacionamento");
        cv3.put(COL_CATEGORIA, "Obstáculo");
        cv3.put(COL_DESCRICAO, "Há um desnível na passagem junto à faixa de pedestres.");
        cv3.put(COL_LATITUDE, -8.8360);
        cv3.put(COL_LONGITUDE, -63.9750);
        cv3.put(COL_ENDERECO, "Campus UNIR Porto Velho");
        db.insert(TABELA_PONTOS, null, cv3);
    }

    public long salvarPonto(Ponto ponto) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_TITULO, ponto.getTitulo());
        cv.put(COL_CATEGORIA, ponto.getCategoria());
        cv.put(COL_DESCRICAO, ponto.getDescricao());
        cv.put(COL_LATITUDE, ponto.getLatitude());
        cv.put(COL_LONGITUDE, ponto.getLongitude());
        cv.put(COL_ENDERECO, ponto.getEndereco());
        return db.insert(TABELA_PONTOS, null, cv);
    }

    public List<Ponto> listarPontos(String categoriaFiltro) {
        List<Ponto> lista = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String selection = null;
        String[] selectionArgs = null;

        if (categoriaFiltro != null && !categoriaFiltro.equalsIgnoreCase("Todos")) {
            selection = COL_CATEGORIA + " = ?";
            selectionArgs = new String[]{categoriaFiltro};
        }

        Cursor cursor = db.query(TABELA_PONTOS, null, selection, selectionArgs, null, null, COL_ID + " DESC");

        if (cursor != null && cursor.moveToFirst()) {
            do {
                long id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
                String titulo = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITULO));
                String categoria = cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORIA));
                String descricao = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRICAO));
                double latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LATITUDE));
                double longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LONGITUDE));
                String endereco = cursor.getString(cursor.getColumnIndexOrThrow(COL_ENDERECO));

                Ponto ponto = new Ponto(id, titulo, categoria, descricao, latitude, longitude, endereco);
                lista.add(ponto);
            } while (cursor.moveToNext());
            cursor.close();
        }

        return lista;
    }
}
