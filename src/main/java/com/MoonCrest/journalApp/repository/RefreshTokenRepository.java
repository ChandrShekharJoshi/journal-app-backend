package com.MoonCrest.journalApp.repository;

import com.MoonCrest.journalApp.Entity.RefreshToken;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RefreshTokenRepository
        extends MongoRepository<RefreshToken, ObjectId> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findByUserName(String userName);
}
