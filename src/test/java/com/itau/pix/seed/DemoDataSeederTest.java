package com.itau.pix.seed;

import com.itau.pix.auth.AppUser;
import com.itau.pix.auth.AppUserRepository;
import com.itau.pix.pixkeys.domain.Account;
import com.itau.pix.pixkeys.domain.PersonType;
import com.itau.pix.pixkeys.repository.AccountRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoDataSeederTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private AppUserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("base de antes do login: conta existente ganha dono, nada e duplicado, um BCrypt por senha")
    void migraBaseAntiga() {
        Account semDono = new Account("1234", "12345678", PersonType.PF);
        Account jaComDono = new Account("5678", "11112222", PersonType.PF, "joao");
        when(accountRepository.findAll()).thenReturn(List.of(semDono, jaComDono));
        when(userRepository.findAllById(any())).thenReturn(List.of(new AppUser("joao", "hash")));
        when(passwordEncoder.encode(anyString())).thenAnswer(inv -> "hash-" + inv.getArgument(0));

        new DemoDataSeeder(accountRepository, userRepository, passwordEncoder, 2).run(null);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Account>> contas = ArgumentCaptor.forClass(List.class);
        verify(accountRepository).saveAll(contas.capture());
        List<String> salvas = new ArrayList<>();
        contas.getValue().forEach(c -> salvas.add(c.getNumeroAgencia() + "/" + c.getNumeroConta() + "=" + c.getDono()));
        assertThat(salvas).containsExactlyInAnyOrder(
                "1234/12345678=maria", "1234/87654321=maria", "4321/11223344=maria", "0001/00000001=maria",
                "9000/90000001=carga0001", "9000/90000002=carga0002");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AppUser>> usuarios = ArgumentCaptor.forClass(List.class);
        verify(userRepository).saveAll(usuarios.capture());
        assertThat(usuarios.getValue()).extracting(AppUser::getUsuario)
                .containsExactlyInAnyOrder("maria", "carga0001", "carga0002");
        verify(passwordEncoder, times(2)).encode(anyString()); // maria123 e carga123
    }
}
