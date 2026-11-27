package br.com.trilhas.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import br.com.trilhas.model.PontoTrilha;
import br.com.trilhas.model.Trilha;

/** DAO: concentra todo o acesso ao banco, para as telas não escreverem SQL. */
public class TrilhaDAO {

    private final BancoHelper helper;

    public TrilhaDAO(Context context) {
        helper = new BancoHelper(context.getApplicationContext());
    }

    /** Grava a trilha e seus pontos em uma única transação (tudo ou nada). */
    public long inserir(Trilha trilha, List<PontoTrilha> pontos) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("nome", trilha.nome);
            v.put("data_inicio", trilha.dataInicio);
            v.put("data_fim", trilha.dataFim);
            v.put("duracao", trilha.duracao);
            v.put("distancia", trilha.distancia);
            v.put("velocidade_media", trilha.velocidadeMedia);
            v.put("velocidade_maxima", trilha.velocidadeMaxima);
            long id = db.insertOrThrow(BancoHelper.TABELA_TRILHA, null, v);

            for (PontoTrilha p : pontos) {
                ContentValues vp = new ContentValues();
                vp.put("trilha_id", id);
                vp.put("latitude", p.latitude);
                vp.put("longitude", p.longitude);
                vp.put("altitude", p.altitude);
                vp.put("acuracia", p.acuracia);
                vp.put("velocidade", p.velocidade);
                vp.put("data_hora", p.dataHora);
                db.insertOrThrow(BancoHelper.TABELA_PONTO, null, vp);
            }
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    /** Todas as trilhas, da mais recente para a mais antiga. */
    public List<Trilha> listar() {
        List<Trilha> lista = new ArrayList<>();
        Cursor c = helper.getReadableDatabase().query(BancoHelper.TABELA_TRILHA,
                null, null, null, null, null, "data_inicio DESC");
        try {
            while (c.moveToNext()) {
                lista.add(lerTrilha(c));
            }
        } finally {
            c.close();
        }
        return lista;
    }

    /** Retorna null se a trilha não existir. */
    public Trilha buscar(long id) {
        Cursor c = helper.getReadableDatabase().query(BancoHelper.TABELA_TRILHA,
                null, "id = ?", new String[]{String.valueOf(id)}, null, null, null);
        try {
            return c.moveToFirst() ? lerTrilha(c) : null;
        } finally {
            c.close();
        }
    }

    /** Pontos do percurso na ordem em que foram registrados. */
    public List<PontoTrilha> listarPontos(long trilhaId) {
        List<PontoTrilha> pontos = new ArrayList<>();
        Cursor c = helper.getReadableDatabase().query(BancoHelper.TABELA_PONTO,
                new String[]{"latitude", "longitude", "altitude", "acuracia", "velocidade", "data_hora"},
                "trilha_id = ?", new String[]{String.valueOf(trilhaId)},
                null, null, "id ASC");
        try {
            while (c.moveToNext()) {
                pontos.add(new PontoTrilha(c.getDouble(0), c.getDouble(1),
                        c.getDouble(2), c.getFloat(3), c.getDouble(4), c.getLong(5)));
            }
        } finally {
            c.close();
        }
        return pontos;
    }

    public void renomear(long id, String novoNome) {
        ContentValues v = new ContentValues();
        v.put("nome", novoNome);
        helper.getWritableDatabase().update(BancoHelper.TABELA_TRILHA, v,
                "id = ?", new String[]{String.valueOf(id)});
    }

    /** Apaga uma trilha; os pontos são apagados em cascata. */
    public void apagar(long id) {
        helper.getWritableDatabase().delete(BancoHelper.TABELA_TRILHA,
                "id = ?", new String[]{String.valueOf(id)});
    }

    /** Apaga as trilhas iniciadas entre os dois instantes (inclusive). Retorna a quantidade. */
    public int apagarIntervalo(long de, long ate) {
        return helper.getWritableDatabase().delete(BancoHelper.TABELA_TRILHA,
                "data_inicio BETWEEN ? AND ?",
                new String[]{String.valueOf(de), String.valueOf(ate)});
    }

    /** Apaga tudo. O "1" faz o delete() devolver o número de linhas removidas. */
    public int apagarTodas() {
        return helper.getWritableDatabase().delete(BancoHelper.TABELA_TRILHA, "1", null);
    }

    public void fechar() {
        helper.close();
    }

    private Trilha lerTrilha(Cursor c) {
        Trilha t = new Trilha();
        t.id = c.getLong(c.getColumnIndexOrThrow("id"));
        t.nome = c.getString(c.getColumnIndexOrThrow("nome"));
        t.dataInicio = c.getLong(c.getColumnIndexOrThrow("data_inicio"));
        t.dataFim = c.getLong(c.getColumnIndexOrThrow("data_fim"));
        t.duracao = c.getLong(c.getColumnIndexOrThrow("duracao"));
        t.distancia = c.getDouble(c.getColumnIndexOrThrow("distancia"));
        t.velocidadeMedia = c.getDouble(c.getColumnIndexOrThrow("velocidade_media"));
        t.velocidadeMaxima = c.getDouble(c.getColumnIndexOrThrow("velocidade_maxima"));
        return t;
    }
}
