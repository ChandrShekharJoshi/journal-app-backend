package com.MoonCrest.journalApp;

import com.MoonCrest.journalApp.Entity.JournalEntry;
import com.MoonCrest.journalApp.Entity.User;
import com.MoonCrest.journalApp.repository.JournalEntryRepository;
import com.MoonCrest.journalApp.service.JournalEntryService;
import com.MoonCrest.journalApp.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
class JournalEntryOwnershipTests extends AbstractIntegrationTest {

    @Autowired
    private JournalEntryRepository journalEntryRepository;

    @Autowired
    private JournalEntryService journalEntryService;

    @Autowired
    private UserService userService;

    private String ownerName;
    private String otherUserName;
    private JournalEntry entry;

    @BeforeEach
    void createUsersAndEntry() {
        String suffix = UUID.randomUUID().toString();
        ownerName = "owner-" + suffix;
        otherUserName = "other-" + suffix;
        userService.saveEntry(new User(ownerName, "test-password"));
        userService.saveEntry(new User(otherUserName, "test-password"));

        entry = new JournalEntry();
        entry.setTitle("private entry");
        entry.setContent("owner-only content");
        entry.setOwner(ownerName);
        entry = journalEntryRepository.save(entry);
    }

    @AfterEach
    void removeTestData() {
        if (entry != null && entry.getId() != null) {
            journalEntryRepository.deleteById(entry.getId());
        }
        deleteUser(ownerName);
        deleteUser(otherUserName);
    }

    @Test
    void otherUserCannotReadUpdateOrDeleteEntry() {
        assertNull(journalEntryService.getEntryById(
                entry.getId(),
                otherUserName
        ));
        assertNull(journalEntryService.updateEntry(
                entry.getId(),
                otherUserName,
                changedEntry()
        ));
        assertFalse(journalEntryService.deleteById(
                entry.getId(),
                otherUserName
        ));

        JournalEntry persisted =
                journalEntryRepository.findById(entry.getId()).orElse(null);
        assertNotNull(persisted);
        org.junit.jupiter.api.Assertions.assertEquals(
                "private entry",
                persisted.getTitle()
        );
    }

    private JournalEntry changedEntry() {
        JournalEntry changed = new JournalEntry();
        changed.setTitle("changed by other user");
        changed.setContent("unauthorized");
        return changed;
    }

    private void deleteUser(String userName) {
        if (userName == null) {
            return;
        }
        User user = userService.findByUserName(userName);
        if (user != null) {
            userService.deleteById(user.getId());
        }
    }
}
