package br.com.trilhas.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Cria e versiona o banco SQLite. São duas tabelas em relação 1:N (trilha -> ponto). */
public class BancoHelper extends SQLiteOpenHelper {

    private static final String NOME_BANCO = "trilhas.db";
    private static final int VERSAO = 2;

    public static final String TABELA_TRILHA = "trilha";
    public static final String TABELA_PONTO = "ponto";

    public BancoHelper(Context context) {
        super(context, NOME_BANCO, null, VERSAO);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        // Sem isto o SQLite ignora o ON DELETE CASCADE
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE trilha ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "nome TEXT NOT NULL, "
                + "data_inicio INTEGER NOT NULL, "
                + "data_fim INTEGER NOT NULL, "
                + "duracao INTEGER NOT NULL, "
                + "distancia REAL NOT NULL, "
                + "velocidade_media REAL NOT NULL, "
                + "velocidade_maxima REAL NOT NULL)");

        db.execSQL("CREATE TABLE ponto ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "trilha_id INTEGER NOT NULL, "
                + "latitude REAL NOT NULL, "
                + "longitude REAL NOT NULL, "
                + "altitude REAL NOT NULL, "
                + "acuracia REAL NOT NULL, "
                + "velocidade REAL NOT NULL, "
                + "data_hora INTEGER NOT NULL, "
                + "FOREIGN KEY (trilha_id) REFERENCES trilha(id) ON DELETE CASCADE)");

        db.execSQL("CREATE INDEX idx_ponto_trilha ON ponto(trilha_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int versaoAntiga, int versaoNova) {
        db.execSQL("DROP TABLE IF EXISTS ponto");
        db.execSQL("DROP TABLE IF EXISTS trilha");
        onCreate(db);
    }
}
