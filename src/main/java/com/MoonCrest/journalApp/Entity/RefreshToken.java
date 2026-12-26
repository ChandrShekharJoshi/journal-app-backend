package com.MoonCrest.journalApp.Entity;

import java.time.Instant;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.annotation.Transient;

@Document(collection = "refresh_tokens")
@Data
@NoArgsConstructor
public class RefreshToken {

    @Id
    private ObjectId id;

    @Indexed(unique = true)
    private String tokenHash;

    @Indexed
    private String userName;

    @Indexed(expireAfter = "0s")
    private Instant expiresAt;

    private Instant createdAt = Instant.now();

    private Instant revokedAt;

    @Transient
    private String rawToken;

    public RefreshToken(
            String tokenHash,
            String userName,
            Instant expiresAt) {

        this.tokenHash = tokenHash;
        this.userName = userName;
        this.expiresAt = expiresAt;
    }

    public boolean isUsable(Instant now) {
        return revokedAt == null
                && expiresAt != null
                && expiresAt.isAfter(now);
    }
}
