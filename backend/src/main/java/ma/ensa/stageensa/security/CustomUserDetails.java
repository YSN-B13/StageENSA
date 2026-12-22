package ma.ensa.stageensa.security;

import java.util.Collection;
import java.util.List;
import ma.ensa.stageensa.accounts.Compte;
import ma.ensa.stageensa.accounts.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class CustomUserDetails implements UserDetails {

    private final Long compteId;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private final boolean actif;
    private final long sessionRevision;

    public CustomUserDetails(Compte compte) {
        this.compteId = compte.getId();
        this.email = compte.getEmail();
        this.passwordHash = compte.getPasswordHash();
        this.role = compte.getRole();
        this.actif = compte.isActif();
        this.sessionRevision = compte.getSessionRevision();
    }

    public Long getCompteId() { return compteId; }
    public Role getRole() { return role; }
    public long getSessionRevision() { return sessionRevision; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return actif; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return actif; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CustomUserDetails other)) return false;
        return compteId != null && compteId.equals(other.compteId);
    }

    @Override
    public int hashCode() {
        return compteId != null ? compteId.hashCode() : 0;
    }
}
