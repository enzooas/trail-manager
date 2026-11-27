package br.com.trilhas;

import android.os.Bundle;
import android.widget.RadioGroup;

import androidx.appcompat.app.AppCompatActivity;

import br.com.trilhas.util.Preferencias;

/** Escolha do tipo de mapa e da forma de navegação. Salva assim que o usuário toca. */
public class ConfiguracaoActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_configuracao);

        RadioGroup grupoMapa = findViewById(R.id.grupoMapa);
        RadioGroup grupoNavegacao = findViewById(R.id.grupoNavegacao);

        // Mostra o que está salvo (antes de registrar os listeners)
        grupoMapa.check(Preferencias.isSatelite(this) ? R.id.rbSatelite : R.id.rbVetorial);
        grupoNavegacao.check(Preferencias.isCourseUp(this) ? R.id.rbCourseUp : R.id.rbNorthUp);

        grupoMapa.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup grupo, int idMarcado) {
                Preferencias.setSatelite(ConfiguracaoActivity.this, idMarcado == R.id.rbSatelite);
            }
        });
        grupoNavegacao.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup grupo, int idMarcado) {
                Preferencias.setCourseUp(ConfiguracaoActivity.this, idMarcado == R.id.rbCourseUp);
            }
        });
    }
}
