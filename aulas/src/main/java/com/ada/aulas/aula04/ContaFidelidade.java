package com.ada.aulas.aula04;

import jakarta.persistence.*;

@Entity
@Table(name = "contas_fidelidade")
public class ContaFidelidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String emailCliente;

    @Column(nullable = false)
    private int saldoPontos;

    @Column(nullable = false)
    private boolean clienteVip;

    @Column(nullable = false)
    private boolean bloqueada;

    public ContaFidelidade() {
    }

    public ContaFidelidade(Long id, String emailCliente, int saldoPontos, boolean clienteVip, boolean bloqueada) {
        this.id = id;
        this.emailCliente = emailCliente;
        this.saldoPontos = saldoPontos;
        this.clienteVip = clienteVip;
        this.bloqueada = bloqueada;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmailCliente() {
        return emailCliente;
    }

    public void setEmailCliente(String emailCliente) {
        this.emailCliente = emailCliente;
    }

    public int getSaldoPontos() {
        return saldoPontos;
    }

    public void setSaldoPontos(int saldoPontos) {
        this.saldoPontos = saldoPontos;
    }

    public boolean isClienteVip() {
        return clienteVip;
    }

    public void setClienteVip(boolean clienteVip) {
        this.clienteVip = clienteVip;
    }

    public boolean isBloqueada() {
        return bloqueada;
    }

    public void setBloqueada(boolean bloqueada) {
        this.bloqueada = bloqueada;
    }
}
