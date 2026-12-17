package cl.duoc.usuarios.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;

/** Beans que se inyectan en el servicio de usuarios. */
@Configuration
public class SeguridadConfig {

    /** Encriptador BCrypt para claves y códigos de recuperación. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Reloj del sistema. Se inyecta (en vez de usar now() directo) para poder probar el vencimiento del código. */
    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }
}
