package com.MoonCrest.journalApp.repository;

import com.MoonCrest.journalApp.Entity.JournalEntry;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface JournalEntryRepository extends MongoRepository<JournalEntry, ObjectId> {
    Page<JournalEntry> findByOwner(String owner, Pageable pageable);

    @Query("{ 'owner': ?0, $or: [ "
            + "{ 'title': { $regex: ?1, $options: 'i' } }, "
            + "{ 'content': { $regex: ?1, $options: 'i' } } "
            + "] }")
    Page<JournalEntry> searchByOwnerAndKeyword(
            String owner,
            String keyword,
            Pageable pageable);
}