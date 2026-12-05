package com.itau.pix.pixkeys.repository;

import com.itau.pix.pixkeys.domain.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    /** SELECT ... FOR UPDATE: faz os cadastros na mesma conta entrarem um de cada vez, para o limite de chaves valer. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Account> findByNumeroAgenciaAndNumeroConta(String numeroAgencia, String numeroConta);

    /** Contas de que o usuario e dono, em ordem estavel. */
    List<Account> findByDonoOrderByNumeroAgenciaAscNumeroContaAsc(String dono);

    default List<Account> findByDono(String dono) {
        return findByDonoOrderByNumeroAgenciaAscNumeroContaAsc(dono);
    }
}
