package br.com.trilhas.model;

/** Representa uma linha da tabela "trilha". */
public class Trilha {
    public long id;
    public String nome;
    public long dataInicio;          // milissegundos desde 1970
    public long dataFim;             // milissegundos desde 1970
    public long duracao;             // milissegundos
    public double distancia;         // metros
    public double velocidadeMedia;   // km/h
    public double velocidadeMaxima;  // km/h
}
