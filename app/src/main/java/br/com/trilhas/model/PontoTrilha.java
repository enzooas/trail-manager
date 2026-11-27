package br.com.trilhas.model;

/** Uma posição do percurso (linha da tabela "ponto"). */
public class PontoTrilha {
    public final double latitude;
    public final double longitude;
    public final double altitude;    // metros
    public final float acuracia;     // metros
    public final double velocidade;  // km/h
    public final long dataHora;      // milissegundos desde 1970

    public PontoTrilha(double latitude, double longitude, double altitude,
                       float acuracia, double velocidade, long dataHora) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.altitude = altitude;
        this.acuracia = acuracia;
        this.velocidade = velocidade;
        this.dataHora = dataHora;
    }
}
