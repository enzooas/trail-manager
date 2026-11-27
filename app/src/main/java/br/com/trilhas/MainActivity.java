package br.com.trilhas;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

/** Tela principal: menu de navegação. */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        abrirAoClicar(R.id.btnRegistrar, RegistrarTrilhaActivity.class);
        abrirAoClicar(R.id.btnConsultar, ConsultarTrilhasActivity.class);
        abrirAoClicar(R.id.btnConfiguracao, ConfiguracaoActivity.class);
    }

    /** Liga um botão à Activity que ele deve abrir (Intent explícita). */
    private void abrirAoClicar(int idBotao, final Class<?> destino) {
        findViewById(idBotao).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, destino));
            }
        });
    }
}
