package com.MoonCrest.journalApp.service;

import com.MoonCrest.journalApp.Entity.JournalEntry;
import com.MoonCrest.journalApp.Entity.User;
import com.MoonCrest.journalApp.repository.JournalEntryRepository;
import org.bson.types.ObjectId;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Service
public class JournalEntryService {

    private final JournalEntryRepository journalEntryRepository;
    private final UserService userService;

    public JournalEntryService(
            JournalEntryRepository journalEntryRepository,
            UserService userService) {

        this.journalEntryRepository = journalEntryRepository;
        this.userService = userService;
    }

    @Cacheable(
            value = "journalCache",
            key = "#id.toString() + ':' + #userName"
    )
    public JournalEntry getEntryById(ObjectId id, String userName) {

        JournalEntry entry = journalEntryRepository
                .findById(id)
                .orElse(null);

        if (entry == null
                || !userName.equals(entry.getOwner())) {
            return null;
        }

        return entry;
    }

    public void saveEntry(
            JournalEntry journalEntry,
            String userName) {

        User user = userService.findByUserName(userName);

        if (user == null) {
            return;
        }

        journalEntry.setDate(LocalDateTime.now());
        journalEntry.setOwner(userName);

        JournalEntry saved =
                journalEntryRepository.save(journalEntry);

        user.getJournalEntries().add(saved);

        userService.saveEntry(user);
    }

    public List<JournalEntry> getAll() {

        return journalEntryRepository.findAll();
    }

    public Page<JournalEntry> getEntriesByOwner(
            String userName,
            Pageable pageable) {
        return journalEntryRepository.findByOwner(
                userName,
                pageable
        );
    }

    public Page<JournalEntry> searchEntriesByOwner(
            String userName,
            String keyword,
            Pageable pageable) {
        return journalEntryRepository.searchByOwnerAndKeyword(
                userName,
                escapeRegex(keyword),
                pageable
        );
    }

    private String escapeRegex(String keyword) {
        return keyword.replace(
                "\\",
                "\\\\"
        ).replace(".", "\\.")
                .replace("*", "\\*")
                .replace("+", "\\+")
                .replace("?", "\\?")
                .replace("^", "\\^")
                .replace("$", "\\$")
                .replace("|", "\\|")
                .replace("(", "\\(")
                .replace(")", "\\)")
                .replace("[", "\\[")
                .replace("]", "\\]")
                .replace("{", "\\{")
                .replace("}", "\\}");
    }

    public void renameOwnerEntries(
            String oldUserName,
            String newUserName) {

        journalEntryRepository.findAll()
                .stream()
                .filter(entry ->
                        oldUserName.equals(entry.getOwner()))
                .forEach(entry -> {
                    entry.setOwner(newUserName);
                    journalEntryRepository.save(entry);
                });
    }



    @CacheEvict(
            value = "journalCache",
            key = "#id.toString() + ':' + #userName"
    )
    public boolean deleteById(
            ObjectId id,
            String userName) {

        User user = userService.findByUserName(userName);

        if (user == null) {
            return false;
        }

        boolean exists =
                journalEntryRepository.existsById(id);

        if (!exists) {
            return false;
        }

        JournalEntry ownedEntry =
                journalEntryRepository.findById(id).orElse(null);

        if (ownedEntry == null
                || !userName.equals(ownedEntry.getOwner())) {
            return false;
        }

        user.getJournalEntries()
                .removeIf(entry ->
                        entry.getId().equals(id));

        userService.saveEntry(user);

        journalEntryRepository.deleteById(id);

        return true;
    }

    @CachePut(
            value = "journalCache",
            key = "#id.toString() + ':' + #userName"
    )
    public JournalEntry updateEntry(
            ObjectId id,
            String userName,
            JournalEntry newEntry) {

        JournalEntry oldEntry =
                journalEntryRepository
                        .findById(id)
                        .orElse(null);

        if (oldEntry == null) {
            return null;
        }

        if (!userName.equals(oldEntry.getOwner())) {
            return null;
        }

        if (newEntry.getTitle() != null
                && !newEntry.getTitle().isBlank()) {

            oldEntry.setTitle(newEntry.getTitle());
        }

        if (newEntry.getContent() != null
                && !newEntry.getContent().isBlank()) {

            oldEntry.setContent(newEntry.getContent());
        }

        return journalEntryRepository.save(oldEntry);
    }
}