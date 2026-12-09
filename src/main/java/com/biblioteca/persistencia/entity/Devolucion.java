package com.biblioteca.persistencia.entity;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "devolucion")
public class Devolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "reserva_id", nullable = false, unique = true)
    @JsonIgnoreProperties({"devolucion"})
    private Reserva reserva;

    @Column(name = "fecha_devolucion")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDateTime fechaDevolucion;

    @Column(name = "conforme")
    private Boolean conforme;

    @OneToOne(mappedBy = "devolucion", cascade = CascadeType.ALL)
    @JsonIgnoreProperties({"devolucion"})
    private Danio danio;

    public Devolucion() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Reserva getReserva() {
        return reserva;
    }

    public void setReserva(Reserva reserva) {
        this.reserva = reserva;
    }

    public LocalDateTime getFechaDevolucion() {
        return fechaDevolucion;
    }

    public void setFechaDevolucion(LocalDateTime fechaDevolucion) {
        this.fechaDevolucion = fechaDevolucion;
    }

    public Boolean getConforme() {
        return conforme;
    }

    public void setConforme(Boolean conforme) {
        this.conforme = conforme;
    }

    public Danio getDanio() {
        return danio;
    }

    public void setDanio(Danio danio) {
        this.danio = danio;
    }
}
