package br.com.trilhas;

import android.Manifest;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.Circle;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;

import java.util.ArrayList;
import java.util.List;

import br.com.trilhas.db.TrilhaDAO;
import br.com.trilhas.model.PontoTrilha;
import br.com.trilhas.model.Trilha;
import br.com.trilhas.util.Formatador;
import br.com.trilhas.util.Icones;
import br.com.trilhas.util.Preferencias;

/**
 * Mostra a posição atual no mapa e registra a trilha: velocidade, cronômetro,
 * distância, marcador personalizado e círculo de acurácia.
 */
public class RegistrarTrilhaActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final int PEDIDO_LOCALIZACAO = 1;
    private static final long INTERVALO_MS = 1000;
    /** Leituras com erro maior que este não entram no percurso. */
    private static final float ACURACIA_MAXIMA_M = 30f;
    /** Deslocamento mínimo para somar distância (filtra o "tremor" do GPS parado). */
    private static final float DESLOCAMENTO_MINIMO_M = 3f;
    /** Abaixo desta velocidade (m/s) o rumo informado não é confiável. */
    private static final float VELOCIDADE_MINIMA_RUMO = 0.5f;
    private static final float ZOOM = 17f;

    // Mapa
    private GoogleMap mapa;
    private Marker marcador;
    private Circle circuloAcuracia;
    private Polyline linha;

    // Localização
    private FusedLocationProviderClient clienteGps;
    private LocationCallback retornoGps;
    private boolean recebendoGps = false;

    // Componentes de tela
    private TextView txtVelocidade, txtVelocidadeMaxima, txtDistancia;
    private Chronometer cronometro;
    private Button btnIniciarParar;

    // Estado da gravação
    private boolean gravando = false;
    private final List<PontoTrilha> pontos = new ArrayList<>();
    private Location ultimoPontoAceito;
    private Location posicaoAnterior;
    private double distanciaTotal;      // metros
    private double velocidadeMaxima;    // km/h
    private long inicioData;            // relógio do celular (data/hora)
    private long inicioCronometro;      // tempo desde o boot (não muda se o relógio mudar)
    private float rumo = 0f;            // graus, 0 = norte

    private TrilhaDAO dao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrar);

        txtVelocidade = findViewById(R.id.txtVelocidade);
        txtVelocidadeMaxima = findViewById(R.id.txtVelocidadeMaxima);
        txtDistancia = findViewById(R.id.txtDistancia);
        cronometro = findViewById(R.id.cronometro);
        btnIniciarParar = findViewById(R.id.btnIniciarParar);
        atualizarPainel(0);

        dao = new TrilhaDAO(this);
        clienteGps = LocationServices.getFusedLocationProviderClient(this);
        retornoGps = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult resultado) {
                for (Location local : resultado.getLocations()) {
                    tratarPosicao(local);
                }
            }
        };

        btnIniciarParar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (gravando) {
                    pararGravacao();
                } else {
                    iniciarGravacao();
                }
            }
        });

        // Pede confirmação antes de sair com uma gravação em andamento
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (gravando) {
                    confirmarSaida();
                } else {
                    finish();
                }
            }
        });

        SupportMapFragment fragmento = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.mapa);
        fragmento.getMapAsync(this);
    }

    /** A seta da barra superior se comporta como o botão voltar. */
    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mapa = googleMap;
        Preferencias.aplicarTipoMapa(this, mapa);
        // A orientação é definida pela configuração, não por gestos
        mapa.getUiSettings().setRotateGesturesEnabled(false);
        mapa.getUiSettings().setCompassEnabled(true);     // mostra o norte quando o mapa gira
        mapa.getUiSettings().setZoomControlsEnabled(true);
        // Reserva o espaço coberto pelo painel e pelo botão, para centralizar na área visível
        float dp = getResources().getDisplayMetrics().density;
        mapa.setPadding(0, (int) (170 * dp), 0, (int) (80 * dp));

        if (temPermissao()) {
            iniciarGps();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, PEDIDO_LOCALIZACAO);
        }
    }

    // ------------------------------------------------------------------ permissão e GPS

    private boolean temPermissao() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int codigo, @NonNull String[] permissoes,
                                           @NonNull int[] resultados) {
        super.onRequestPermissionsResult(codigo, permissoes, resultados);
        if (codigo != PEDIDO_LOCALIZACAO) {
            return;
        }
        if (temPermissao()) {
            iniciarGps();
        } else {
            Toast.makeText(this, R.string.permissao_negada, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void iniciarGps() {
        if (recebendoGps || mapa == null || !temPermissao()) {
            return;
        }
        LocationRequest pedido = LocationRequest.create()
                .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY)
                .setInterval(INTERVALO_MS)
                .setFastestInterval(INTERVALO_MS / 2);
        try {
            clienteGps.requestLocationUpdates(pedido, retornoGps, Looper.getMainLooper());
            recebendoGps = true;
        } catch (SecurityException e) {
            Toast.makeText(this, R.string.permissao_negada, Toast.LENGTH_LONG).show();
        }
    }

    private void pararGps() {
        if (recebendoGps) {
            clienteGps.removeLocationUpdates(retornoGps);
            recebendoGps = false;
        }
    }

    private boolean gpsLigado() {
        LocationManager gerente = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        return gerente.isProviderEnabled(LocationManager.GPS_PROVIDER);
    }

    // ------------------------------------------------------------------ tratamento da posição

    /** Chamado a cada nova leitura do sistema de posicionamento. */
    private void tratarPosicao(Location local) {
        double velocidade = calcularVelocidade(local); // km/h
        atualizarRumo(local);

        if (gravando && leituraValidaParaGravacao(local)) {
            velocidadeMaxima = Math.max(velocidadeMaxima, velocidade);

            if (ultimoPontoAceito == null) {
                adicionarPonto(local, velocidade);
            } else {
                float trecho = ultimoPontoAceito.distanceTo(local);
                if (trecho >= DESLOCAMENTO_MINIMO_M) {
                    distanciaTotal += trecho;
                    adicionarPonto(local, velocidade);
                }
            }
        }

        posicaoAnterior = local;
        atualizarPainel(velocidade);
        atualizarMapa(local);
    }

    /** Descarta leituras imprecisas ou feitas antes de o usuário apertar "Iniciar". */
    private boolean leituraValidaParaGravacao(Location local) {
        long instante = local.getElapsedRealtimeNanos() / 1000000L;
        return instante >= inicioCronometro
                && local.hasAccuracy()
                && local.getAccuracy() <= ACURACIA_MAXIMA_M;
    }

    /** Usa a velocidade do GPS; se não houver, calcula distância / tempo. Retorna km/h. */
    private double calcularVelocidade(Location local) {
        if (local.hasSpeed()) {
            return local.getSpeed() * 3.6;
        }
        if (posicaoAnterior != null) {
            double segundos = (local.getElapsedRealtimeNanos()
                    - posicaoAnterior.getElapsedRealtimeNanos()) / 1e9;
            if (segundos > 0) {
                return posicaoAnterior.distanceTo(local) / segundos * 3.6;
            }
        }
        return 0;
    }

    /** Atualiza o rumo apenas quando há movimento, para o mapa não girar parado. */
    private void atualizarRumo(Location local) {
        if (local.hasBearing() && local.getSpeed() >= VELOCIDADE_MINIMA_RUMO) {
            rumo = local.getBearing();
        } else if (!local.hasBearing() && posicaoAnterior != null
                && posicaoAnterior.distanceTo(local) >= DESLOCAMENTO_MINIMO_M) {
            rumo = posicaoAnterior.bearingTo(local);
        }
    }

    private void adicionarPonto(Location local, double velocidade) {
        ultimoPontoAceito = local;
        pontos.add(new PontoTrilha(local.getLatitude(), local.getLongitude(),
                local.getAltitude(), local.getAccuracy(), velocidade, System.currentTimeMillis()));
        desenharPercurso();
    }

    // ------------------------------------------------------------------ interface

    private void atualizarPainel(double velocidade) {
        txtVelocidade.setText(Formatador.velocidade(velocidade));
        txtVelocidadeMaxima.setText(Formatador.velocidade(velocidadeMaxima));
        txtDistancia.setText(Formatador.distancia(distanciaTotal));
    }

    /** Move marcador, círculo de acurácia e câmera para a posição atual. */
    private void atualizarMapa(Location local) {
        if (mapa == null) {
            return;
        }
        LatLng posicao = new LatLng(local.getLatitude(), local.getLongitude());
        boolean primeiraVez = (marcador == null);

        if (primeiraVez) {
            marcador = mapa.addMarker(new MarkerOptions()
                    .position(posicao)
                    .icon(Icones.deVetor(this, R.drawable.ic_marcador_usuario))
                    .anchor(0.5f, 0.5f)
                    .flat(true)          // o ícone acompanha a rotação do mapa
                    .zIndex(2));
            circuloAcuracia = mapa.addCircle(new CircleOptions()
                    .center(posicao)
                    .radius(local.getAccuracy())                  // raio em metros
                    .strokeColor(Color.argb(160, 25, 118, 210))
                    .strokeWidth(2)
                    .fillColor(Color.argb(50, 25, 118, 210)));    // semitransparente
        } else {
            marcador.setPosition(posicao);
            circuloAcuracia.setCenter(posicao);
            circuloAcuracia.setRadius(local.getAccuracy());
        }
        marcador.setRotation(rumo);

        // Course Up: topo do mapa = rumo. North Up: topo do mapa = norte (bearing 0).
        CameraPosition camera = new CameraPosition.Builder()
                .target(posicao)
                .zoom(primeiraVez ? ZOOM : mapa.getCameraPosition().zoom)
                .bearing(Preferencias.isCourseUp(this) ? rumo : 0f)
                .build();
        if (primeiraVez) {
            mapa.moveCamera(CameraUpdateFactory.newCameraPosition(camera));
        } else {
            mapa.animateCamera(CameraUpdateFactory.newCameraPosition(camera));
        }
    }

    private void desenharPercurso() {
        if (mapa == null) {
            return;
        }
        if (linha == null) {
            linha = mapa.addPolyline(new PolylineOptions()
                    .color(Color.rgb(230, 81, 0))
                    .width(10));
        }
        List<LatLng> caminho = new ArrayList<>();
        for (PontoTrilha p : pontos) {
            caminho.add(new LatLng(p.latitude, p.longitude));
        }
        linha.setPoints(caminho);
    }

    // ------------------------------------------------------------------ gravação

    private void iniciarGravacao() {
        if (!temPermissao() || mapa == null) {
            Toast.makeText(this, R.string.aguarde_mapa, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!gpsLigado()) {
            pedirParaLigarGps();
            return;
        }
        // Zera os dados da gravação anterior
        pontos.clear();
        ultimoPontoAceito = null;
        distanciaTotal = 0;
        velocidadeMaxima = 0;
        if (linha != null) {
            linha.remove();
            linha = null;
        }
        atualizarPainel(0);

        inicioData = System.currentTimeMillis();
        inicioCronometro = SystemClock.elapsedRealtime();
        cronometro.setBase(inicioCronometro);
        cronometro.start();

        gravando = true;
        btnIniciarParar.setText(R.string.parar);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        iniciarGps();
    }

    private void pararGravacao() {
        gravando = false;
        cronometro.stop();
        btnIniciarParar.setText(R.string.iniciar);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        if (pontos.size() < 2) {
            Toast.makeText(this, R.string.trilha_curta, Toast.LENGTH_LONG).show();
            return;
        }

        // Os totais são fechados agora, não no momento em que o nome for digitado
        Trilha trilha = new Trilha();
        trilha.dataInicio = inicioData;
        trilha.dataFim = System.currentTimeMillis();
        trilha.duracao = SystemClock.elapsedRealtime() - inicioCronometro;
        trilha.distancia = distanciaTotal;
        trilha.velocidadeMaxima = velocidadeMaxima;
        // velocidade média = distância / tempo (m/s convertido para km/h)
        trilha.velocidadeMedia = trilha.duracao > 0
                ? distanciaTotal / (trilha.duracao / 1000.0) * 3.6 : 0;
        pedirNomeESalvar(trilha);
    }

    private void pedirNomeESalvar(final Trilha trilha) {
        final String nomePadrao = getString(R.string.nome_padrao,
                Formatador.dataHora(trilha.dataInicio));
        final EditText campo = new EditText(this);
        campo.setSingleLine(true);
        campo.setText(nomePadrao);
        campo.selectAll();

        new AlertDialog.Builder(this)
                .setTitle(R.string.salvar_trilha)
                .setView(campo)
                .setCancelable(false)
                .setPositiveButton(R.string.salvar, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int qual) {
                        String nome = campo.getText().toString().trim();
                        trilha.nome = nome.isEmpty() ? nomePadrao : nome;
                        dao.inserir(trilha, pontos);
                        Toast.makeText(RegistrarTrilhaActivity.this,
                                R.string.trilha_salva, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.descartar, null)
                .show();
    }

    private void pedirParaLigarGps() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.gps_desligado)
                .setPositiveButton(R.string.abrir_ajustes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int qual) {
                        startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
                    }
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private void confirmarSaida() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.sair_gravando)
                .setPositiveButton(R.string.sair, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int qual) {
                        finish();
                    }
                })
                .setNegativeButton(R.string.continuar_gravando, null)
                .show();
    }

    // ------------------------------------------------------------------ ciclo de vida

    @Override
    protected void onStart() {
        super.onStart();
        iniciarGps();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Economiza bateria; durante a gravação o GPS continua solicitado
        if (!gravando) {
            pararGps();
        }
    }

    @Override
    protected void onDestroy() {
        pararGps();
        dao.fechar();
        super.onDestroy();
    }
}
