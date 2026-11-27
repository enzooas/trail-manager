package br.com.trilhas;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import br.com.trilhas.db.TrilhaDAO;
import br.com.trilhas.model.Trilha;
import br.com.trilhas.util.Formatador;

/** Lista as trilhas e permite consultar, editar e apagar (uma, por período ou todas). */
public class ConsultarTrilhasActivity extends AppCompatActivity {

    private TrilhaDAO dao;
    private TrilhaAdapter adaptador;

    /** Ação executada depois que o usuário escolhe uma data. */
    private interface AoEscolherData {
        void escolhida(Calendar data);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_consultar);

        dao = new TrilhaDAO(this);
        adaptador = new TrilhaAdapter(this, new ArrayList<Trilha>());

        ListView lista = findViewById(R.id.listaTrilhas);
        lista.setAdapter(adaptador);
        lista.setEmptyView(findViewById(R.id.txtVazio));
        lista.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> pai, View v, int posicao, long id) {
                mostrarOpcoes(adaptador.getItem(posicao));
            }
        });

        findViewById(R.id.btnApagarPeriodo).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                escolherPeriodo();
            }
        });
        findViewById(R.id.btnApagarTodas).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                apagarTodas();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        recarregar();
    }

    @Override
    protected void onDestroy() {
        dao.fechar();
        super.onDestroy();
    }

    /** Relê o banco e atualiza a lista. */
    private void recarregar() {
        List<Trilha> trilhas = dao.listar();
        adaptador.clear();
        for (Trilha t : trilhas) {
            adaptador.add(t);
        }
        adaptador.notifyDataSetChanged();
    }

    private void mostrarOpcoes(final Trilha trilha) {
        String[] opcoes = {
                getString(R.string.consultar_no_mapa),
                getString(R.string.editar_nome),
                getString(R.string.apagar)
        };
        new AlertDialog.Builder(this)
                .setTitle(trilha.nome)
                .setItems(opcoes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int qual) {
                        if (qual == 0) {
                            consultar(trilha);
                        } else if (qual == 1) {
                            editar(trilha);
                        } else {
                            apagar(trilha);
                        }
                    }
                })
                .show();
    }

    /** Abre o mapa enviando o id da trilha pela Intent. */
    private void consultar(Trilha trilha) {
        Intent intent = new Intent(this, VisualizarTrilhaActivity.class);
        intent.putExtra(VisualizarTrilhaActivity.EXTRA_ID, trilha.id);
        startActivity(intent);
    }

    private void editar(final Trilha trilha) {
        final EditText campo = new EditText(this);
        campo.setSingleLine(true);
        campo.setText(trilha.nome);
        campo.selectAll();

        new AlertDialog.Builder(this)
                .setTitle(R.string.editar_nome)
                .setView(campo)
                .setPositiveButton(R.string.salvar, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int qual) {
                        String nome = campo.getText().toString().trim();
                        if (nome.isEmpty()) {
                            avisar(getString(R.string.nome_vazio));
                            return;
                        }
                        dao.renomear(trilha.id, nome);
                        recarregar();
                    }
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void apagar(final Trilha trilha) {
        confirmar(getString(R.string.confirmar_apagar, trilha.nome), new Runnable() {
            @Override
            public void run() {
                dao.apagar(trilha.id);
                recarregar();
            }
        });
    }

    private void apagarTodas() {
        if (adaptador.getCount() == 0) {
            avisar(getString(R.string.nenhuma_trilha));
            return;
        }
        confirmar(getString(R.string.confirmar_apagar_todas), new Runnable() {
            @Override
            public void run() {
                int total = dao.apagarTodas();
                recarregar();
                avisar(getString(R.string.trilhas_apagadas, total));
            }
        });
    }

    /** Pede a data inicial, depois a final, e confirma a exclusão. */
    private void escolherPeriodo() {
        escolherData(R.string.data_inicial, new AoEscolherData() {
            @Override
            public void escolhida(final Calendar inicio) {
                escolherData(R.string.data_final, new AoEscolherData() {
                    @Override
                    public void escolhida(Calendar fim) {
                        apagarPeriodo(inicio, fim);
                    }
                });
            }
        });
    }

    private void escolherData(int titulo, final AoEscolherData acao) {
        Calendar hoje = Calendar.getInstance();
        DatePickerDialog dialogo = new DatePickerDialog(this,
                new DatePickerDialog.OnDateSetListener() {
                    private boolean tratado = false; // algumas versões antigas chamam duas vezes

                    @Override
                    public void onDateSet(DatePicker view, int ano, int mes, int dia) {
                        if (tratado) {
                            return;
                        }
                        tratado = true;
                        Calendar data = Calendar.getInstance();
                        data.clear(); // 00:00:00.000
                        data.set(ano, mes, dia);
                        acao.escolhida(data);
                    }
                },
                hoje.get(Calendar.YEAR), hoje.get(Calendar.MONTH),
                hoje.get(Calendar.DAY_OF_MONTH));
        // O texto do botão deixa claro qual data está sendo pedida
        dialogo.setButton(DialogInterface.BUTTON_POSITIVE, getString(titulo), dialogo);
        dialogo.show();
    }

    private void apagarPeriodo(final Calendar inicio, Calendar fim) {
        if (fim.before(inicio)) {
            avisar(getString(R.string.periodo_invalido));
            return;
        }
        // O período inclui o dia final inteiro: dia seguinte 00:00 menos 1 ms
        final Calendar limite = (Calendar) fim.clone();
        limite.add(Calendar.DAY_OF_MONTH, 1);
        limite.add(Calendar.MILLISECOND, -1);

        String pergunta = getString(R.string.confirmar_apagar_periodo,
                Formatador.data(inicio.getTimeInMillis()),
                Formatador.data(fim.getTimeInMillis()));
        confirmar(pergunta, new Runnable() {
            @Override
            public void run() {
                int total = dao.apagarIntervalo(inicio.getTimeInMillis(),
                        limite.getTimeInMillis());
                recarregar();
                avisar(getString(R.string.trilhas_apagadas, total));
            }
        });
    }

    /** Diálogo padrão de confirmação antes de qualquer exclusão. */
    private void confirmar(String mensagem, final Runnable acao) {
        new AlertDialog.Builder(this)
                .setMessage(mensagem)
                .setPositiveButton(R.string.apagar, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int qual) {
                        acao.run();
                    }
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void avisar(String texto) {
        Toast.makeText(this, texto, Toast.LENGTH_SHORT).show();
    }
}
