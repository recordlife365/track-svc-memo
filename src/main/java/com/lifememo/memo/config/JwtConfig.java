package com.lifememo.memo.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.security.KeyFactory;
import java.util.Base64;

@Configuration
@Slf4j
public class JwtConfig {

    @Value("${app.jwt.public-key:}")
    private String publicKeyConfig;

    @Bean
    public RSAPublicKey jwtPublicKey() throws Exception {
        if (publicKeyConfig.isBlank()) {
            return generateAndLogDevKeyPair();
        }
        return loadPublicKey();
    }

    private RSAPublicKey generateAndLogDevKeyPair() throws NoSuchAlgorithmException {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        KeyPair pair = gen.generateKeyPair();

        String pubB64  = Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());
        String privB64 = Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded());

        log.warn("================================================================");
        log.warn("JWT_PUBLIC_KEY not set — using a throwaway RSA key pair (dev only).");
        log.warn("Tokens signed with the auth service's private key will be REJECTED.");
        log.warn("To validate real tokens, set JWT_PUBLIC_KEY to the auth service's public key.");
        log.warn("Throwaway public key  (Base64 DER): {}", pubB64);
        log.warn("Throwaway private key (Base64 DER): {}", privB64);
        log.warn("================================================================");

        return (RSAPublicKey) pair.getPublic();
    }

    private RSAPublicKey loadPublicKey() throws Exception {
        String stripped = publicKeyConfig.replaceAll("-----[^-]+-----", "").replaceAll("\\s+", "");
        byte[] pubBytes = Base64.getDecoder().decode(stripped);
        KeyFactory factory = KeyFactory.getInstance("RSA");
        return (RSAPublicKey) factory.generatePublic(new X509EncodedKeySpec(pubBytes));
    }
}
