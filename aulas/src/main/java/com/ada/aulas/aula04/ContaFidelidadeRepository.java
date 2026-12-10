package com.ada.aulas.aula04;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ContaFidelidadeRepository extends JpaRepository<ContaFidelidade, Long> {

    Optional<ContaFidelidade> findByEmailCliente(String emailCliente);
}
