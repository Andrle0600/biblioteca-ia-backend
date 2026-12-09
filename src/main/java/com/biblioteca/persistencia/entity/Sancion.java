package com.biblioteca.persistencia.entity;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "sancion")
public class Sancion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "danio_id", nullable = false, unique = true)
    @JsonIgnoreProperties({"sancion"})
    private Danio danio;

    @Column(name = "fecha_sancion", nullable = false)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDateTime fechaSancion;

    @Column(name = "cumplida", nullable = false)
    private boolean cumplida = false;

    public Sancion() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Danio getDanio() {
        return danio;
    }

    public void setDanio(Danio danio) {
        this.danio = danio;
    }

    public LocalDateTime getFechaSancion() {
        return fechaSancion;
    }

    public void setFechaSancion(LocalDateTime fechaSancion) {
        this.fechaSancion = fechaSancion;
    }

    public boolean isCumplida() {
        return cumplida;
    }

    public void setCumplida(boolean cumplida) {
        this.cumplida = cumplida;
    }
}
