package br.com.saborecia.model;

import jakarta.persistence.*;

@Entity
public class Prato {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    protected Prato() {}
}
