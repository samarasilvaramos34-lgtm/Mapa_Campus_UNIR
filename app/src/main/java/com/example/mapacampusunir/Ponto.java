package com.example.mapacampusunir;

public class Ponto {
    private long id;
    private String titulo;
    private String categoria; // "Rampa", "Elevador", "Obstáculo"
    private String descricao;
    private double latitude;
    private double longitude;
    private String endereco;

    public Ponto() {
    }

    public Ponto(String titulo, String categoria, String descricao, double latitude, double longitude, String endereco) {
        this.titulo = titulo;
        this.categoria = categoria;
        this.descricao = descricao;
        this.latitude = latitude;
        this.longitude = longitude;
        this.endereco = endereco;
    }

    public Ponto(long id, String titulo, String categoria, String descricao, double latitude, double longitude, String endereco) {
        this.id = id;
        this.titulo = titulo;
        this.categoria = categoria;
        this.descricao = descricao;
        this.latitude = latitude;
        this.longitude = longitude;
        this.endereco = endereco;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public String getEndereco() {
        return endereco;
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }
}
