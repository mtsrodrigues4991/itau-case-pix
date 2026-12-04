package com.itau.pix.seed;

import com.itau.pix.auth.AppUser;
import com.itau.pix.auth.AppUserRepository;
import com.itau.pix.pixkeys.domain.Account;
import com.itau.pix.pixkeys.domain.PersonType;
import com.itau.pix.pixkeys.repository.AccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Semeia contas e usuarios da demo na subida. Idempotente: a base do perfil dev sobrevive ao restart.
 * <ul>
 *   <li>{@code maria}/{@code maria123}: dona das 4 contas do roteiro original (1234/12345678 e 1234/87654321 PF,
 *       4321/11223344 e 0001/00000001 PJ);</li>
 *   <li>{@code joao}/{@code joao123}: dono da conta 5678/11112222 (PF), o "outro usuario" das demos de acesso;</li>
 *   <li>{@code carga0001}..{@code cargaNNNN}/{@code carga123}: um por conta PJ propria (9000/9NNNNNNN),
 *       para teste de carga com identidades. Quantidade em {@code pix.seed.load-users}.</li>
 * </ul>
 * Senhas conhecidas de proposito: sao usuarios de demonstracao, nao ha dado real.
 */
@Component
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    static final String AGENCIA_CARGA = "9000";
    static final String SENHA_CARGA = "carga123";

    private record ContaSemente(String agencia, String conta, PersonType tipo, String dono) {
    }

    private static final List<ContaSemente> CONTAS_DEMO = List.of(
            new ContaSemente("1234", "12345678", PersonType.PF, "maria"),
            new ContaSemente("1234", "87654321", PersonType.PF, "maria"),
            new ContaSemente("4321", "11223344", PersonType.PJ, "maria"),
            new ContaSemente("0001", "00000001", PersonType.PJ, "maria"),
            new ContaSemente("5678", "11112222", PersonType.PF, "joao"));

    private static final Map<String, String> USUARIOS_DEMO = Map.of("maria", "maria123", "joao", "joao123");

    private final AccountRepository accountRepository;
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final int usuariosDeCarga;

    public DemoDataSeeder(AccountRepository accountRepository,
                          AppUserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${pix.seed.load-users:0}") int usuariosDeCarga) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuariosDeCarga = usuariosDeCarga;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<ContaSemente> contas = new ArrayList<>(CONTAS_DEMO);
        Map<String, String> usuarios = new HashMap<>(USUARIOS_DEMO);
        for (int i = 1; i <= usuariosDeCarga; i++) {
            String usuario = usuarioDeCarga(i);
            usuarios.put(usuario, SENHA_CARGA);
            contas.add(new ContaSemente(AGENCIA_CARGA, contaDeCarga(i), PersonType.PJ, usuario));
        }

        int novosUsuarios = semearUsuarios(usuarios);
        int novasContas = semearContas(contas);
        log.info("Seed da demo: {} usuarios e {} contas novos ({} usuarios de carga configurados)",
                novosUsuarios, novasContas, usuariosDeCarga);
    }

    static String usuarioDeCarga(int i) {
        return String.format("carga%04d", i);
    }

    static String contaDeCarga(int i) {
        return String.format("9%07d", i);
    }

    private int semearUsuarios(Map<String, String> usuarios) {
        Set<String> existentes = new HashSet<>();
        userRepository.findAllById(usuarios.keySet()).forEach(u -> existentes.add(u.getUsuario()));
        // BCrypt e caro: um hash por senha distinta, reaproveitado (os usuarios de carga tem a mesma senha)
        Map<String, String> hashPorSenha = new HashMap<>();
        List<AppUser> novos = usuarios.entrySet().stream()
                .filter(e -> !existentes.contains(e.getKey()))
                .map(e -> new AppUser(e.getKey(), hashPorSenha.computeIfAbsent(e.getValue(), passwordEncoder::encode)))
                .toList();
        userRepository.saveAll(novos);
        return novos.size();
    }

    private int semearContas(List<ContaSemente> sementes) {
        Map<String, Account> existentes = new HashMap<>();
        accountRepository.findAll().forEach(c -> existentes.put(c.getNumeroAgencia() + "/" + c.getNumeroConta(), c));
        List<Account> salvar = new ArrayList<>();
        int novas = 0;
        for (ContaSemente s : sementes) {
            Account conta = existentes.get(s.agencia() + "/" + s.conta());
            if (conta == null) {
                salvar.add(new Account(s.agencia(), s.conta(), s.tipo(), s.dono()));
                novas++;
            } else if (conta.getDono() == null) {
                // base criada antes do login: as contas ja existem, falta o dono
                conta.setDono(s.dono());
                salvar.add(conta);
            }
        }
        accountRepository.saveAll(salvar);
        return novas;
    }
}
