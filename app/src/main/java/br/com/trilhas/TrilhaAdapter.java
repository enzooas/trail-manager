package br.com.trilhas;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import java.util.List;

import br.com.trilhas.model.Trilha;
import br.com.trilhas.util.Formatador;

/** Transforma cada objeto Trilha em uma linha da lista. */
class TrilhaAdapter extends ArrayAdapter<Trilha> {

    TrilhaAdapter(Context context, List<Trilha> trilhas) {
        super(context, R.layout.item_trilha, trilhas);
    }

    @Override
    public View getView(int posicao, View reaproveitada, ViewGroup pai) {
        View linha = reaproveitada;
        if (linha == null) {
            linha = LayoutInflater.from(getContext()).inflate(R.layout.item_trilha, pai, false);
        }
        Trilha t = getItem(posicao);
        ((TextView) linha.findViewById(R.id.txtNome)).setText(t.nome);
        ((TextView) linha.findViewById(R.id.txtData))
                .setText(Formatador.dataHora(t.dataInicio));
        ((TextView) linha.findViewById(R.id.txtResumo)).setText(getContext().getString(
                R.string.resumo_item,
                Formatador.distancia(t.distancia),
                Formatador.duracao(t.duracao)));
        return linha;
    }
}
