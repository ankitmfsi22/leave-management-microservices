package com.mindfire.leavemanagement.employeeservice.security;

import com.mindfire.leavemanagement.employeeservice.config.JwtProperties;
import com.mindfire.leavemanagement.employeeservice.entity.Employee;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class JwtServiceImpl implements JwtService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final Clock clock;

    public JwtServiceImpl(JwtEncoder jwtEncoder, JwtProperties jwtProperties, Clock clock) {
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = jwtProperties;
        this.clock = clock;
    }

    @Override
    public String generateToken(Employee employee) {
        Instant issuedAt = clock.instant();
        String role = employee.getRole().name();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(jwtProperties.expirationSeconds()))
                .subject(String.valueOf(employee.getId()))
                .claim(JwtClaims.EMAIL, employee.getEmail())
                .claim(JwtClaims.ROLE, role)
                .claim(JwtClaims.ROLES, List.of(role))
                .claim(JwtClaims.TENANT, employee.getTenantId())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Override
    public long getExpirationSeconds() {
        return jwtProperties.expirationSeconds();
    }
}
