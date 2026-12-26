package com.MoonCrest.journalApp.Controller;

import com.MoonCrest.journalApp.Entity.JournalEntry;
import com.MoonCrest.journalApp.Entity.User;
import com.MoonCrest.journalApp.dto.ApiErrorResponse;
import com.MoonCrest.journalApp.service.JournalEntryService;
import com.MoonCrest.journalApp.service.UserService;
import org.bson.types.ObjectId;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpStatus;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping({"/journal", "/api/v1/journal"})
@Validated
@Tag(name = "Journal", description = "Owner-scoped journal entry operations")
public class JournalEntryController {

    private final JournalEntryService journalEntryService;
    private final UserService userService;

    public JournalEntryController(
            JournalEntryService journalEntryService,
            UserService userService) {

        this.journalEntryService = journalEntryService;
        this.userService = userService;
    }

    @GetMapping("/entries")
    public ResponseEntity<Page<JournalEntry>> getAllJournalEntriesOfUser(
            @RequestParam(defaultValue = "0")
            @Min(0) int page,
            @RequestParam(defaultValue = "20")
            @Min(1)
            @Max(100) int size) {

        String userName = getAuthenticatedUsername();
        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "date")
        );
        return ResponseEntity.ok(
                journalEntryService.getEntriesByOwner(
                        userName,
                        pageable
                )
        );
    }

    @GetMapping("/search")
    public ResponseEntity<Page<JournalEntry>> searchEntries(
            @RequestParam
            @jakarta.validation.constraints.NotBlank
            String keyword,
            @RequestParam(defaultValue = "0")
            @Min(0) int page,
            @RequestParam(defaultValue = "20")
            @Min(1)
            @Max(100) int size) {

        String userName = getAuthenticatedUsername();
        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "date")
        );
        return ResponseEntity.ok(
                journalEntryService.searchEntriesByOwner(
                        userName,
                        keyword.trim(),
                        pageable
                )
        );
    }

    @PostMapping("/save")
    public ResponseEntity<?> createEntry(
            @Valid @RequestBody JournalEntry journalEntry,
            HttpServletRequest servletRequest) {

        String userName = getAuthenticatedUsername();

        User user = userService.findByUserName(userName);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiErrorResponse.of(
                            HttpStatus.NOT_FOUND,
                            "User not found",
                            servletRequest.getRequestURI()
                    ));
        }

        journalEntryService.saveEntry(journalEntry, userName);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(journalEntry);
    }

    @GetMapping("/id/{myId}")
    public ResponseEntity<?> getJournalEntryById(
            @PathVariable ObjectId myId,
            HttpServletRequest servletRequest) {

        String userName = getAuthenticatedUsername();

        JournalEntry journalEntry =
                journalEntryService.getEntryById(myId, userName);

        if (journalEntry == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiErrorResponse.of(
                            HttpStatus.NOT_FOUND,
                            "Journal entry not found",
                            servletRequest.getRequestURI()
                    ));
        }

        return ResponseEntity.ok(journalEntry);
    }

    @DeleteMapping("/id/{id}")
    public ResponseEntity<?> deleteJournalEntryById(
            @PathVariable ObjectId id,
            HttpServletRequest servletRequest) {

        String userName = getAuthenticatedUsername();

        boolean deleted =
                journalEntryService.deleteById(id, userName);

        if (!deleted) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiErrorResponse.of(
                            HttpStatus.NOT_FOUND,
                            "Journal entry not found",
                            servletRequest.getRequestURI()
                    ));
        }

        return ResponseEntity.noContent().build();
    }

    @PutMapping("/id/{id}")
    public ResponseEntity<?> updateJournalEntryById(
            @PathVariable ObjectId id,
            @Valid @RequestBody JournalEntry newEntry,
            HttpServletRequest servletRequest) {

        String userName = getAuthenticatedUsername();

        JournalEntry updated =
                journalEntryService.updateEntry(id, userName, newEntry);

        if (updated == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiErrorResponse.of(
                            HttpStatus.NOT_FOUND,
                            "Journal entry not found",
                            servletRequest.getRequestURI()
                    ));
        }

        return ResponseEntity.ok(updated);
    }

    private String getAuthenticatedUsername() {
        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();
        return authentication.getName();
    }
}