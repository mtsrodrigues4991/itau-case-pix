package com.itau.pix.auth;

import com.itau.pix.pixkeys.repository.AccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class AuthService {

    private final AppUserRepository userRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final PixAuthProperties props;
    /** Hash de uma senha qualquer: usuario inexistente gasta o mesmo tempo de BCrypt que senha errada. */
    private final String hashFalso;

    public AuthService(AppUserRepository userRepository,
                       AccountRepository accountRepository,
                       PasswordEncoder passwordEncoder,
                       TokenService tokenService,
                       PixAuthProperties props) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.props = props;
        this.hashFalso = passwordEncoder.encode("senha-que-ninguem-usa");
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Optional<AppUser> usuario = userRepository.findById(request.usuario());
        String hash = usuario.map(AppUser::getSenhaHash).orElse(hashFalso);
        if (!passwordEncoder.matches(request.senha(), hash) || usuario.isEmpty()) {
            throw new CredenciaisInvalidasException();
        }

        String nome = usuario.get().getUsuario();
        List<ContaRef> contas = accountRepository.findByDono(nome).stream().map(ContaRef::of).toList();
        return new LoginResponse(tokenService.emitir(nome, contas), "Bearer",
                props.jwtTtl().toSeconds(), nome, contas);
    }
}
