package br.com.trilhas;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;

import java.util.List;

import br.com.trilhas.db.TrilhaDAO;
import br.com.trilhas.model.PontoTrilha;
import br.com.trilhas.model.Trilha;
import br.com.trilhas.util.Formatador;
import br.com.trilhas.util.Icones;
import br.com.trilhas.util.Preferencias;

/** Desenha o percurso gravado e mostra os dados da trilha sobre o mapa. */
public class VisualizarTrilhaActivity extends AppCompatActivity implements OnMapReadyCallback {

    public static final String EXTRA_ID = "br.com.trilhas.ID_TRILHA";

    private List<PontoTrilha> pontos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_visualizar);

        long id = getIntent().getLongExtra(EXTRA_ID, -1);
        TrilhaDAO dao = new TrilhaDAO(this);
        Trilha trilha = dao.buscar(id);
        pontos = dao.listarPontos(id);
        dao.fechar();

        if (trilha == null) {
            Toast.makeText(this, R.string.trilha_nao_encontrada, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setTitle(trilha.nome);
        preencher(R.id.txtInicio, R.string.info_inicio,
                Formatador.dataHora(trilha.dataInicio));
        preencher(R.id.txtVelMedia, R.string.info_vel_media,
                Formatador.velocidade(trilha.velocidadeMedia));
        preencher(R.id.txtVelMaxima, R.string.info_vel_maxima,
                Formatador.velocidade(trilha.velocidadeMaxima));
        preencher(R.id.txtDistanciaTotal, R.string.info_distancia,
                Formatador.distancia(trilha.distancia));
        preencher(R.id.txtDuracao, R.string.info_duracao,
                Formatador.duracao(trilha.duracao));

        SupportMapFragment fragmento = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapa);
        fragmento.getMapAsync(this);
    }

    private void preencher(int idTexto, int idFormato, String valor) {
        ((TextView) findViewById(idTexto)).setText(getString(idFormato, valor));
    }

    @Override
    public void onMapReady(final GoogleMap mapa) {
        Preferencias.aplicarTipoMapa(this, mapa);
        mapa.getUiSettings().setCompassEnabled(true);
        mapa.getUiSettings().setZoomControlsEnabled(true);
        if (pontos.isEmpty()) {
            return;
        }

        PolylineOptions linha = new PolylineOptions()
                .color(Color.rgb(230, 81, 0))
                .width(10);
        final LatLngBounds.Builder limites = new LatLngBounds.Builder();
        for (PontoTrilha p : pontos) {
            LatLng posicao = new LatLng(p.latitude, p.longitude);
            linha.add(posicao);
            limites.include(posicao);
        }
        mapa.addPolyline(linha);

        marcar(mapa, pontos.get(0), R.drawable.ic_inicio, R.string.marcador_inicio);
        marcar(mapa, pontos.get(pontos.size() - 1), R.drawable.ic_fim, R.string.marcador_fim);

        // Enquadra o percurso depois que a tela já tem tamanho definido
        final View raiz = findViewById(R.id.raiz);
        raiz.post(new Runnable() {
            @Override
            public void run() {
                float dp = getResources().getDisplayMetrics().density;
                int alturaPainel = findViewById(R.id.painel).getHeight();
                mapa.setPadding(0, alturaPainel + (int) (16 * dp), 0, 0);
                mapa.moveCamera(CameraUpdateFactory.newLatLngBounds(limites.build(),
                        raiz.getWidth(),
                        Math.max((int) (96 * dp),
                                raiz.getHeight() - alturaPainel - (int) (16 * dp)),
                        (int) (32 * dp)));
                // Percursos muito curtos ficariam com zoom exagerado
                if (mapa.getCameraPosition().zoom > 18f) {
                    mapa.moveCamera(CameraUpdateFactory.zoomTo(18f));
                }
            }
        });
    }

    private void marcar(GoogleMap mapa, PontoTrilha p, int icone, int titulo) {
        mapa.addMarker(new MarkerOptions()
                .position(new LatLng(p.latitude, p.longitude))
                .icon(Icones.deVetor(this, icone))
                .anchor(0.5f, 0.5f)
                .title(getString(titulo)));
    }
}
